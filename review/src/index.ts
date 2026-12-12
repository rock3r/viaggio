
const digest = async (value: string) => {
  const hash = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(value))
  return Array.from(new Uint8Array(hash), byte => byte.toString(16).padStart(2, '0')).join('')
}
const origin = 'https://rock3r.github.io'
export default {
  async fetch(req: Request, env: { DB: D1Database }): Promise<Response> {
    const headers = {
      'Access-Control-Allow-Origin': origin,
      'Access-Control-Allow-Headers': 'Authorization, Content-Type, X-Writer',
      'Access-Control-Allow-Methods': 'GET, POST, DELETE, OPTIONS',
      'Access-Control-Max-Age': '3600',
      'Cache-Control': 'private, no-store',
      'Referrer-Policy': 'no-referrer'
    }
    const send = (payload: unknown, status = 200) => Response.json(payload, { headers, status })
    if (new URL(req.url).pathname !== '/notes') return send({}, 404)
    if (req.method === 'OPTIONS') return new Response(null, { status: 204, headers })
    if (req.headers.has('Origin') && req.headers.get('Origin') !== origin) return send({}, 403)
    const key = req.headers.get('Authorization')?.match(/^Bearer ([A-Za-z0-9_-]{32})$/)?.[1]
    const writer = req.headers.get('X-Writer') ?? ''
    if (!key || !/^[a-z0-9-]{36}$/.test(writer)) return send({}, 401)
    const room = await digest(key)
    const owner = await digest(key + writer)
    const db = env.DB
    if (!await db.prepare('SELECT id FROM rooms WHERE id = ?').bind(room).first()) return send({}, 403)
    if (req.method === 'GET') {
      const rows = await db.prepare('SELECT id, author, body, target, created, owner = ? AS mine FROM comments WHERE room = ? ORDER BY created DESC LIMIT 500').bind(owner, room).all()
      return send(rows.results)
    }
    if (!['POST','DELETE'].includes(req.method)) return send({}, 405)
    if (Number(req.headers.get('Content-Length') ?? 0) > 8192) return send({}, 413)
    const payload = await req.json<Record<string, unknown>>().catch(() => null)
    if (!payload || typeof payload.id !== 'string' || !/^[a-z0-9-]{36}$/.test(payload.id)) return send({}, 400)
    if (req.method === 'DELETE') {
      await db.prepare('DELETE FROM comments WHERE room = ? AND id = ? AND owner = ?').bind(room, payload.id, owner).run()
      return send({ok:true})
    }
    const { id, author, body, target } = payload
    if (typeof author !== 'string' || !author.trim() || author.length > 40 ||
        typeof body !== 'string' || !body.trim() || body.length > 1200 ||
        typeof target !== 'string' || !/^[a-z0-9:-]{1,90}$/.test(target)) return send({}, 400)
    const now = Date.now()
    const result = await db.prepare(`INSERT OR IGNORE INTO comments
      SELECT ?,?,?,?,?,?,? WHERE (SELECT COUNT(*) FROM comments WHERE room = ? AND owner = ? AND created > ?) < 15
      AND (SELECT COUNT(*) FROM comments WHERE room = ?) < 500`)
      .bind(id, room, owner, author.trim(), target, body.trim(), now, room, owner, now - 60_000, room).run()
    return result.meta.changes ? send({ok:true}, 201) : send({}, 429)
  }
} satisfies ExportedHandler<{ DB: D1Database }>
