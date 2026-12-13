import { app, pool } from './app.js'

await pool.query('SELECT 1') // wrong database settings stop the server here, not at the first login

app.listen(3000, err => {
  if (err) throw err
  console.log('QScan strežnik posluša na vratih 3000.')
})
