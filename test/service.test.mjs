import test from 'node:test'
import assert from 'node:assert/strict'
import { once } from 'node:events'
import { createTripServer } from '../service/api.mjs'
import { handler } from '../service/mcp.mjs'

const token = 'isolated-test-key'

async function api(t) {
  const server = createTripServer(token)
  server.listen(0, '127.0.0.1')
  await once(server, 'listening')
  t.after(() => server.close())
  return async (where, body, auth = token) => {
    const response = await fetch('http://127.0.0.1:' + server.address().port + '/v1/' + where, {
      method: body ? 'POST' : 'GET',
      headers: { authorization: 'Bearer ' + auth },
      body: body && JSON.stringify(body)
    })
    return { status: response.status, ...(await response.json()) }
  }
}

test('device and MCP see the same gate, including simulated changes', async t => {
  const request = await api(t)
  const handle = handler(() => request('trip'))
  const invoke = (method, params) => handle({ id: 1, method, params, jsonrpc: '2.0' })
  assert.equal((await request('trip', null, 'unauthorized')).status, 401)
  assert.equal((await invoke('initialize')).result.protocolVersion, '2025-06-18')
  assert.equal(await handle({ jsonrpc: '2.0', method: 'notifications/initialized' }), undefined)
  assert.deepEqual((await invoke('tools/list')).result.tools.map(t => t.name), ['get_itinerary', 'get_flight'])
  assert.equal((await invoke('tools/call', { name: 'write' })).error.code, -32602)
  assert.equal((await request('gate', { gate: 'A01' })).status, 400)
  const gate = async () => JSON.parse((await invoke('tools/call', { name: 'get_flight' })).result.content[0].text).gate
  assert.equal(await gate(), 'B12')
  await request('gate', { gate: 'B18' })
  assert.equal(await gate(), 'B18')
})

test('batches are atomic, deduplicated and omit private notes', async t => {
  const request = await api(t)
  const item = { kind: 'Train', title: 'Narita', date: '20 May', time: '09:43', note: 'SECRET' }
  assert.equal((await request('bookings', { bookings: [item, { ...item, time: '25:01' }] })).status, 400)
  assert.equal((await request('trip')).bookings.length, 5)
  await Promise.all([item, item].map(b => request('bookings', { bookings: [b] })))
  const data = await request('trip')
  assert.equal(data.bookings.length, 6)
  assert.equal(data.bookings[4].title, item.title)
  assert(!JSON.stringify(data).includes('SECRET'))
})

test('MCP errors never echo configuration or pairing keys', async () => {
  const run = handler(async () => { throw new Error(token) })
  const response = await run({ jsonrpc: '2.0', id: 9, method: 'tools/call', params: { name: 'get_itinerary' } })
  assert(response.result.isError)
  assert(!JSON.stringify(response).includes(token))
})
