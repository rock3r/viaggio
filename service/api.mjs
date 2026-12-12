// Local studio companion. One volatile demonstration trip, reachable only on loopback.
import { createServer } from 'node:http'
import { randomBytes } from 'node:crypto'
import { pathToFileURL } from 'node:url'

const itinerary = [
  ['Parking', 'Malpensa P2', '18 May', '08:40'],
  ['Flight', 'Milan to Tokyo', '18 May', '11:10'],
  ['Train', 'Haneda to Shinagawa', '19 May', '09:05'],
  ['Hotel', 'Hotel Kumo', '19 May', '15:00'],
  ['Flight', 'Tokyo to Milan', '26 May', '12:45']
].map(([kind, title, date, time]) => ({ kind, title, date, time }))

function validate(item) {
  const { kind, title, date, time } = item
  if (!['Parking', 'Flight', 'Train', 'Hotel'].includes(kind) ||
    typeof title !== 'string' || title.trim().length === 0 || title.length > 80 ||
    /[\x00-\x1f]/.test(title) ||
    typeof date !== 'string' || !/^(1[89]|2[0-6]) May$/.test(date) ||
    typeof time !== 'string' || !/^([01]\d|2[0-3]):[0-5]\d$/.test(time)) {
    throw new Error('Invalid booking')
  }
  // Accept only the four public fields. Notes stay on the device.
  return { kind, title: title.trim(), date, time }
}

const key = b => JSON.stringify([b.kind, b.title.toLowerCase(), b.date, b.time])
const compare = (a, b) => (a.date + a.time).localeCompare(b.date + b.time)

export function createTripServer(token) {
  if (!token || token.length < 12) throw new Error('Use a token at least 12 characters long')
  let rows = new Map(itinerary.map(item => [key(item), item]))
  let gate = 'B12'
  return createServer(async (req, res) => {
    function send(code, body) {
      res.writeHead(code, { 'content-type': 'application/json', 'cache-control': 'no-store' })
      res.end(JSON.stringify(body))
    }
    const snapshot = () => ({
      name: 'Tokyo', year: 2027, demo: true, flight: { number: 'NH 208', boarding: '10:25', gate },
      bookings: [...rows.values()].sort(compare)
    })
    if (req.headers.authorization !== 'Bearer ' + token) return send(401, { error: 'Pairing required' })
    if (req.method === 'GET' && req.url === '/v1/trip') return send(200, snapshot())
    if (req.method !== 'POST' || !['/v1/bookings', '/v1/gate'].includes(req.url)) {
      return send(404, { error: 'Unknown endpoint' })
    }
    try {
      const chunks = []
      let size = 0
      for await (const chunk of req) {
        size += chunk.length
        if (size > 65536) return send(413, { error: 'Batch too large' })
        chunks.push(chunk)
      }
      const payload = JSON.parse(Buffer.concat(chunks).toString('utf8'))
      if (req.url === '/v1/gate') {
        if (!['B12', 'B18'].includes(payload.gate)) throw new Error()
        gate = payload.gate
      } else {
        const batch = payload.bookings.map(validate)
        const next = new Map(rows)
        for (const item of batch) next.set(key(item), item)
        if (next.size > 200) return send(409, { error: 'Trip is full' })
        rows = next
      }
      return send(200, snapshot())
    } catch {
      return send(400, { error: 'Invalid trip data' })
    }
  })
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const token = process.env.VIAGGIO_KEY || randomBytes(12).toString('hex')
  createTripServer(token).listen(8714, '127.0.0.1', () => {
    console.error('Viaggio demo running on 127.0.0.1 port 8714')
    if (!process.env.VIAGGIO_KEY) console.error('Session key', token)
  })
}
