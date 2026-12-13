// The link fragment stays in the browser. Send the room key only to the feedback API.
const invitation=new URLSearchParams(location.hash.slice(1)).get('review')
const invited=/^[A-Za-z0-9_-]{32}$/.test(invitation||'')
const drawer=by('#drawer'), sharing=by('#sharing')
function targetNow(){
  if(zoom)return 's:'+zoom.join(':')
  if(tab==='prints')return 'prints'
  if(tab==='compare')return 'c:'+group+':'+scene
  const frame=frameIndex()
  return (tab==='films'?'f:'+film:'d:'+design+':'+layout)+':'+frame
}
function describe(target){
  if(target==='prints')return 'Lisbon · Both prints'
  if(typeof target!=='string')return ''
  const [kind,a,b,c]=target.split(':')
  const i=Number(a),s=Number(b)
  const time=f=>clockText(f/60)+' · '+String(f%60).padStart(2,'0')+'f'
  if(kind==='d'&&ids.includes(i)&&sizes.includes(b)&&Number.isInteger(+c)&&+c<=720)return nameOf(i)+' · '+cap(b)+' · '+time(+c)
  if(kind==='s'&&ids.includes(i)&&views[s])return (s>=13?'Viaggio':nameOf(i))+' · '+views[s][2]
  if(kind==='f'&&movies[i]&&Number.isInteger(s)&&s<=720)return movies[i][0]+' · '+time(s)
  if(kind==='c'&&families[i]&&views[s])return families[i][0]+' · '+views[s][2]
  return ''
}
function follow(target){
  if(!describe(target))return
  const [kind,a,b,c]=target.split(':')
  drawer.close()
  if(still.open)still.close()
  if(large.open)large.close()
  zoom=null
  if(kind==='prints'){
    render('prints')
    by('#prints').scrollIntoView()
    return
  }
  if(kind==='s'){
    design=Number(a)
    render(Number(b)>=17&&Number(b)<=21?'prints':'design')
    openShot(design,Number(b))
  }else if(kind==='d'){
    design=Number(a)
    layout=b
    render('design',Number(c)/60)
  }else if(kind==='f'){
    film=Number(a)
    render('films',Number(b)/60)
  }else{
    group=Number(a)
    scene=Number(b)
    render('compare')
  }
  if(kind==='s'&&Number(b)>=17)return
  by(kind==='f'?'#cinema':kind==='c'?'#deck':'#stage').scrollIntoView({block:'center'})
}
function share(){
  video.pause()
  by('#share-info').textContent=invited?
    'Anyone with the review link can read and post feedback. Use the public view to share without notes.':
    'Copy a link to this exact view. Your friend can open it in a browser.'
  by('#url').value=viewURL(true,invited)
  by('#copy').textContent=invited?'Copy review link':'Copy link'
  by('#public').hidden=!invited
  sharing.showModal()
}
async function copy(withNotes){
  const field=by('#url')
  field.value=viewURL(true,withNotes)
  try {
    await navigator.clipboard.writeText(field.value)
    sharing.close()
    if(drawer.open)by('#status').textContent='Link copied.'
    else hint('Link copied')
  }catch{
    field.focus()
    field.select()
    by('#share-info').textContent='Select and copy the link below.'
  }
}
by('#share').onclick=share
by('#share-image').onclick=share
by('#invite').onclick=share
by('#copy').onclick=()=>copy(invited)
by('#public').onclick=()=>copy(false)
if(invited){
  by('#review').hidden=false
  const api='https://viaggio-review.seeb.workers.dev/notes'
  let writer=crypto.randomUUID()
  const nameInput=by('#name'),note=by('#note'),statusLine=by('#status')
  try{
    writer=localStorage.getItem('viaggio-writer')||writer
    localStorage.setItem('viaggio-writer',writer)
    nameInput.value=localStorage.getItem('viaggio-name')||''
  }catch{}
  let target='',draftTarget='',last='',seq=0
  async function request(method='GET',body){
    const headers={'Authorization':'Bearer '+invitation,'X-Writer':writer}
    if(body)headers['Content-Type']='application/json'
    const res=await fetch(api,{method,headers,cache:'no-store',redirect:'error',referrerPolicy:'no-referrer',signal:AbortSignal.timeout(12000),body:body?JSON.stringify(body):undefined})
    if(!res.ok){
      if(res.status===403)throw Error('This review link is invalid or has expired.')
      if(res.status===429)throw Error('The review is busy or full. Please try again later.')
      throw Error('Couldn’t reach the review. Please try again.')
    }
    return res.json()
  }
  function textNode(tag,text,parent){
    const node=document.createElement(tag);node.textContent=text;parent.append(node);return node
  }
  function showRows(rows){
    by('#count').textContent=rows.length?String(rows.length):''
    if(last===JSON.stringify(rows))return
    last=JSON.stringify(rows)
    const container=by('#comments')
    container.replaceChildren()
    if(!rows.length)textNode('p','No notes yet. Be the first to leave one.',container)
    for(const row of rows){
      const article=document.createElement('article')
      const head=document.createElement('div')
      head.className='caption'
      textNode('strong',row.author,head)
      textNode('time',new Date(row.created).toLocaleString(undefined,{month:'short',day:'numeric',hour:'2-digit',minute:'2-digit'}),head)
      article.append(head)
      textNode('p',row.body,article)
      const bottom=document.createElement('div')
      bottom.className='caption'
      if(describe(row.target)){
        const jump=textNode('button',describe(row.target),bottom)
        jump.title='Open this view'
        jump.onclick=()=>follow(row.target)
      }
      if(row.mine){
        const remove=textNode('button','Delete',bottom)
        remove.onclick=async()=>{
          if(remove.textContent==='Delete'){
            remove.textContent='Confirm delete'
            setTimeout(()=>remove.textContent='Delete',4000)
            return
          }
          try{
            await request('DELETE',{id:row.id})
            await refresh()
          }catch{statusLine.textContent='Couldn’t remove the note. Try again.'}
        }
      }
      article.append(bottom)
      container.append(article)
    }
  }
  async function refresh(){
    const n=++seq
    try{
      const rows=await request()
      if(n!==seq)return
      showRows(rows)
      if(!['Feedback sent.','Link copied.'].includes(statusLine.textContent)&&!note.value)statusLine.textContent='Shared notes · updates automatically'
    }catch(error){
      if(n===seq)statusLine.textContent=error.message.includes('link')?error.message:'Connection interrupted. Retrying…'
    }
  }
  function talk(){
    video.pause()
    target=targetNow()
    if(note.value && draftTarget && draftTarget!==target){
      target=draftTarget
      statusLine.textContent='This draft is still attached to its original view.'
    }
    draftTarget=target
    by('#context').textContent=describe(target)
    drawer.showModal()
    drawer.scrollTop=0
    ;(nameInput.value?note:nameInput).focus()
    refresh()
  }
  by('#review').onclick=talk
  all('.annotate').forEach(b=>{b.hidden=false;b.onclick=talk})
  by('#form').onsubmit=async e=>{
    e.preventDefault()
    const author=nameInput.value.trim(),body=note.value.trim()
    if(!body||!author){statusLine.textContent='Add your name and a note.';return}
    const submit=by('#form button[type=submit]')
    submit.disabled=true
    statusLine.textContent='Sending…'
    try{
      await request('POST',{id:crypto.randomUUID(),author,body,target})
      try{localStorage.setItem('viaggio-name',author)}catch{}
      note.value=''
      statusLine.textContent='Feedback sent.'
      target=draftTarget=targetNow()
      by('#context').textContent=describe(target)
      await refresh()
    }catch(error){
      statusLine.textContent=error.name==='Error'?error.message:'Couldn’t send. Your draft is still here.'
    }finally{submit.disabled=false}
  }
  refresh()
  setInterval(()=>{if(!document.hidden && drawer.open)refresh()},7000)
  window.addEventListener('focus',refresh)
}
