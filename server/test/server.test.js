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
  for (const path of ['/logout', '/no-such-route']) {
    assert.equal((await post(path)).status, 401, path)
    assert.equal((await post(path, { token: 'made-up' })).status, 401, path)
  }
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
