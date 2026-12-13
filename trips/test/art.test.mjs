import { test } from 'node:test'
import assert from 'node:assert/strict'
import { DatabaseSync } from 'node:sqlite'
import { readFileSync } from 'node:fs'
import worker from '../src/index.ts'

// Exercise the actual admission SQL and request handler offline. No model or account needed.
function fixture() {
  const db = new DatabaseSync(':memory:')
  db.exec(readFileSync(new URL('../schema.sql', import.meta.url), 'utf8'))
  const DB = { prepare: sql => ({ bind: (...params) => {
    const stmt = db.prepare(sql)
    const args = params.map(arg => arg instanceof ArrayBuffer ? new Uint8Array(arg) : arg)
    return {
      async first() { return stmt.get(...args) ?? null },
      async run() { return { meta: stmt.run(...args) } }
    }
  } }) }
  const bytes = Buffer.from([255, 216, 255, 0, 255, 217])
  const prompts = []
  const allow = { limit: async () => ({ success: true }) }
  const env = {
    DB, ART: allow, ART_MISS: allow,
    AI: { async run(model, args) {
      assert.equal(model, '@cf/black-forest-labs/flux-1-schnell')
      assert.equal(args.steps, 4)
      prompts.push(args.prompt)
      return { image: bytes.toString('base64') }
    } }
  }
  const post = (payload, headers = {}) => {
    const body = JSON.stringify(payload)
    const req = new Request('https://example.test/v1/art', {
      method: 'POST', body,
      headers: { 'Content-Type': 'application/json; charset=utf-8', 'Content-Length': Buffer.byteLength(body), ...headers }
    })
    return worker.fetch(req, env, { waitUntil() {} })
  }
  return { db, env, post, bytes, prompts }
}

test('normalizes spelling and punctuation, caches binary and keeps no raw place name', async () => {
  const { db, post, bytes, prompts } = fixture()
  for (const [place, status] of [['Reykjavík, Iceland', 'MISS'], [' REYKJAVI\u0301K ,  ICELAND ', 'HIT']]) {
    const response = await post({ place })
    assert.equal(response.status, 200)
    assert.equal(response.headers.get('Content-Type'), 'image/jpeg')
    assert.equal(response.headers.get('X-Art-Cache'), status)
    assert.deepEqual(Buffer.from(await response.arrayBuffer()), bytes)
  }
  assert.equal(prompts.length, 1)
  const row = db.prepare('SELECT * FROM destination_art').get()
  assert.equal(row.place_hash.length, 32)
  assert.deepEqual(Object.keys(row), ['place_hash', 'reserved_day', 'image'])
})

test('rejects invalid input and foreign origins before spending a generation', async () => {
  const { post, prompts, db } = fixture()
  for (const payload of [null, {}, { place: 1 }, { place: 'a'.repeat(121) }, { place: '---' },
    { place: 'A\nB' }, { place: 'A\u202eB' }, { place: 'Oslo', prompt: 'extra' }, { place: 'a@example.test' }]) {
    assert.equal((await post(payload)).status, 400)
  }
  assert.equal((await post({ place: 'a'.repeat(2100) })).status, 413)
  assert.equal((await post({ place: 'Paris' }, { Origin: 'https://example.test' })).status, 403)
  assert.equal((await post({ place: 'Paris' }, { 'Content-Type': 'text/plain' })).status, 415)
  assert.equal(prompts.length, 0)
  assert.equal(db.prepare('SELECT count(*) AS n FROM destination_art').get().n, 0)
  assert.equal(db.prepare('SELECT count(*) AS n FROM destination_art_slots').get().n, 0)
})

test('concurrent misses obtain exactly four slots, and cached reads stay available', async () => {
  const { post, prompts } = fixture()
  const places = ['東京', 'Zürich', 'São Paulo', 'Αθήνα', 'Florence', 'Seoul']
  const responses = await Promise.all(places.map(place => post({ place })))
  assert.equal(responses.filter(r => r.status === 200).length, 4)
  assert.equal(responses.filter(r => r.status === 429).length, 2)
  const place = places[responses.findIndex(r => r.status === 200)]
  assert.equal((await post({ place })).headers.get('X-Art-Cache'), 'HIT')
  assert.equal(prompts.length, 4)
})

test('a concurrent request cannot start another render of a pending place', async () => {
  const { post, env } = fixture()
  const { promise, resolve } = Promise.withResolvers()
  const { promise: started, resolve: notify } = Promise.withResolvers()
  env.AI.run = async () => { notify(); return promise }
  const first = post({ place: 'Roma' })
  await started
  assert.equal((await post({ place: 'ROMA' })).status, 503)
  resolve({ image: 'not-an-image' })
  assert.equal((await first).status, 503)
})

test('a failed attempt still consumes a slot today and can be retried tomorrow', async () => {
  const { post, env, db } = fixture()
  const original = env.AI.run
  env.AI.run = async () => { throw Error('unavailable') }
  assert.equal((await post({ place: 'Kyoto' })).status, 503)
  env.AI.run = original
  assert.equal((await post({ place: 'Kyoto' })).status, 503)
  for (const place of ['London', 'Shanghai', 'Dublin']) assert.equal((await post({ place })).status, 200)
  assert.equal((await post({ place: 'Paris' })).status, 429)
  db.exec("UPDATE destination_art_slots SET started = started - 86400")
  assert.equal((await post({ place: 'Kyoto' })).status, 200)
  assert.equal((await post({ place: 'London' })).headers.get('X-Art-Cache'), 'HIT')
})

test('a stale lease can be retried only by spending a second slot', async () => {
  const { post, env, db } = fixture()
  const original = env.AI.run
  env.AI.run = async () => ({ image: 'AQIDBA==' })
  assert.equal((await post({ place: 'Delft' })).status, 503)
  env.AI.run = original
  db.exec('UPDATE destination_art_slots SET started = started - 181')
  assert.equal((await post({ place: 'Delft' })).status, 200)
  assert.equal(db.prepare('SELECT count(*) AS n FROM destination_art_slots').get().n, 2)
  assert.equal(db.prepare('SELECT count(*) AS n FROM destination_art').get().n, 1)
})
