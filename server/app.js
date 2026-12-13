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

app.use((req, res) => res.status(404).json({ error: 'not_found' }))

app.use((err, req, res, next) => {
  // Express marks unreadable requests, such as invalid JSON, with a 4xx status.
  if (err.status >= 400 && err.status < 500) return res.status(400).json({ error: 'bad_request' })
  console.error(err)
  res.status(500).json({ error: 'server_error' })
})
