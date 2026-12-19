import { createHash, randomBytes } from 'node:crypto'
import express from 'express'
import mariadb from 'mariadb'
import { dbConfig } from './db.js'
import { checkPassword, hashPassword } from './password.js'

export const pool = mariadb.createPool(dbConfig)
export const app = express()

const sha256 = text => createHash('sha256').update(text).digest('hex')
const isText = value => typeof value === 'string' && value !== ''

// Checked when the username does not exist, so the response time does not reveal which usernames do.
const noUserHash = await hashPassword(randomBytes(16))

app.disable('x-powered-by') // do not tell strangers which framework runs here
app.use(express.json())

// shortcut: no limit on login attempts, add one before the server is reachable outside the local network
app.post('/login', async (req, res) => {
  const { username, password } = req.body ?? {}
  if (!isText(username) || !isText(password)) return res.status(400).json({ error: 'bad_request' })

  const [user] = await pool.query('SELECT id, name, password_hash FROM users WHERE username = ?', [username])
  const correct = await checkPassword(password, user?.password_hash ?? noUserHash)
  if (!user || !correct) return res.status(401).json({ error: 'invalid_credentials' })

  const token = randomBytes(32).toString('hex')
  await pool.query('DELETE FROM sessions WHERE expires_at <= UTC_TIMESTAMP()')
  await pool.query(
    'INSERT INTO sessions (token_hash, user_id, expires_at) VALUES (?, ?, UTC_TIMESTAMP() + INTERVAL 12 HOUR)',
    [sha256(token), user.id])
  res.json({ token, name: user.name })
})

// Every route below this line needs a valid token.
app.use(async (req, res, next) => {
  const token = req.get('Authorization')?.match(/^Bearer (\S+)$/i)?.[1]
  const [session] = token
    ? await pool.query('SELECT token_hash, user_id FROM sessions WHERE token_hash = ? AND expires_at > UTC_TIMESTAMP()',
        [sha256(token)])
    : []
  if (!session) return res.status(401).json({ error: 'unauthorized' })
  req.session = session
  next()
})

app.post('/logout', async (req, res) => {
  await pool.query('DELETE FROM sessions WHERE token_hash = ?', [req.session.token_hash])
  res.status(204).end()
})

async function packageInfo(db, id) {
  const [pkg] = await db.query(
    "SELECT id, DATE_FORMAT(date, '%Y-%m-%d') AS date, note FROM packages WHERE id = ?", [id])
  if (!pkg) return null
  const tasks = await db.query(
    'SELECT id, step, type, location, completed_at FROM tasks WHERE package_id = ? ORDER BY step', [pkg.id])
  const task = tasks.find(row => row.completed_at === null)
  return { ...pkg, stepCount: tasks.length, task: task ? { id: task.id, step: task.step, type: task.type, location: task.location } : null }
}

app.post('/packages/:id/scan', async (req, res) => {
  const pkg = await packageInfo(pool, req.params.id)
  if (!pkg) return res.status(404).json({ error: 'package_not_found' })
  const { insertId } = await pool.query(
    'INSERT INTO scans (package_id, user_id, scanned_at) VALUES (?, ?, UTC_TIMESTAMP())', [pkg.id, req.session.user_id])
  res.json({ scanId: Number(insertId), package: pkg })
})

app.post('/tasks/:id/complete', async (req, res) => {
  const { scanId } = req.body ?? {}
  if (!/^[1-9]\d*$/.test(req.params.id))
    return res.status(400).json({ error: 'bad_request' })

  const [reference] = await pool.query('SELECT package_id FROM tasks WHERE id = ?', [req.params.id])
  if (!reference) return res.status(404).json({ error: 'task_not_found' })
  if (!Number.isSafeInteger(scanId) || scanId <= 0) return res.status(400).json({ error: 'bad_request' })

  const db = await pool.getConnection()
  try {
    await db.beginTransaction()
    await db.query('SELECT id FROM packages WHERE id = ? FOR UPDATE', [reference.package_id])
    const [task] = await db.query('SELECT id, package_id, completed_scan_id FROM tasks WHERE id = ?', [req.params.id])
    if (!task) return res.status(404).json({ error: 'task_not_found' })
    const [scan] = await db.query('SELECT id FROM scans WHERE id = ? AND user_id = ? AND package_id = ?',
      [scanId, req.session.user_id, task.package_id])
    if (!scan) return res.status(400).json({ error: 'bad_request' })

    const pkg = await packageInfo(db, task.package_id)
    if (task.completed_scan_id !== scanId) {
      if (pkg.task?.id !== task.id) return res.status(409).json({ error: 'task_not_open', package: pkg })
      await db.query('UPDATE tasks SET completed_at = UTC_TIMESTAMP(), completed_scan_id = ? WHERE id = ?', [scanId, task.id])
    }
    const updated = await packageInfo(db, task.package_id)
    await db.commit()
    res.json({ package: updated })
  } finally {
    await db.release()
  }
})

app.get('/scans', async (req, res) => {
  const rows = await pool.query(
    `SELECT s.id, s.package_id AS packageId,
       DATE_FORMAT(s.scanned_at, '%Y-%m-%dT%H:%i:%sZ') AS scannedAt,
       t.step, t.type, t.location
     FROM (SELECT id, package_id, scanned_at FROM scans WHERE user_id = ? ORDER BY scanned_at DESC, id DESC LIMIT 50) s
     LEFT JOIN tasks t ON t.completed_scan_id = s.id
     ORDER BY s.scanned_at DESC, s.id DESC, t.step`, [req.session.user_id])
  const scans = []
  for (const row of rows) {
    if (scans.at(-1)?.id !== row.id)
      scans.push({ id: row.id, packageId: row.packageId, scannedAt: row.scannedAt, completed: [] })
    if (row.step !== null) scans.at(-1).completed.push({ step: row.step, type: row.type, location: row.location })
  }
  res.json(scans)
})

// Only the next open task of each package, because the others cannot be done yet.
// shortcut: the whole list in one answer, fine for a demo warehouse; add paging when there are hundreds of open tasks
app.get('/tasks', async (req, res) => {
  res.json(await pool.query(
    `SELECT t.id, t.package_id AS packageId, t.step, t.type, t.location,
       DATE_FORMAT(t.due_at, '%Y-%m-%dT%H:%i:%sZ') AS dueAt
     FROM tasks t
     WHERE (t.assigned_to IS NULL OR t.assigned_to = ?)
       AND t.step = (SELECT MIN(step) FROM tasks WHERE package_id = t.package_id AND completed_at IS NULL)
     ORDER BY t.due_at IS NULL, t.due_at, t.id`, [req.session.user_id]))
})

app.use((req, res) => res.status(404).json({ error: 'not_found' }))

app.use((err, req, res, next) => {
  // Express marks unreadable requests, such as invalid JSON, with a 4xx status.
  if (err.status >= 400 && err.status < 500) return res.status(400).json({ error: 'bad_request' })
  console.error(err)
  res.status(500).json({ error: 'server_error' })
})
