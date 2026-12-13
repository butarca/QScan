import { randomBytes, scrypt, timingSafeEqual } from 'node:crypto'
import { promisify } from 'node:util'

const derive = promisify(scrypt)
const COST = { N: 2 ** 14, r: 8, p: 5 } // OWASP minimum for scrypt with 16 MiB of memory

export async function hashPassword(password) {
  const salt = randomBytes(16)
  return `${salt.toString('hex')}:${(await derive(password, salt, 64, COST)).toString('hex')}`
}

export async function checkPassword(password, stored) {
  const [salt, hash] = stored.split(':').map(part => Buffer.from(part, 'hex'))
  return timingSafeEqual(await derive(password, salt, 64, COST), hash)
}
