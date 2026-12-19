import { readFile } from 'node:fs/promises'
import mariadb from 'mariadb'
import { dbConfig } from './db.js'
import { hashPassword } from './password.js'

const db = await mariadb.createConnection({ ...dbConfig, multipleStatements: true })
try {
  await db.query(await readFile(new URL('schema.sql', import.meta.url), 'utf8'))

  // Invented people. The password is public, so never use this data outside a demo.
  for (const [username, name] of [['ana', 'Ana Kovač'], ['marko', 'Marko Zupan']]) {
    await db.query('INSERT INTO users (username, name, password_hash) VALUES (?, ?, ?)',
      [username, name, await hashPassword('qscan-demo')])
  }

  // The same packages as on the labels in docs/test-qr/.
  await db.batch('INSERT INTO packages (id, date, note) VALUES (?, ?, ?)', [
    ['PKG-000121', '2026-11-24', 'Preveri, ali je embalaža poškodovana.'],
    ['PKG-000123', '2026-11-26', 'Krhko, ne zlagaj.'],
    ['PKG-000130', '2026-11-27', null],
  ])
  // Due times count from the seeding, so the first task is always late in a demo. No hours means no due time.
  await db.batch(
    `INSERT INTO tasks (package_id, step, type, location, due_at, assigned_to)
     VALUES (?, ?, ?, ?, UTC_TIMESTAMP() + INTERVAL ? HOUR, (SELECT id FROM users WHERE username = ?))`, [
      ['PKG-000121', 1, 'INSPECT', 'Prevzem B', -1, null],
      ['PKG-000121', 2, 'MOVE', 'B-01-4', 4, null],
      ['PKG-000123', 1, 'INSPECT', 'Prevzem B', -24, 'marko'],
      ['PKG-000123', 2, 'MOVE', 'A-03-2', 2, 'marko'],
      ['PKG-000123', 3, 'SHIP', 'Rampa 2', 26, 'marko'],
      ['PKG-000130', 1, 'SHIP', 'Rampa 2', null, null],
    ])

  // Marko has already inspected PKG-000123, so it opens at step 2 of 3.
  const { insertId } = await db.query(
    `INSERT INTO scans (package_id, user_id, scanned_at)
     SELECT 'PKG-000123', id, UTC_TIMESTAMP() FROM users WHERE username = 'marko'`)
  await db.query(
    `UPDATE tasks SET completed_at = UTC_TIMESTAMP(), completed_scan_id = ?
     WHERE package_id = 'PKG-000123' AND step = 1`, [insertId])

  console.log(`Baza ${dbConfig.database} je pripravljena. Uporabnika: ana, marko. Geslo: qscan-demo`)
} finally {
  await db.end()
}
