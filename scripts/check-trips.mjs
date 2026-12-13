// Live test. Only use keys issued to this run. Never log response bodies or credentials.
import { isDeepStrictEqual } from 'node:util'

const origin = 'https://viaggio.seebs.biz'
const sessions = new Set()
const canary = 'fictional-private-note'
const train = { kind: 'Train', title: 'Sample airport express', date: '19 May', time: '09:05' }
const hotel = { kind: 'Hotel', title: 'Sample hotel', date: '19 May', time: '15:00' }
const flight = { number: 'NH 208', boarding: '10:25', gate: 'B12' }
let interrupted = false
let cleaning = false
let phase = 'health'
class CheckError extends Error {}

// Complete an in-flight create and collect its key before processing an interruption.
for (const signal of ['SIGINT', 'SIGTERM']) process.on(signal, () => { interrupted = true })

function check(condition, message) {
  if (!condition) throw new CheckError(message)
}

async function request(path, { key, body, method = body ? 'POST' : 'GET', status = 200 } = {}) {
  if (interrupted && !cleaning) throw new CheckError('interrupted')
  const headers = {}
  if (key) headers.Authorization = 'Bearer ' + key
  if (body) headers['Content-Type'] = 'application/json'
  const response = await fetch(origin + path, {
    method, headers, body: JSON.stringify(body), redirect: 'error', signal: AbortSignal.timeout(10000)
  })
  const data = await response.json()
  const creating = path === '/v1/session' && method === 'POST'
  if (creating && typeof data.key === 'string') sessions.add(data.key)
  check(response.status === status, `${method} ${path} returned ${response.status}, expected ${status}`)
  check(response.headers.get('cache-control')?.includes('no-store'), 'missing no-store')
  check(!JSON.stringify(data).includes(canary), 'a private field was echoed')
  if (creating) check(/^[0-9a-f]{32}$/.test(data.key), 'missing session key')
  else check(!Object.hasOwn(data, 'key'), 'unexpected key in response')
  return data
}

async function exercise() {
  const health = await request('/health')
  check(health.name === 'Viaggio' && health.mock === true, 'unexpected service')
  phase = 'authorization'
  await request('/v1/trip', { status: 401 })
  await request('/v1/gate', { body: { gate: 'B18' }, status: 401 })

  phase = 'demo creation and privacy'
  const demo = await request('/v1/session', {
    status: 201, body: { demo: true, gate: 'B12', bookings: [{ ...hotel, note: canary }] }
  })
  const key = demo.key
  check(demo.demo && demo.name === 'Tokyo' && demo.year === 2027, 'unexpected demo')
  check(demo.revision === 1 && demo.expires > Date.now(), 'unexpected session metadata')
  check(isDeepStrictEqual(demo.bookings, [hotel]), 'unexpected public fields')
  check(isDeepStrictEqual(demo.flight, flight), 'unexpected initial flight')

  phase = 'merge and duplicate handling'
  const merged = await request('/v1/bookings', {
    key, body: { bookings: [{ ...train, note: canary }, { ...hotel, title: hotel.title.toUpperCase() }, hotel] }
  })
  check(isDeepStrictEqual(merged.bookings, [train, hotel]), 'duplicate or unsorted bookings')
  const replay = await request('/v1/bookings', { key, body: { bookings: [train] } })
  check(isDeepStrictEqual(replay.bookings, [train, hotel]), 'retry duplicated a booking')

  phase = 'date, time and gate validation'
  for (const invalid of [{ date: '17 May' }, { date: '27 May' }, { date: '2027-05-19' }, { time: '24:00' }]) {
    await request('/v1/bookings', {
      key, status: 400, body: { bookings: [{ ...hotel, date: '20 May' }, { ...train, ...invalid }] }
    })
  }
  await request('/v1/gate', { key, body: { gate: 'B19' }, status: 400 })
  check(isDeepStrictEqual(await request('/v1/trip', { key }), replay), 'a rejected write changed the trip')

  phase = 'gate propagation'
  const updated = await request('/v1/gate', { key, body: { gate: 'B18' } })
  check(updated.revision === replay.revision + 1, 'unexpected revision')
  const current = await request('/v1/flight', { key })
  check(isDeepStrictEqual(current, { flight: { ...flight, gate: 'B18' }, revision: updated.revision }),
    'flight and itinerary disagree')
  check(isDeepStrictEqual(await request('/v1/trip', { key }), updated), 'gate update was not persisted')

  phase = 'independent trip and leap dates'
  const parking = { kind: 'Parking', title: 'Sample airport car park', date: '2028-02-29', time: '08:00' }
  const custom = await request('/v1/session', {
    status: 201, body: { name: 'Fictional leap day', bookings: [parking] }
  })
  check(custom.key !== key && !custom.demo && custom.flight === null, 'unexpected custom trip')
  await request('/v1/gate', { key: custom.key, body: { gate: 'B12' }, status: 404 })
  for (const date of ['2027-02-29', '2028-04-31', '19 May']) {
    await request('/v1/bookings', {
      key: custom.key, status: 400, body: { bookings: [{ ...parking, date }] }
    })
  }
  const other = await request('/v1/trip', { key: custom.key })
  check(isDeepStrictEqual(other.bookings, [parking]), 'unexpected custom bookings')
  check(isDeepStrictEqual(await request('/v1/trip', { key }), updated), 'sessions were not isolated')
}

try {
  await exercise()
} catch (error) {
  // Only surface our own assertions. Network and JSON errors can contain response fragments.
  const detail = error instanceof CheckError ? error.message : 'network or invalid response'
  console.error(`Viaggio smoke check failed during ${phase} (${detail}).`)
  process.exitCode = 1
} finally {
  cleaning = true
  for (const key of sessions) {
    try {
      const closed = await request('/v1/session', { key, method: 'DELETE' })
      await request('/v1/trip', { key, status: 404 })
      check(closed.closed === true, 'missing deletion acknowledgement')
    } catch {
      console.error('Could not confirm deletion of a fictional session.')
      process.exitCode = 1
    }
  }
}
if (!process.exitCode) console.log('Viaggio live checks passed. Both fictional sessions were deleted and verified absent.')
