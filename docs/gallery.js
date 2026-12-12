const by = selector => document.querySelector(selector)
const families = [
  ['Winners', [1, 6, 9]],
  ['Organic', [1, 3, 2]],
  ['Typography', [6, 7, 4]],
  ['Retro', [9, 10, 8]]
]
const designs = {
  1: ['Hanami', '#f4d9d4', 'A pocket-sized guide. Press the yellow gate tile to show a companion where to meet.'],
  3: ['Grove', '#d2e3c9', 'A crane leads into a departure sign. Tap the arrival airport to show the name in Japanese.'],
  2: ['Firefly', '#d6dbe8', 'A clock among the stars. Tap the dial to switch from minutes left to the local boarding time.'],
  6: ['Dispatch', '#cddaf6', 'A departure board in your hand. The blue gate number carries through to flight details.'],
  7: ['Interval', '#eedec1', 'A split page built around the time you have left. Tap the number to see the boarding clock.'],
  4: ['Aperture', '#d8e4ce', 'The city fills the screen. A lime arrow leads to the flight, where a tap compares arrival times.'],
  9: ['Interchange', '#f6d29a', 'Follow the stripes. A yellow ring marks the flight on the same line that connects the trip.'],
  10: ['Airpost', '#e7d4be', 'Paper, perforations and a sunset over Tokyo Bay. Each day becomes its own ticket.'],
  8: ['Afterglow', '#f5cabb', 'A screen-printed skyline gives way to the route while boarding, gate and seat stay together.']
}
const views = [
  ['phone', 'Today', 'Today'], ['phone', 'Flight', 'Flight details'], ['phone', 'Changed', 'Gate change'],
  ['phone', 'Plan', 'Itinerary'], ['phone', 'Booking', 'Hotel'], ['phone', 'Add', 'Import email'],
  ['phone', 'Share', 'Share trip'], ['narrow', 'Today', '320 dp · 130% type'],
  ['narrow', 'Flight', '320 dp · Flight'], ['tablet', 'Today', 'Tablet · Today'], ['tablet', 'Plan', 'Tablet · Itinerary'],
  ['phone', 'Manual', 'Enter manually'], ['widget', 'Change', 'Widget + Live Update']
]
const url = new URL(location.href)
const selected = (list, key) => {
  const idx = Number(url.searchParams.get(key))
  return list[idx] ? idx : 0
}
let family = selected(families, 'family')
let scene = selected(views, 'scene')
let slot = 0
let movie = false
const deck = by('.deck')
const viewer = by('#viewer')
const select = by('select')
const media = by('.media')
const imageURL = id => 'screens/' + views[scene][0] + '/' + id + '-' + views[scene][1] + '.webp'
const alt = id => designs[id][0] + ' — ' + views[scene][2] + ', Android emulator'
const src = (id, zoomed = false) => {
  const img = new Image()
  img.src = imageURL(id)
  img.alt = alt(id)
  if (zoomed) img.className = 'enlarged'
  return img
}

function render() {
  const style = views[scene][0]
  by('.families').querySelectorAll('button').forEach((b, n) => b.setAttribute('aria-pressed', n === family))
  deck.className = 'deck ' + style
  deck.replaceChildren()
  families[family][1].forEach((id, i) => {
    const [name, tint, text] = designs[id]
    const group = families.findIndex(([_, members], n) => n && members.includes(id))
    const item = document.createElement('article')
    const caption = family === 0 ? families[group][0] : '0' + (i + 1) + ' / ' + families[group][0]
    item.style.setProperty('--tint', tint)
    const description = style === 'widget' ? [
      'The chip next to the clock is Android’s Live Update. Tap it on the phone for a summary of the new gate.',
      'Tap Show arrival on the widget to check the local time at Haneda. Tap again to bring the gate back.',
      'Tap the gate on the widget to open NH 208. Pick a different design in the app and the widget follows.'
    ][i] : text
    item.innerHTML = '<div class="label"><small>' + caption + '</small><h3>' + name + '</h3></div>' +
      '<figure><button class="shot" aria-label="Enlarge ' + name + '"></button></figure>' +
      '<p>' + description + '</p>'
    const button = item.querySelector('.shot')
    button.append(src(id))
    button.onclick = () => show(i)
    deck.append(item)
  })
  deck.scrollLeft = 0
  url.searchParams.set('family', family)
  url.searchParams.set('scene', scene)
  if (location.protocol !== 'file:') history.replaceState(null, '', url.pathname + url.search + location.hash)
}
function show(index) {
  slot = (index + 3) % 3
  const id = families[family][1][slot]
  by('#modalName').textContent = designs[id][0] + ' / ' + views[scene][2]
  media.replaceChildren(src(id, true))
  by('.prevnext').hidden = false
  if (!viewer.open) viewer.showModal()
}
families.forEach(([label], index) => {
  const button = document.createElement('button')
  button.textContent = label
  button.onclick = () => { family = index; render() }
  by('.families').append(button)
})
for (const i of [0, 1, 2, 3, 4, 5, 11, 6, 12, 7, 8, 9, 10]) select.add(new Option(views[i][2], String(i)))
select.value = String(scene)
select.onchange = () => { scene = Number(select.value); render() }
by('.close').onclick = () => viewer.close()
by('.prevnext button').onclick = () => show(slot - 1)
by('.prevnext button:last-child').onclick = () => show(slot + 1)
for (const button of document.querySelectorAll('.watch')) button.onclick = () => {
  movie = true
  const clip = document.createElement('video')
  clip.src = button.dataset.clip + '.mp4'
  clip.controls = true
  clip.playsInline = true
  clip.muted = true
  clip.autoplay = true
  by('#modalName').textContent = button.dataset.name
  media.replaceChildren(clip)
  by('.prevnext').hidden = true
  viewer.showModal()
}
viewer.onclose = () => { movie = false; media.replaceChildren() }
viewer.onclick = event => {
  const rect = viewer.getBoundingClientRect()
  if (event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom) viewer.close()
}
viewer.onkeydown = event => {
  if (movie) return
  if (event.key === 'ArrowLeft') show(slot - 1)
  if (event.key === 'ArrowRight') show(slot + 1)
}
render()
