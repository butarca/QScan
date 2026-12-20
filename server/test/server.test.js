import assert from 'node:assert/strict'
import { execFileSync } from 'node:child_process'
import { createHash } from 'node:crypto'
import { after, before, test } from 'node:test'

process.env.DB_NAME = 'qscan_test' // seeding deletes everything, so never touch the real database
const { app, pool } = await import('../app.js')

let server
before(async () => {
  execFileSync(process.execPath, ['seed.js'])
  server = app.listen(0)
  await new Promise(resolve => server.once('listening', resolve))
})
after(async () => {
  server?.close()
  await pool.end()
})

async function post(path, { body, token } = {}) {
  const res = await fetch(`http://localhost:${server.address().port}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...(token && { Authorization: `Bearer ${token}` }) },
    body: typeof body === 'object' ? JSON.stringify(body) : body,
  })
  const text = await res.text()
  return { status: res.status, body: text && JSON.parse(text) }
}

async function get(path, token) {
  const res = await fetch(`http://localhost:${server.address().port}${path}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  })
  return { status: res.status, body: await res.json() }
}

const login = (username, password) => post('/login', { body: { username, password } })
const sha256 = text => createHash('sha256').update(text).digest('hex')

test('login returns the name and a token that works until logout', async () => {
  const { status, body } = await login('ana', 'qscan-demo')
  assert.equal(status, 200)
  assert.equal(body.name, 'Ana Kovač')
  assert.equal((await post('/logout', { token: body.token })).status, 204)
  assert.deepEqual(await post('/logout', { token: body.token }), { status: 401, body: { error: 'unauthorized' } })
})

test('wrong password and unknown username get the same answer', async () => {
  const expected = { status: 401, body: { error: 'invalid_credentials' } }
  assert.deepEqual(await login('ana', 'wrong'), expected)
  assert.deepEqual(await login('nobody', 'qscan-demo'), expected)
  assert.deepEqual(await login("' OR '1'='1", 'qscan-demo'), expected)
})

test('unusable login data is a bad request', async () => {
  const bodies = [undefined, '{', '[]', {}, { username: 'ana' }, { username: 'ana', password: '' },
    { username: { a: 1 }, password: 'qscan-demo' }]
  for (const body of bodies) {
    assert.deepEqual(await post('/login', { body }), { status: 400, body: { error: 'bad_request' } }, JSON.stringify(body))
  }
})

test('a token expires after 12 hours', async () => {
  const { body: { token } } = await login('ana', 'qscan-demo')
  const [{ seconds }] = await pool.query(
    'SELECT TIMESTAMPDIFF(SECOND, UTC_TIMESTAMP(), expires_at) AS seconds FROM sessions WHERE token_hash = ?', [sha256(token)])
  assert.ok(Math.abs(Number(seconds) - 12 * 3600) < 10, `${seconds} s`)

  await pool.query('UPDATE sessions SET expires_at = UTC_TIMESTAMP() WHERE token_hash = ?', [sha256(token)])
  assert.equal((await post('/logout', { token })).status, 401)
})

test('everything except login needs a token', async () => {
  for (const path of ['/logout', '/packages/PKG-000123/scan', '/no-such-route']) {
    assert.equal((await post(path)).status, 401, path)
    assert.equal((await post(path, { token: 'made-up' })).status, 401, path)
  }
})

test('answers do not name the framework', async () => {
  const res = await fetch(`http://localhost:${server.address().port}/login`, { method: 'POST' })
  assert.equal(res.headers.get('x-powered-by'), null)
})

test('scanning records the user and returns the next open task', async () => {
  const { body: { token } } = await login('ana', 'qscan-demo')
  const result = await post('/packages/PKG-000123/scan', { token })
  assert.equal(result.status, 200)
  assert.ok(Number.isInteger(result.body.scanId))
  assert.deepEqual(result.body.package, {
    id: 'PKG-000123', date: '2026-11-26', note: 'Krhko, ne zlagaj.', stepCount: 3,
    task: { id: 4, step: 2, type: 'MOVE', location: 'A-03-2' },
  })
  const [scan] = await pool.query(
    'SELECT package_id, user_id FROM scans WHERE id = ?', [result.body.scanId])
  const [user] = await pool.query('SELECT id FROM users WHERE username = ?', ['ana'])
  assert.equal(scan.package_id, 'PKG-000123')
  assert.equal(scan.user_id, user.id)
  assert.deepEqual(await post('/packages/missing/scan', { token }),
    { status: 404, body: { error: 'package_not_found' } })
  await pool.query('INSERT INTO packages (id) VALUES (?)', ['box/1'])
  const empty = await post('/packages/box%2F1/scan', { token })
  assert.deepEqual(empty.body.package, { id: 'box/1', date: null, note: null, stepCount: 0, task: null })
  await pool.query(
    'UPDATE tasks SET completed_at = UTC_TIMESTAMP(), completed_scan_id = ? WHERE package_id = ?',
    [result.body.scanId, 'PKG-000123'])
  const completed = await post('/packages/PKG-000123/scan', { token })
  assert.equal(completed.body.package.stepCount, 3)
  assert.equal(completed.body.package.task, null)
})

test('completion validates ownership, order and retries, and serializes concurrent requests', async () => {
  const { body: { token: ana } } = await login('ana', 'qscan-demo')
  const { body: { token: marko } } = await login('marko', 'qscan-demo')
  const a = (await post('/packages/PKG-000121/scan', { token: ana })).body
  const b = (await post('/packages/PKG-000121/scan', { token: marko })).body
  const other = (await post('/packages/PKG-000130/scan', { token: ana })).body
  const complete = (id, scanId, token = ana) => post(`/tasks/${id}/complete`, { token, body: { scanId } })

  assert.equal((await post('/tasks/1/complete', { body: { scanId: a.scanId } })).status, 401)
  assert.equal((await complete(99999, a.scanId)).status, 404)
  for (const scanId of [null, 0, '1', 1.5, b.scanId, other.scanId])
    assert.deepEqual(await complete(1, scanId), { status: 400, body: { error: 'bad_request' } })
  const skipped = await complete(2, a.scanId)
  assert.equal(skipped.status, 409)
  assert.equal(skipped.body.package.task.id, 1)

  const results = await Promise.all([complete(1, a.scanId), complete(1, b.scanId, marko)])
  assert.deepEqual(results.map(r => r.status).sort(), [200, 409])
  assert.ok(results.every(r => r.body.package.task.id === 2))
  const winner = results[0].status === 200 ? [a.scanId, ana] : [b.scanId, marko]
  const retry = await complete(1, ...winner)
  assert.equal(retry.status, 200)
  assert.equal(retry.body.package.task.id, 2)
  const done = await complete(2, a.scanId)
  assert.equal(done.status, 200)
  assert.equal(done.body.package.task, null)
})

test('history returns only the latest 50 own scans and completed tasks', async () => {
  const { body: { token: ana } } = await login('ana', 'qscan-demo')
  const { body: { token: marko } } = await login('marko', 'qscan-demo')
  assert.equal((await get('/scans')).status, 401)
  const before = await get('/scans', ana)
  assert.equal(before.status, 200)
  assert.ok(before.body.some(s => s.packageId === 'PKG-000121' && s.completed.some(t => t.step === 2)))
  assert.ok(before.body.every(s => /^\d{4}-\d\d-\d\dT\d\d:\d\d:\d\dZ$/.test(s.scannedAt)))
  const markoHistory = await get('/scans', marko)
  assert.ok(markoHistory.body.every(s => !before.body.some(a => a.id === s.id)))
  const [user] = await pool.query('SELECT id FROM users WHERE username = ?', ['ana'])
  for (let i = 0; i < 51; i++)
    await pool.query('INSERT INTO scans (package_id, user_id, scanned_at) VALUES (?, ?, UTC_TIMESTAMP())', ['PKG-000130', user.id])
  const latest = (await get('/scans', ana)).body
  assert.equal(latest.length, 50)
  assert.ok(latest.every(s => s.packageId === 'PKG-000130' && s.completed.length === 0))
  assert.ok(latest.every((s, i) => i === 0 || latest[i - 1].id > s.id))
})

test('the task list has the next open task of each own or unassigned package, earliest due first', async () => {
  const { body: { token: ana } } = await login('ana', 'qscan-demo')
  const { body: { token: marko } } = await login('marko', 'qscan-demo')
  assert.equal((await get('/tasks')).status, 401)
  const [{ id: markoId }] = await pool.query("SELECT id FROM users WHERE username = 'marko'")
  await pool.query("INSERT INTO packages (id) VALUES ('T-1'), ('T-2'), ('T-3'), ('T-4')")
  const { insertId: scanId } = await pool.query(
    "INSERT INTO scans (package_id, user_id, scanned_at) VALUES ('T-1', ?, UTC_TIMESTAMP())", [markoId])
  await pool.batch(
    'INSERT INTO tasks (package_id, step, type, due_at, assigned_to, completed_at, completed_scan_id) VALUES (?, ?, ?, ?, ?, ?, ?)', [
      ['T-1', 1, 'SHIP', '2026-01-02 10:00:00', null, '2026-01-01 00:00:00', scanId], // completed
      ['T-1', 2, 'SHIP', '2026-01-01 08:00:00', null, null, null],
      ['T-1', 3, 'SHIP', '2025-01-01 00:00:00', null, null, null], // earliest, but not next
      ['T-2', 1, 'SHIP', null, null, null, null],
      ['T-3', 1, 'SHIP', '2026-01-01 07:00:00', markoId, null, null],
      ['T-4', 1, 'SHIP', '2026-01-01 09:00:00', null, null, null],
    ])

  const ours = async token => {
    const { status, body } = await get('/tasks', token)
    assert.equal(status, 200)
    const due = body.map(t => t.dueAt)
    assert.deepEqual(due, [...due.filter(Boolean).sort(), ...due.filter(d => d === null)])
    return body.filter(t => t.packageId.startsWith('T-'))
  }
  const anaTasks = await ours(ana)
  assert.deepEqual(anaTasks.map(t => t.packageId), ['T-1', 'T-4', 'T-2'])
  assert.deepEqual(anaTasks[0], { id: anaTasks[0].id, packageId: 'T-1', step: 2, type: 'SHIP', location: null, dueAt: '2026-01-01T08:00:00Z' })
  assert.equal(anaTasks[2].dueAt, null)
  assert.deepEqual((await ours(marko)).map(t => t.packageId), ['T-3', 'T-1', 'T-4', 'T-2'])
})

test('passwords are stored only as salted hashes', async () => {
  const rows = await pool.query('SELECT password_hash FROM users')
  assert.equal(new Set(rows.map(row => row.password_hash)).size, 2) // same password, different salt
  for (const row of rows) assert.match(row.password_hash, /^[0-9a-f]{32}:[0-9a-f]{128}$/)
})

test('the database refuses tasks that break the rules', async () => {
  const add = (step, type, location, completedAt = null) => pool.query(
    'INSERT INTO tasks (package_id, step, type, location, completed_at) VALUES (?, ?, ?, ?, ?)',
    ['PKG-000130', step, type, location, completedAt])
  await assert.rejects(add(2, 'MOVE', null), /move_needs_location/)
  await assert.rejects(add(2, 'SHIP', null, '2026-12-20 09:15:00'), /completed_together/)
  await assert.rejects(add(1, 'SHIP', null), /Duplicate entry/)
})
