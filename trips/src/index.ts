import { destinationArt, type ArtEnv } from './art.ts'

type Env = ArtEnv & {CREATE: RateLimit, ACCESS: RateLimit}
type Row = {snapshot: string, revision: number, expires: number}
type Leg = {kind: string, title: string, date: string, time: string}
type Plan = {name: string, year: number, demo: boolean, flight: {number:string, boarding:string, gate:string} | null, bookings: Leg[]}
const origin = 'https://rock3r.github.io'
const cors = {
  'Access-Control-Allow-Origin': origin,
  'Access-Control-Allow-Headers': 'Authorization, Content-Type',
  'Access-Control-Allow-Methods': 'GET, POST, DELETE, OPTIONS',
  'Access-Control-Expose-Headers': 'X-Art-Cache, Retry-After',
  'Cache-Control': 'no-store', 'Referrer-Policy': 'no-referrer', 'X-Content-Type-Options': 'nosniff'
}
const send = (payload: unknown, status=200) => Response.json(payload, {status, headers: cors})
const fail = (status: number, error: string) => send({error},status)
async function hash(token:string) {
  const bytes = await crypto.subtle.digest("SHA-256",new TextEncoder().encode(token))
  return Array.from(new Uint8Array(bytes),n=>n.toString(16).padStart(2,'0')).join('')
}
function clean(s:unknown,limit:number) {
  if(typeof s!=='string' || !s.trim() || s.length>limit || /[\u0000-\u001f\u007f]/.test(s)) throw Error()
  return s.trim()
}
function merge(plan:Plan, items:unknown) {
  if(!Array.isArray(items) || items.length>200) throw Error()
  const next = new Map<string,Leg>()
  for(const raw of [...plan.bookings,...items]){
    const kind=clean(raw.kind,12), title=clean(raw.title,80)
    const date=clean(raw.date,10), time=clean(raw.time,5)
    if(!['Parking','Train','Flight','Hotel'].includes(kind) || !/^([01]\d|2[0-3]):[0-5]\d$/.test(time)) throw Error()
    if(plan.demo ? !/^(1[89]|2[0-6]) May$/.test(date) :
        (!/^(19|20|21)\d\d-\d\d-\d\d$/.test(date) || new Date(date).toISOString().slice(0,10)!==date)) throw Error()
    next.set(JSON.stringify([kind,title.toLowerCase(),date,time]),{kind,title,date,time})
  }
  if(next.size>200) throw Error()
  plan.bookings=[...next.values()].sort((a,b)=>(a.date+a.time).localeCompare(b.date+b.time))
  return plan
}
function gate(value:unknown){
  if(value!=='B12' && value!=='B18') throw Error()
  return value
}
async function run(req:Request,env:Env,ctx:ExecutionContext) {
  const path=new URL(req.url).pathname
  if(req.headers.has('Origin') && req.headers.get('Origin')!==origin) return fail(403,'Unknown origin')
  if(req.method==='OPTIONS') return new Response(null,{status:204,headers:cors})
  if(path==='/v1/art') {
    const render = destinationArt(req,env,cors)
    // Let a reserved poster finish caching when its requesting screen goes away.
    ctx.waitUntil(render.then(() => undefined, () => undefined))
    return render
  }
  if(req.method==='GET' && (path==='/' || path==='/health')) return send({name:'Viaggio',mock:true,version:1,guide:'https://github.com/rock3r/viaggio/tree/main/trips'})
  const create=req.method==='POST' && path==='/v1/session'
  const limiter=create?env.CREATE:env.ACCESS
  if(!(await limiter.limit({key:req.headers.get('CF-Connecting-IP')||'local'})).success)return fail(429,'Try again in one minute')
  const token=create?crypto.randomUUID().replaceAll('-',''):req.headers.get('Authorization')?.match(/^Bearer ([0-9a-f]{32})$/)?.[1]
  if(!token) return fail(401,'Trip key required')
  const id=await hash(token)
  const db=env.DB, now=Date.now()
  let input:Record<string,unknown>={}
  if(req.method==='POST'){
    if(!req.headers.get('Content-Type')?.startsWith('application/json'))return fail(415,'JSON required')
    const length=Number(req.headers.get('Content-Length')??-1)
    if(length<0 || length>65536)return fail(413,'Provide a payload up to 64 KiB')
    try{
      input=await req.json()
      if(!input || typeof input!=='object')throw Error()
    }catch{return fail(400,'Invalid JSON')}
  }
  if(create) {
    const expires=now+7*86400000
    let plan:Plan
    try {
      const demo=input.demo===true
      plan=merge({name:demo?'Tokyo':clean(input.name,60), year:demo?2027:0, demo, bookings:[],
        flight:demo?{number:'NH 208',boarding:'10:25',gate:gate(input.gate)}:null},input.bookings)
    } catch {return fail(400,'Invalid trip or bookings')}
    await db.prepare('INSERT INTO trips(digest,snapshot,expires) VALUES (?,?,?)').bind(id,JSON.stringify(plan),expires).run()
    return send({...plan,key:token,expires,revision:1},201)
  }
  if(req.method==='DELETE' && path==='/v1/session'){
    await db.prepare('DELETE FROM trips WHERE digest=?').bind(id).run()
    return send({closed:true})
  }
  for(let attempt=0;attempt<3;attempt++){
    const row=await db.prepare('SELECT snapshot,revision,expires FROM trips WHERE digest=? AND expires>?').bind(id,now).first<Row>()
    if(!row)return fail(404,'Unknown or expired trip')
    const plan:Plan=JSON.parse(row.snapshot)
    if(req.method==='GET' && path==='/v1/trip')return send({...plan,expires:row.expires,revision:row.revision})
    if(req.method==='GET' && path==='/v1/flight')return send({flight:plan.flight,revision:row.revision})
    if(req.method!=='POST')return fail(404,'Unknown endpoint')
    try {
      if(path==='/v1/gate' && plan.flight)plan.flight.gate=gate(input.gate)
      else if(path==='/v1/bookings')merge(plan,input.bookings)
      else return fail(404,'Unknown endpoint')
    } catch {return fail(400,'Invalid gate or booking batch')}
    const wr=await db.prepare('UPDATE trips SET snapshot=?, revision=revision+1 WHERE digest=? AND revision=?')
      .bind(JSON.stringify(plan),id,row.revision).run()
    if(wr.meta.changes)return send({...plan,expires:row.expires,revision:row.revision+1})
  }
  return fail(409,'Trip changed. Refresh and try again')
}
export default {
  async fetch(req:Request,env:Env,ctx:ExecutionContext){
    try{return await run(req,env,ctx)}catch{return fail(503,'Service temporarily unavailable')}
  },
  async scheduled(_event:ScheduledController,env:Env){
    await env.DB.prepare('DELETE FROM trips WHERE expires<=?').bind(Date.now()).run()
    await env.DB.prepare("DELETE FROM destination_art WHERE reserved_day < date('now','-60 days')").run()
    await env.DB.prepare("DELETE FROM destination_art_slots WHERE started < unixepoch('now','-1 day')").run()
  }
} satisfies ExportedHandler<Env>
