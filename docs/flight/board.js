(() => {
  'use strict'
  const byId = id => document.getElementById(id)
  const service = 'https://viaggio.seebs.biz/v1/'
  const review = new URLSearchParams(location.hash.slice(1)).get('review')
  if (/^[A-Za-z0-9_-]{32}$/.test(review || '')) byId('back').hash = 'review=' + review

  const demo = {
    demo: true, gate: 'B12',
    bookings: [
      ['Parking', 'Malpensa P2', '18 May', '08:40'],
      ['Flight', 'Milan to Tokyo', '18 May', '11:10'],
      ['Train', 'Haneda to Shinagawa', '19 May', '09:05'],
      ['Hotel', 'Hotel Kumo', '19 May', '15:00'],
      ['Flight', 'Tokyo to Milan', '26 May', '12:45']
    ].map(([kind, title, date, time]) => ({kind, title, date, time}))
  }

  // Keep the trip key in this closure. Never mix it with the separate gallery invitation.
  let key = ''
  let trip = null
  let pending = null
  let expiryTimer
  let sample
  const validKey = value => /^[0-9a-f]{32}$/.test(value)
  const submit = byId('join').querySelector('button')
  const actions = [submit, byId('key'), ...['create', 'switch', 'add', 'refresh'].map(byId)]

  function announce(message, error = false) {
    byId('notice').classList.toggle('error', error)
    byId('notice').textContent = message
  }

  function busy(value) {
    for (const control of actions) control.disabled = value
    byId('layout').setAttribute('aria-busy', String(value))
    if (trip && !value) {
      const included = trip.bookings.some(b =>
        b.kind === sample.kind && b.title.toLowerCase() === sample.title.toLowerCase() &&
        b.date === sample.date && b.time === sample.time)
      const full = trip.bookings.length >= 200
      byId('add').disabled = included || full
      byId('add-label').textContent = included ? 'Sample train added' : full ? 'Trip full' : 'Add sample train'
    }
  }

  function conceal() {
    byId('fallback').value = ''
    byId('fallback').hidden = true
  }

  function disconnect(message = '', error = false) {
    key = ''
    trip = sample = null
    clearTimeout(expiryTimer)
    pending?.abort()
    pending = null
    conceal()
    byId('key').value = ''
    byId('key').removeAttribute('aria-invalid')
    byId('layout').classList.remove('connected')
    for (const id of ['dashboard', 'flight', 'custom']) byId(id).hidden = true
    for (const id of ['name', 'bookings', 'revision', 'sample', 'count', 'expires', 'gate', 'boarding', 'number']) {
      byId(id).replaceChildren()
    }
    byId('connect').hidden = byId('preview').hidden = false
    busy(false)
    announce(message, error)
    if (message) byId('connect-title').focus({preventScroll: true})
  }

  function readableDate(date) {
    if (trip.demo) return date
    const day = new Date(date + 'T00:00:00Z')
    return day.toLocaleDateString('en-GB', {dateStyle: 'medium', timeZone: 'UTC'})
  }

  function item(tag, className, value) {
    const node = document.createElement(tag)
    node.className = className
    node.textContent = value
    return node
  }

  function render(next) {
    const previous = trip
    trip = next
    clearTimeout(expiryTimer)
    expiryTimer = setTimeout(expired, Math.max(0, trip.expires - Date.now()))
    byId('layout').classList.add('connected')
    byId('connect').hidden = byId('preview').hidden = true
    byId('dashboard').hidden = false
    byId('flight').hidden = !trip.flight
    byId('custom').hidden = Boolean(trip.flight)
    byId('name').textContent = trip.name
    byId('revision').textContent = 'Shared trip / Rev. ' + trip.revision
    const expires = new Date(trip.expires).toLocaleString('en-GB', {dateStyle: 'medium', timeStyle: 'short'})
    byId('expires').textContent = 'Key expires ' + expires + ' local time.'
    if (trip.flight) {
      const {number, gate, boarding} = trip.flight
      byId('number').textContent = number
      byId('boarding').textContent = boarding
      byId('gate').textContent = gate
      byId('switch-label').textContent = 'Move to gate ' + (gate === 'B12' ? 'B18' : 'B12')
      if (previous?.flight && previous.flight.gate !== gate) byId('gate').classList.add('replaced')
    }
    const rows = document.createDocumentFragment()
    for (const booking of trip.bookings) {
      const row = document.createElement('li')
      const when = document.createElement('div')
      when.append(item('span', 'time', booking.time), item('span', 'day', readableDate(booking.date)))
      const what = document.createElement('div')
      const title = item('span', 'title', booking.title)
      title.dir = 'auto'
      what.append(item('span', 'kind', booking.kind), title)
      row.append(when, what)
      rows.append(row)
    }
    byId('bookings').replaceChildren(rows)
    const total = trip.bookings.length
    byId('count').textContent = total + (total === 1 ? ' booking' : ' bookings')
    byId('empty').hidden = total !== 0
    sample = {
      kind: 'Train', time: '09:16',
      title: trip.demo ? 'Tokyo to Kamakura' : 'Central station to airport',
      date: trip.demo ? '20 May' : trip.bookings[0]?.date || '2027-05-20'
    }
    byId('sample').textContent = [sample.title, readableDate(sample.date), sample.time].join(' · ')
    if (!previous) byId('name').focus({preventScroll:true})
  }

  function expired() {
    disconnect('This trip expired or was closed. Enter a current key or create another test trip.', true)
  }

  const errors = {
    400: 'The service rejected this change. Refresh the board and check the bookings.',
    403: 'Open Trip control from the published Viaggio gallery to connect.',
    409: 'The trip changed on another device. Refresh before trying again.',
    429: 'Too many requests. Wait a minute before trying again.',
    503: 'The trip service is temporarily unavailable. Try again shortly.'
  }

  async function request(path, candidate, body) {
    if (pending) return
    const controller = new AbortController()
    pending = controller
    const timeout = setTimeout(() => controller.abort(), 12000)
    busy(true)
    conceal()
    announce(trip ? (body ? 'Sending change…' : 'Refreshing…') : 'Connecting…')
    const headers = {}
    if (candidate) headers.Authorization = 'Bearer ' + candidate
    if (body) headers['Content-Type'] = 'application/json'
    try {
      const response = await fetch(service + path, {
        method: body ? 'POST' : 'GET', headers, body: body && JSON.stringify(body),
        credentials: 'omit', cache: 'no-store', referrerPolicy: 'no-referrer',
        redirect: 'error', signal: controller.signal
      })
      if (pending !== controller) return
      if (response.status === 401 || response.status === 404) {
        if (trip) expired()
        else {
          byId('key').setAttribute('aria-invalid', 'true')
          announce('Check the trip key. The trip may have expired or been closed.', true)
        }
        return
      }
      if (!response.ok) {
        announce(errors[response.status] || 'Unable to update the trip. Please try again.', true)
        return
      }
      const result = await response.json()
      if (pending !== controller) return
      const token = path === 'session' ? result.key : candidate
      if (!validKey(token) || !Array.isArray(result.bookings) || !Number.isFinite(result.expires) ||
          !Number.isInteger(result.revision) || typeof result.name !== 'string' ||
          result.flight && !['B12','B18'].includes(result.flight.gate)) throw new Error()
      delete result.key
      key = token
      byId('key').value = ''
      const refreshing = Boolean(trip)
      render(result)
      const messages = {
        session: 'Tokyo trip created. Copy the trip key to pair your Android device.',
        trip: refreshing ? 'Trip refreshed.' : 'Trip connected. Changes here apply to the shared test trip.',
        bookings: 'Sample train added to the shared trip.',
        gate: 'Flight ' + result.flight?.number + ' now boards at gate ' + result.flight?.gate + '.'
      }
      announce(messages[path])
    } catch {
      if (pending !== controller) return
      const message = location.origin === 'https://rock3r.github.io'
        ? 'Connection failed. ' + (trip ? 'Refresh to check the latest trip before trying again.' : 'Check your connection and try again.')
        : 'Connect from the published Viaggio gallery. Local and offline copies cannot reach the trip service.'
      announce(message, true)
    } finally {
      clearTimeout(timeout)
      if (pending === controller) {
        pending = null
        busy(false)
      }
    }
  }

  byId('key').oninput = () => byId('key').removeAttribute('aria-invalid')
  byId('join').onsubmit = event => {
    event.preventDefault()
    const candidate = byId('key').value.trim().toLowerCase()
    if (!validKey(candidate)) {
      byId('key').setAttribute('aria-invalid','true')
      byId('key').focus()
      announce('Paste all 32 characters of the trip key from Viaggio.', true)
      return
    }
    request('trip', candidate)
  }
  byId('create').onclick = () => request('session', '', demo)
  byId('switch').onclick = () => {
    if (trip?.flight) request('gate', key, {gate: trip.flight.gate === 'B12' ? 'B18' : 'B12'})
  }
  byId('gate').onanimationend = () => byId('gate').classList.remove('replaced')
  byId('add').onclick = () => { if (trip) request('bookings', key, {bookings: [sample]}) }
  byId('refresh').onclick = () => { if (key) request('trip', key) }
  byId('leave').onclick = () => disconnect('Disconnected. The shared trip remains available until it expires.')
  byId('copy-key').onclick = async () => {
    const selected = key
    if (!selected) return
    try {
      await navigator.clipboard.writeText(selected)
      if (key === selected) announce('Trip key copied. Keep it private.')
    } catch {
      if (key !== selected) return
      const field = byId('fallback')
      field.value = selected
      field.hidden = false
      field.focus()
      field.select()
      announce('Copy the selected key manually. It hides when you leave the field.')
    }
  }
  byId('fallback').onblur = conceal
  window.addEventListener('pagehide', () => disconnect())
  window.addEventListener('pageshow', event => { if (event.persisted) disconnect() })
})()
