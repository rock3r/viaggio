const by = selector => document.querySelector(selector)
const families = [
  ['Winners', [1, 6, 9]],
  ['Organic', [1, 3, 2]],
  ['Typography', [6, 7, 4]],
  ['Retro', [9, 10, 8]]
]
const designs = {
  1: ['Hanami', '#f4d9d4', 'A wave from the lucky cat marks the minutes left. The yellow tile turns the gate into a sign you can show across the lounge.'],
  3: ['Grove', '#d2e3c9', 'Show the airport and rail connection in Japanese with a tap. Watch the crane turn as the language changes.'],
  2: ['Firefly', '#d6dbe8', 'How long can you stay here? Set your walk to the gate and watch the star mark when you need to leave.'],
  6: ['Dispatch', '#cddaf6', 'Open the photograph to unfold a departure board. The large blue number keeps a gate change in view.'],
  7: ['Interval', '#eedec1', 'Tap the countdown to trade minutes for a boarding time. The amber scale keeps your place as the numbers move.'],
  4: ['Aperture', '#d8e4ce', 'Compare the time in Milan and Tokyo over a full-bleed city photograph. A date change marks the overnight crossing.'],
  9: ['Interchange', '#f6d29a', 'One line connects every stop. Choose a booking to see its details, or open the Haneda transfer sign to find your train.'],
  10: ['Airpost', '#e7d4be', 'The ticket folds open into a pocket checklist. Stamp what you have packed and keep the rest for later.'],
  8: ['Afterglow', '#f5cabb', 'Switch between departure and arrival. The skyline changes from sunset to morning as you cross into the next day.']
}
const moments = {
  "1": "Meet at the gate",
  "2": "Time the walk",
  "3": "Translate the transfer",
  "4": "Compare local times",
  "6": "Unfold the board",
  "7": "Switch the clock",
  "8": "Watch the sunrise",
  "9": "Find the train",
  "10": "Stamp the checklist"
}
const views = [
  ['phone', 'Today', 'Today'], ['phone', 'Flight', 'Flight details'], ['phone', 'Changed', 'Gate change'],
  ['phone', 'Plan', 'Itinerary'], ['phone', 'Booking', 'Hotel'], ['phone', 'Add', 'Import email'],
  ['phone', 'Share', 'Share trip'], ['narrow', 'Today', '320 dp · 130% type'],
  ['narrow', 'Flight', '320 dp · Flight'], ['tablet', 'Today', 'Tablet · Today'], ['tablet', 'Plan', 'Tablet · Itinerary'],
  ['phone', 'Manual', 'Enter manually'], ['widget', 'Change', 'Widget + Live Update'],
  ['system','Trips','My trips'], ['system','Actions','Booking actions'], ['system','Cloud','Device sharing'], ['system','Planner','Personal itinerary'],
  ['system','Cover','Lisbon · ImageGen on Android'], ['print','lisbon-openai.webp','Lisbon · ImageGen'],
  ['print','lisbon-nano-banana-3.jpg','Lisbon · Nano Banana 3'], ['system','Banana','Lisbon · Nano Banana 3 on Android'],
  ['system','Iceland','Reykjavík · FLUX on Android'],
  ['system','LisbonToday','Lisbon · Today'], ['landscape','LisbonWide','Lisbon · Landscape'],
  ['landscape','LisbonTrain','Porto train · Local time'], ['system','Inbox','AppFunctions · Review'],
  ['system','NextFlight','Trip widget · Flight'], ['system','NextTrain','Trip widget · Train']
]

const betaViews = [22,23,24,25,26,27]
const all = selector => [...document.querySelectorAll(selector)]
const ids = families.slice(1).flatMap(f => f[1])
const themes = {
  // Ink, background, panel, stage, accent, on accent, sun, highlight
  1: ['561237','fff9f3','ffe5df','ffbaca','7c0a3e','fff9f3','ffc13c','ed2452','Fraunces + Outfit','Petals & plum','7C0A3E FFADC1 FFC13C FFF1E9 EF2451'],
  3: ['063e32','f8f6e8','dfeccf','97cfad','005348','fff8dd','c3e569','fa4d1f','Fraunces + Manrope','Forest & vermilion','005348 BDDC61 F2461D F2F1DF 79AF8C'],
  2: ['f4f4ff','101325','1c203d','242a53','e0ff73','171932','474b95','65eed6','Outfit + Manrope','Midnight & citron','111325 232844 DEFF78 67F4CD 9B9BEB'],
  6: ['161723','f8f8ff','e4e9ff','b6c8ff','153fde','ffffff','fffdf3','173df4','Barlow Condensed + Plex Mono','Cobalt & newsprint','11131B 153FDE CDD7FC F9F9F9'],
  7: ['fffaec','191c20','26292e','393936','ffc05c','191c20','98622c','ffb54d','Manrope + Plex Mono','Amber on graphite','191C20 FFC05C FFFBED 7C7A77'],
  4: ['f9f8ed','121311','242621','383d2d','d8fe66','10100f','181914','d8fe66','Manrope + Plex Mono','Silver & lime','111210 F7F6EE D8FE66 747770'],
  9: ['fff1d9','131415','202222','343333','ffc74c','151515','ffbc4c','fa663d','Barlow Condensed + Outfit','Transit inks','E34E39 FF7241 FFC74C 5DC7B6 131415'],
  10:['ffeed0','0b1821','102e42','1a435a','ffedc9','102536','ffecc0','ff7449','Barlow Condensed + Outfit','Paper & navy','0A2B45 FFEECF FF7241 59BBBA'],
  8: ['fff3da','10100f','211d1a','342420','ff8050','160f0c','ffbc45','ff643b','Outfit + Plex Mono','Sunset & ink','10100F FF7241 FFC74C E34E39 FFF2DA']
}
const icons = {
  chat:'M4 4h16v13H9l-5 4z M8 9h8 M8 12h5',
  share:'M8 11l8-5M8 13l8 5 M6 9a3 3 0 1 0 .01 0M18 2a3 3 0 1 0 .01 0M18 16a3 3 0 1 0 .01 0',
  play:'M6 3l14 9L6 21Z',pause:'M6 4v16h4V4zM14 4v16h4V4z',
  prev:'M20 12H4m7-7-7 7 7 7',next:'M4 12h16m-7-7 7 7-7 7',
  close:'M6 6l12 12M6 18 18 6',expand:'M4 10V4h6m4 0h6v6M4 14v6h6m4 0h6v-6',
  portrait:'M7 2.5h10q1 0 1 1v17q0 1-1 1H7q-1 0-1-1v-17q0-1 1-1zM11 18.5h2',
  landscape:'M3 6h18q1 0 1 1v10q0 1-1 1H3q-1 0-1-1V7q0-1 1-1zM18.5 11v2',
  foldable:'M12 5 3 3v16l9 2 9-2V3L12 5v16',
  tablet:'M3 4.5h18q1 0 1 1v13q0 1-1 1H3q-1 0-1-1v-13q0-1 1-1zM10 16.5h4'
}
const icon = name => '<svg width="21" height="21" viewBox="0 0 24 24" fill="'+(['play','pause'].includes(name)?'currentColor':'none')+'" aria-hidden="true"><path d="'+icons[name]+'" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round"/></svg>'
all('[data-icon]').forEach(node => node.innerHTML = icon(node.dataset.icon))
const signs = {
  1:'<g fill="#e52b64">'+[0,72,144,216,288].map(a=>'<ellipse transform="rotate('+a+' 20 20)" cx="20" cy="10" rx="8" ry="9"/>').join('')+'</g><circle cx="20" cy="20" r="5" fill="#ffc346"/>',
  3:'<circle cx="20" cy="20" r="18" fill="#145949"/><path fill="#c8e66c" d="M8 23Q12 8 29 10L18 21 32 13Q28 33 12 28L24 16Z"/>',
  2:'<circle cx="20" cy="20" r="19" fill="#242955"/><path fill="#dcff7a" d="M20 4Q22 18 35 20Q22 22 20 36Q18 22 5 20Q18 18 20 4"/>',
  6:'<rect x="2" y="3" width="36" height="34" rx="7" fill="#1942ef"/><path fill="white" d="M8 12h24v4H8zM8 19h24v3H8zM8 25h10v3H8z"/>',
  7:'<circle cx="20" cy="20" r="17" fill="#ffb940"/><path d="M20 8v12l9 5" fill="none" stroke="#291d14" stroke-width="3"/>',
  4:'<circle cx="20" cy="20" r="18" fill="#252522"/><circle cx="20" cy="20" r="10" fill="none" stroke="#ddff66" stroke-width="4"/><circle cx="25" cy="15" r="3" fill="white"/>',
  9:'<circle cx="20" cy="20" r="17" fill="#171719" stroke="#ffc74c" stroke-width="4"/><circle cx="20" cy="20" r="8" fill="#ffc74c"/>',
  10:'<g transform="rotate(-20 20 20)"><rect x="2" y="8" width="36" height="24" rx="5" fill="#ff854e"/><path d="M26 8v24" stroke="white" stroke-width="3" stroke-dasharray="3 2"/><path d="M8 19h12v3H8Z" fill="#212d40"/></g>',
  8:'<circle cx="20" cy="20" r="17" fill="#ff5939"/><path d="M4 23h32M6 28h28M11 33h18" stroke="#ffcd5c" stroke-width="3"/>'
}
const sign = id => '<svg viewBox="0 0 40 40" aria-hidden="true">'+signs[id]+'</svg>'
const sizes = [...Object.keys(icons).slice(-4),'encore']
const scenes = [0,1,2,3,4,5,11,6,12,7,8,9,10]
const movies = [
  ['Gate change','gate-change.mp4','Hanami, Dispatch and Interchange'],
  ['Gestures','gestures.mp4','Hanami, Interval and Airpost'],
  ['Gate sign','motion/gestures/1.mp4','Hanami'],
  ['Clock swap','motion/gestures/7.mp4','Interval'],
  ['Hotel ticket','motion/gestures/10.mp4','Airpost']
]
const player = by('#player'), video = by('video'), seek = by('input[type=range]')
const large=by('#large'), still=by('#still')
const url = new URL(location.href)
const param = key => Number(url.searchParams.get(key))
let design=ids.includes(param('d')) ? param('d') : 9
let layout=sizes.includes(url.searchParams.get('layout'))?url.searchParams.get('layout'):(design===9?'portrait':'encore')
let group=families[param('family')]?param('family'):0
let scene=scenes.includes(param('scene'))?param('scene'):0
let film=movies[param('film')]?param('film'):0
let tab=url.searchParams.has('prints')?'prints':url.searchParams.has('family')?'compare':url.searchParams.has('film')?'films':'design'
let zoom=null
const cap = text => text==='encore'?'Spotlight':text[0].toUpperCase()+text.slice(1)
const clockText = t => Math.floor(t/60)+':'+String(Math.floor(t%60)).padStart(2,'0')
const screenSrc = (id, index) => views[index][0]==='print'?'prints/'+views[index][1]:index>=13?'screens/system/'+views[index][1]+'.webp':'screens/'+views[index][0]+'/'+id+'-'+views[index][1]+'.webp'+(id===9?'?v=6':'')
const nameOf = id => designs[id][0]
const familyOf = id => families.findIndex((f,n)=>n && f[1].includes(id))
const deviceName = key => key==='foldable'?'Expanded foldable':cap(key)
for(const anchor of all('.board'))anchor.href=(location.protocol==='file:'?'https://rock3r.github.io/viaggio/flight/':'flight/index.html')+location.hash
for(const anchor of all('.archive'))anchor.href='studio/index.html'+location.hash
by('#home').href='index.html'+location.hash
function button(label, action, container, html) {
  const b=document.createElement('button')
  b.type='button'
  if (html) b.innerHTML=html
  else b.textContent=label
  b.setAttribute('aria-label',label)
  b.onclick=action
  by(container).append(b)
  return b
}
function pressed(selector, index){
  all(selector).forEach((b,i)=>b.setAttribute('aria-pressed',String(i===index)))
}
let toastId
function hint(message){
  const node=by('#toast')
  node.hidden=false
  node.textContent=message
  clearTimeout(toastId)
  toastId=setTimeout(()=>node.hidden=true,2400)
}
function viewURL(includeTime=false, includeKey=true){
  const link=new URL(location.protocol==='file:'?'https://rock3r.github.io/viaggio/':location.href)
  link.search=''
  if(!includeKey)link.hash=''
  if(tab==='design'){
    link.searchParams.set('d',design)
    link.searchParams.set('layout',layout)
  }else if(tab==='prints')link.searchParams.set('prints','1')
  else if(tab==='films')link.searchParams.set('film',film)
  else{
    link.searchParams.set('family',group)
    link.searchParams.set('scene',scene)
  }
  if(tab==='prints'&&!zoom)return link.href
  if(zoom)link.searchParams.set('image',zoom.join('-'))
  else if(includeTime && tab!=='compare')link.searchParams.set('t',video.currentTime.toFixed(6))
  return link.href
}
function sync(){
  if(location.protocol!=='file:')history.replaceState(null,'',viewURL())
  document.title=(tab==='design'?nameOf(design):tab==='films'?movies[film][0]:tab==='prints'?'Prints':'Compare')+' · Viaggio'
}
function brand(id){
  const t=themes[id]
  const root=document.documentElement
  ;['ink','page','soft','stage','accent','contrast','sun','hot'].forEach((key,i)=>root.style.setProperty('--'+key,'#'+t[i]))
  root.style.setProperty('--meta',[4,7,8,9,10,2].includes(id)?'#fff9ef':'#271320')
  root.dataset.family=familyOf(id)-1
  root.dataset.design=id
  by('meta[name=theme-color]').content='#'+t[1]
}
function illustration(id){
  const flight='<svg class="route" viewBox="0 0 550 180" preserveAspectRatio="xMinYMax meet"><path d="M-14 145C94 175 241 88 168 59S100 158 283 58" stroke="currentColor" opacity=".65" stroke-width="2.5" stroke-dasharray="7 7" fill="none"/><path d="M266 34l14-4 14 10 18-7q13-5 14 1t-11 9l-15 5-7 20-9 4 1-19-14 4-8-10 5-2 7 4 9-4Z" fill="currentColor"/></svg>'
  if(id===1)return flight+'<img class="cat" src="studio/hanami.svg" alt="">'
  if(id===2||id===3)return '<img src="studio/'+nameOf(id).toLowerCase()+'.svg" alt="">'
  if(id===9)return '<svg class="route" viewBox="0 0 550 190" preserveAspectRatio="xMinYMax meet"><circle cx="297" cy="104" r="83" fill="#ee563e"/><path d="M-20 174L195 58L365 180Z" fill="#fff1d9"/><path d="M-10 115L108 99L152 120L264 93L430 180H-10Z" fill="#323337"/><path d="M0 166L240 139L363 114L446 139L521 178H0Z" fill="#5dc7b6"/><path d="M0 191V173L168 146L287 161L400 137L558 178V191Z" fill="var(--page)"/><path fill="#ffc74c" transform="translate(358 34) rotate(-23) scale(.8)" d="M0 20H34L12 -7H24L59 20H88Q118 27 88 34H59L24 61H12L34 34H0L-10 47H-18L-12 27L-18 7H-10Z"/></svg>'
  if(familyOf(id)===2)return '<svg class="route" viewBox="0 0 550 170" preserveAspectRatio="xMinYMax meet"><path d="M-8 38H490M-8 149H490" stroke="currentColor" stroke-width="2"/><text fill="currentColor" x="20" y="119" style="font:700 81px Poster">MXP</text><text x="355" y="119" fill="currentColor" style="font:700 81px Poster">HND</text><path d="M169 93h155" stroke="currentColor" stroke-width="2" stroke-dasharray="3 6"/><path fill="var(--hot)" d="M195 86H225L208 60H219L249 86H279Q304 94 279 102H249L219 128H208L225 102H195L184 115H177L182 94L177 73H184Z"/></svg>'
  return '<svg viewBox="0 0 550 190" preserveAspectRatio="xMinYMax slice"><circle cx="360" cy="118" r="97" fill="var(--hot)"/>'+['#e34e39','#ff7241','#ffc74c','#5dc7b6'].map((c,i)=>'<path transform="translate(0 '+(i*15)+')" fill="none" stroke="'+c+'" stroke-width="15" d="M-25 85H120Q196 85 233 16T391 -40"/>').join('')+'<path d="M100 210L315 50L500 210Z" fill="var(--page)"/><path d="M243 104L315 50L377 103L334 86L353 109L316 84L308 107L287 87Z" fill="var(--ink)"/><path d="M0 180L195 148L266 173L420 123L630 177V196H0Z" fill="var(--stage)"/></svg>'
}
function drawDesign(){
  const id=design, t=themes[id], which=familyOf(id)
  pressed('#lineup button',ids.indexOf(id))
  by('#motif').innerHTML=sign(id)
  by('#family').textContent=id===9?'Modern retro  /  Android beta':['Organic','Typography','Modern retro'][which-1]+'  /  '+['First place','Second place','Third place'][families[which][1].indexOf(id)]
  by('#title').textContent=nameOf(id)
  by('#title').style.setProperty('--size',id===9?'6.5vw':id===4?'6.9vw':'7.5vw')
  by('#story').textContent=designs[id][2]
  by('#moment').textContent=moments[id]
  by('.art').innerHTML=illustration(id)
  by('#theme').textContent=t[9]
  by('#type').textContent=t[8]
  by('#description').textContent=id===9?'Try the Lisbon beta first, then compare it with the original Tokyo demo.':'Explore '+nameOf(id)+' across the trip, from a shared email to the Home screen.'
  by('#notes').href='https://github.com/rock3r/viaggio/blob/main/docs/'+['Organic','Type','Retro'][which-1]+'.md'
  by('.swatches').replaceChildren()
  for (const color of t[10].split(' ')){
    const hex='#'+color
    const swatch=button('Copy '+hex,async()=>{try{await navigator.clipboard.writeText(hex);hint('Copied '+hex)}catch{hint(hex)}},'.swatches')
    swatch.textContent=''
    swatch.style.backgroundColor=hex
    swatch.title=hex
  }
  by('#stills').replaceChildren()
  for(const s of (id===9?[...betaViews,...scenes]:scenes)){
    const pic=button(views[s][2],()=>openShot(id,s),'#stills','<img loading="lazy" src="'+screenSrc(id,s)+'" alt=""><span>'+views[s][2]+'</span>')
    pic.className=views[s][0]
  }
  by('#stills').scrollLeft=0
}
function compare(){
  pressed('#families button',group)
  by('#scene').value=String(scene)
  const deck=by('#deck')
  deck.className=['tablet','widget'].includes(views[scene][0])?'wide':''
  deck.replaceChildren()
  for(const id of families[group][1]){
    const card=document.createElement('article')
    card.innerHTML='<small>'+families[familyOf(id)][0]+'</small><h3>'+nameOf(id)+'</h3><button class="shot" aria-label="Enlarge '+nameOf(id)+'" style="background:'+designs[id][1]+'"><img src="'+screenSrc(id,scene)+'" alt="'+nameOf(id)+' · '+views[scene][2]+'"></button><button class="pill pale">Watch '+nameOf(id)+'</button>'
    card.querySelector('.shot').onclick=()=>openShot(id,scene)
    card.querySelector('.pill').onclick=()=>{design=id;layout=views[scene][0]==='tablet'?'tablet':'portrait';render('design');window.scrollTo(0,0)}
    deck.append(card)
  }
}
function openShot(id,s){
  if(!ids.includes(id)||!views[s])return
  video.pause()
  zoom=[id,s]
  by('#still strong').textContent=(s>=13?'Viaggio':nameOf(id))+' · '+views[s][2]
  const image=new Image()
  image.src=screenSrc(id,s)
  image.alt=by('#still strong').textContent
  by('#still .image').replaceChildren(image)
  by('#still a').href=image.src
  by('#still a').download=s>=13?image.src.split('/').pop():nameOf(id)+'-'+views[s][0]+'-'+views[s][1]+'.webp'
  if(!still.open)still.showModal()
  sync()
}
function stepShot(dir){
  if(!zoom)return
  const [id,s]=zoom
  if(betaViews.includes(s)){
    openShot(id,betaViews[(betaViews.indexOf(s)+dir+betaViews.length)%betaViews.length])
    return
  }
  if(s===18||s===19){openShot(id,s===18?19:18);return}
  if(s>=17){const covers=[17,20,21];openShot(id,covers[(covers.indexOf(s)+dir+3)%3]);return}
  if(s>=13){openShot(id,13+(s-13+dir+4)%4);return}
  if(tab==='compare'){
    const list=families[group][1]
    openShot(list[(list.indexOf(id)+dir+3)%3],s)
  }else openShot(id,scenes[(scenes.indexOf(s)+dir+scenes.length)%scenes.length])
}
for(const dir of [-1,1]){
  const cls=dir>0?'.next':'.prev'
  by('#still '+cls).onclick=()=>stepShot(dir)
  by('.paging '+cls).onclick=()=>by('#stills').scrollBy({left:dir*by('#stills').clientWidth*.8,behavior:matchMedia('(prefers-reduced-motion: reduce)').matches?'instant':'smooth'})
}
still.onkeydown=e=>{if(e.key==='ArrowRight')stepShot(1);if(e.key==='ArrowLeft')stepShot(-1)}
still.onclose=()=>{if(!still.open){zoom=null;sync()}}
for (const d of all('dialog')){
  d.querySelector('.close').onclick=()=>d.close()
  d.addEventListener('click',event=>{
    if(event.target!==d)return
    const rect=d.getBoundingClientRect()
    if(event.clientX<rect.left||event.clientX>rect.right||event.clientY<rect.top||event.clientY>rect.bottom)d.close()
  })
}
function playerHome(){return tab==='films'?by('#cinema'):by('#stage')}
let rate=1
// The browser rounds media times to microseconds. Seek slightly inside the
// requested frame so its presentation timestamp never falls just after the seek.
function clampFrame(frame){
  const last=Math.max(0,Math.round((video.duration||0)*60)-1)
  return Math.max(0,Math.min(last,frame))
}
function frameIndex(seconds=video.currentTime){
  return clampFrame(Math.floor(seconds*60+.0001))
}
function frameTime(frame){
  const index=clampFrame(frame)
  return index===0?0:index/60+.0001
}
function counters(){
  if(by('#stats').hidden)return
  const q=video.getVideoPlaybackQuality?.()
  by('#frames').textContent=video.videoWidth+' × '+video.videoHeight+'  ·  Frame '+(video.duration?frameIndex()+1:0)+' of '+Math.round((video.duration||0)*60)
  by('#dropped').textContent=q?q.droppedVideoFrames+' dropped out of '+q.totalVideoFrames+' frames processed':'This browser does not report dropped frames.'
}
by('#quality').onclick=()=>{
  by('#stats').hidden=!by('#stats').hidden
  by('#quality').setAttribute('aria-expanded',String(!by('#stats').hidden))
  counters()
}
function step(dir){
  video.pause()
  if(video.duration)video.currentTime=frameTime(frameIndex()+dir)
}
by('#stepBack').onclick=()=>step(-1)
by('#stepForward').onclick=()=>step(1)
function progress(){
  counters()
  seek.value=String(video.currentTime)
  by('#time').textContent=clockText(video.currentTime)
}
function controls(){
  const paused=video.paused
  by('#cover').hidden=!paused||video.currentTime>.05
  by('#toggle').innerHTML=icon(paused?'play':'pause')
  by('#toggle').setAttribute('aria-label',paused?'Play':'Pause')
}
function play(){
  if(video.paused)video.play().catch(e=>{if(e.name!=='AbortError')by('.error').hidden=false})
  else video.pause()
}
function loadFilm(t=0,resume=false){
  video.pause()
  playerHome().append(player)
  by('.error').hidden=true
  const tour=tab==='design'
  const path=tour?'motion/'+layout+'/'+design:movies[film][1].slice(0,-4)
  const label=tour?nameOf(design)+' · '+deviceName(layout):movies[film][0]
  by('#stage').dataset.layout=layout==='encore'?'portrait':layout
  by('#encore').setAttribute('aria-pressed',String(layout==='encore'))
  by('.screen').classList.toggle('single',!tour&&film>=2)
  video.setAttribute('aria-label',label)
  const revision=(tour?design===9:film===0)?'?v=6':''
  video.poster=path+(tour||film>=2?'.webp':'.jpg')+revision
  video.preload=tour&&!t?'metadata':'auto'
  video.src=path+'.mp4'+revision
  video.playbackRate=rate
  by('#download').href=video.src
  by('#download').download='Viaggio-'+label+'.mp4'
  const length=tour?(layout==='encore'?8.5:12):!film?12:8.5
  seek.max=String(length)
  by('#quality').textContent=(tour?cap(layout)+' · ':'')+'60 fps · '+length+' s ⓘ'
  video.onloadedmetadata=()=>{
    seek.max=String(video.duration)
    video.playbackRate=rate
    progress()
    if(!t&&resume)video.play().catch(()=>{})
  }
  // Some servers have no byte ranges. Seeking before the first frame is
  // decoded there can silently land at zero on a cold load.
  video.onloadeddata=()=>{
    if(t>0)video.currentTime=frameTime(frameIndex(t))
    progress()
    controls()
    if(t>0&&resume)video.play().catch(()=>{})
  }
  controls()
  progress()
}
by('#retry').onclick=()=>loadFilm()
video.onplay=controls
video.onpause=controls
video.ontimeupdate=progress
video.onseeked=controls
video.onended=()=>{video.currentTime=0;controls()}
video.onerror=()=>{by('.error').hidden=false}
by('.screen').onclick=play
by('#toggle').onclick=play
by('#speed').onclick=()=>{
  const rates=[1,.5,.25,1.5]
  rate=rates[(rates.indexOf(rate)+1)%rates.length]
  video.playbackRate=rate
  by('#speed').textContent=rate+'×'
}
seek.oninput=()=>{video.pause();if(video.duration)video.currentTime=frameTime(frameIndex(Number(seek.value)));progress()}
by('#expand').onclick=()=>{
  const playing=!video.paused
  by('.mount').append(player)
  large.showModal()
  if(playing)video.play().catch(()=>{})
}
large.onclose=()=>{
  const playing=!video.paused
  playerHome().append(player)
  if(playing)video.play().catch(()=>{})
}
document.addEventListener('keydown',e=>{
  if(tab==='compare'||tab==='prints'||document.querySelector('dialog[open]:not(#large)')||/INPUT|BUTTON|SELECT|TEXTAREA/.test(e.target.tagName))return
  if(e.code==='Space'){e.preventDefault();play()}
  if(e.key==='ArrowLeft'||e.key==='ArrowRight'){
    e.preventDefault();video.pause()
    step(e.key==='ArrowRight'?1:-1)
  }
})
function render(next,t=0,resume=false){
  tab=next
  for(const section of ['design','compare','films','prints'])by('#'+section).hidden=section!==tab
  all('[data-tab]').forEach(b=>b.setAttribute('aria-pressed',String(tab===b.dataset.tab)))
  brand(tab==='design'?design:1)
  if(tab==='design'){
    drawDesign()
    pressed('.devices button',sizes.indexOf(layout))
    loadFilm(t,resume)
    const b=by('#lineup [aria-pressed=true]')
    if(b)by('#lineup').scrollLeft=b.offsetLeft-by('#lineup').offsetLeft-(by('#lineup').clientWidth-b.offsetWidth)/2
  }else if(tab==='films'){
    pressed('#film-tabs button',film)
    loadFilm(t,resume)
  }else{
    video.pause()
    if(tab==='compare')compare()
  }
  sync()
}
ids.forEach(id=>button(nameOf(id),()=>{if(design===id)return;design=id;render('design',video.currentTime,!video.paused)},'#lineup',sign(id)+'<span>'+nameOf(id)+'</span>'))
by('#encore').onclick=()=>{
  if(layout==='encore'){play();return}
  layout='encore'
  pressed('.devices button',-1)
  loadFilm(0,true)
  sync()
}
sizes.slice(0,4).forEach(key=>button(deviceName(key),()=>{
  if(layout===key)return
  const start=layout==='encore'?0:video.currentTime
  layout=key
  pressed('.devices button',sizes.indexOf(layout))
  loadFilm(start,!video.paused)
  sync()
},'.devices',icon(key)+'<span>'+cap(key)+'</span>'))
all('[data-tab]').forEach(b=>b.onclick=()=>{if(tab!==b.dataset.tab)render(b.dataset.tab)})
families.forEach(([label],i)=>button(label,()=>{group=i;compare();sync()},'#families'))
for(const i of scenes)by('#scene').add(new Option(views[i][2],String(i)))
by('#scene').onchange=()=>{scene=Number(by('#scene').value);compare();sync()}
movies.forEach(([label],i)=>button(label,()=>{film=i;render('films')},'#film-tabs'))
for(const b of all('[data-print]'))b.onclick=()=>openShot(1,Number(b.dataset.print))
for (const index of [13,14,15,16]) {
  const title=views[index][2]
  button(title,()=>openShot(design,index),'#system-shots','<img loading="lazy" src="'+screenSrc(design,index)+'" alt=""><span>'+title+'</span>')
}
by('#stage').append(player)
render(tab,Math.min(param('t')||0,12))
if(url.searchParams.has('image'))openShot(...url.searchParams.get('image').split('-').map(Number))
