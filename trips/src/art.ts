export type ArtEnv = { DB: D1Database, AI: Ai, ART: RateLimit, ART_MISS: RateLimit }
type Cached = { image: number[] | ArrayBuffer | null }

// One write on the D1 primary admits both a place and one of today's four
// worldwide slots. A disconnected render spends its slot and can be retried
// after its three-minute lease, but that attempt must spend another slot.
const claim = `
  INSERT INTO destination_art_slots (place_hash, started)
  SELECT ?1, unixepoch()
  WHERE (SELECT COUNT(*) FROM destination_art_slots WHERE started >= unixepoch(date('now'))) < 4
    AND NOT EXISTS (SELECT 1 FROM destination_art WHERE place_hash = ?1 AND image IS NOT NULL)
    AND NOT EXISTS (SELECT 1 FROM destination_art_slots WHERE place_hash = ?1 AND started > unixepoch() - 180)
  RETURNING started
`

function placeName(input: unknown): string | null {
  if (!input || typeof input !== 'object' || Object.keys(input).length !== 1 || !('place' in input)) return null
  if (typeof input.place !== 'string' || [...input.place].length > 120) return null
  const name = input.place.normalize('NFKC').replace(/\p{Zs}+/gu, ' ')
  if ([...name].length > 120 || !/\p{L}/u.test(name) || /[^\p{L}\p{M}\p{N} .,·・،'’()&/‐‑–-]/u.test(name)) return null
  return name.replace(/[’]/g, "'").replace(/[‐‑–]/g, '-').replace(/ *, */g, ', ').trim()
}

function prompt(place: string): string {
  return [
    'Full-bleed square travel illustration, a limited-edition 1970s screen print.',
    'Geographic destination "' + place + '". Show the distinctive landmarks and landscape of that place.',
    'Bold interlocking silhouettes, one iconic landmark in the middle, dramatic light and long shadows.',
    'Views through a wide travel window, layered rolling scenery, sweeping lines leading into the distance.',
    'Flat inks of deep petrol blue, warm ivory, persimmon orange and turquoise. Subtle print grain.',
    'Only architecture and landscape. No people, lettering, titles, signs, logos, borders or text.'
  ].join(' ')
}

function decodeJpeg(encoded: string | undefined): Uint8Array<ArrayBuffer> {
  if (!encoded || encoded.length > 1333336) throw Error()
  const binary = atob(encoded)
  const bytes = new Uint8Array(binary.length)
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i)
  if (bytes.length > 1000000 || bytes[0] !== 255 || bytes[1] !== 216 || bytes[2] !== 255 ||
      bytes.at(-2) !== 255 || bytes.at(-1) !== 217) throw Error()
  return bytes
}

export async function destinationArt(req: Request, env: ArtEnv, cors: Record<string, string>) {
  const fail = (status: number, error: string, retry?: number) => Response.json({ error }, {
    status, headers: { ...cors, ...(retry ? { 'Retry-After': String(retry) } : {}) }
  })
  const image = (data: Uint8Array<ArrayBuffer>, cache: 'HIT' | 'MISS') => new Response(data, {
    headers: { ...cors, 'Content-Type': 'image/jpeg', 'X-Art-Cache': cache }
  })
  if (req.method !== 'POST') return fail(405, 'POST required')
  const client = { key: req.headers.get('CF-Connecting-IP') || 'local' }
  if (!(await env.ART.limit(client)).success) return fail(429, 'Try again in one minute', 60)
  if (req.headers.get('Content-Type')?.split(';')[0].trim().toLowerCase() !== 'application/json') {
    return fail(415, 'JSON required')
  }
  const length = Number(req.headers.get('Content-Length') ?? -1)
  if (!Number.isInteger(length) || length < 0 || length > 2048) return fail(413, 'Provide up to 2 KiB')
  const name = placeName(await req.json().catch(() => null))
  if (!name) return fail(400, 'Provide one place name up to 120 characters')

  const digest = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(name.toLowerCase()))
  const cached = async () => {
    const row = await env.DB.prepare('SELECT image FROM destination_art WHERE place_hash = ?')
      .bind(digest).first<Cached>()
    if (row?.image) return image(new Uint8Array(row.image), 'HIT')
    const pending = await env.DB.prepare(
      'SELECT 1 FROM destination_art_slots WHERE place_hash = ? AND started > unixepoch() - 180'
    ).bind(digest).first()
    if (pending) return fail(503, 'Artwork temporarily unavailable', 30)
    return null
  }

  const hit = await cached()
  if (hit) return hit
  if (!(await env.ART_MISS.limit(client)).success) return fail(429, 'Try again in one minute', 60)
  const slot = await env.DB.prepare(claim).bind(digest).first<{started: number}>()
  if (!slot) {
    // Another request for this same place may have won the race.
    const secondsToMidnight = 86400 - Math.floor(Date.now() / 1000) % 86400
    return (await cached()) ?? fail(429, 'Daily artwork limit reached', secondsToMidnight)
  }

  const result = await env.AI.run('@cf/black-forest-labs/flux-1-schnell', { prompt: prompt(name), steps: 4 })
    .catch(() => null)
  if (!result?.image) return fail(503, 'Rendering temporarily unavailable', 180)
  let bytes: Uint8Array<ArrayBuffer>
  try { bytes = decodeJpeg(result.image) } catch { return fail(503, 'Image unavailable', 180) }
  const saved = await env.DB.prepare(`
    INSERT INTO destination_art (place_hash, reserved_day, image) VALUES (?, date('now'), ?)
    ON CONFLICT(place_hash) DO UPDATE SET image = excluded.image, reserved_day = excluded.reserved_day
      WHERE image IS NULL
  `).bind(digest, bytes.buffer).run()
  if (saved.meta.changes !== 1) return (await cached()) ?? fail(503, 'Artwork temporarily unavailable', 30)
  return image(bytes, 'MISS')
}
