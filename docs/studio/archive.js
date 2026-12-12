'use strict'

const one = selector => document.querySelector(selector)
const all = selector => Array.from(document.querySelectorAll(selector))

// Only the relative gallery links carry the review fragment. All asset and outbound links
// are independent of location. In-page navigation also leaves the fragment untouched.
function returnLinks() {
  const parent = location.protocol === 'file:' ? '../index.html' : '../'
  for (const link of all('[data-gallery]')) link.setAttribute('href', parent + location.hash)
}
returnLinks()
window.addEventListener('hashchange', returnLinks)
window.addEventListener('pageshow', returnLinks)
for (const jump of all('[data-jump]')) {
  jump.addEventListener('click', () => {
    const title = document.getElementById(jump.dataset.jump)
    title.focus({ preventScroll: true })
    title.closest('section').scrollIntoView()
  })
}

const illustrations = [
  {
    name: 'Hanami', src: 'hanami.svg', color: '#ffd2be',
    alt: 'A beckoning cat with a lucky coin and cherry blossoms'
  },
  {
    name: 'Grove', src: 'grove.svg', color: '#f2f1df',
    alt: 'A red-crowned crane flies over a river valley at sunset'
  },
  {
    name: 'Firefly', src: 'firefly.svg', color: '#0f1124',
    alt: 'A crescent moon above a midnight city and a suspension bridge'
  },
  {
    name: 'Tidepool', src: 'tidepool.svg', color: '#d0f1f1',
    alt: 'A bullet train crosses the bay beneath Mount Fuji'
  }
]
let artIndex = 0
const art = one('.collection')
const wrap = (index, length) => (index + length) % length

function selectArt(index) {
  artIndex = wrap(index, illustrations.length)
  const print = illustrations[artIndex]
  art.dataset.index = String(artIndex)
  art.style.setProperty('--art', print.color)
  one('.print img').src = print.src
  one('.print img').alt = print.alt
  one('.print').setAttribute('aria-label', 'Enlarge ' + print.name + ' illustration')
  one('#position').textContent = 'Illustration 0' + (artIndex + 1) + ' / 04'
  one('#artName').textContent = print.name
  one('#vector').href = print.src
  one('#vector').setAttribute('aria-label', 'Download ' + print.name + ' SVG')
}

one('#backArt').onclick = () => selectArt(artIndex - 1)
one('#nextArt').onclick = () => selectArt(artIndex + 1)
art.onkeydown = event => {
  if (event.key === 'ArrowLeft') selectArt(artIndex - 1)
  if (event.key === 'ArrowRight') selectArt(artIndex + 1)
}
selectArt(0)

const views = all('[data-view]')
const phones = all('.phone')
const sheets = all('.sheet')
function selectScene(view) {
  for (const button of views) button.setAttribute('aria-pressed', String(button === view))
  for (const phone of phones) {
    const image = phone.querySelector('img')
    image.src = phone.dataset.id + '-' + view.dataset.view + '.webp'
    image.alt = phone.dataset.name + ', ' + view.textContent + ', early build'
    phone.setAttribute('aria-label', 'Enlarge ' + image.alt)
  }
}
for (const view of views) view.onclick = () => selectScene(view)
selectScene(views[0])

const dialog = one('dialog')
let current = 0
let group = []
function preview(index) {
  current = wrap(index, group.length)
  const item = group[current]
  one('#viewTitle').textContent = item.name
  one('#preview').src = item.src
  one('#preview').alt = item.alt
  one('.stage').style.setProperty('--art', item.color)
  one('#save').href = item.src
  one('#save').textContent = 'Save ' + item.src.split('.').pop().toUpperCase() + ' ↓'
  if (dialog.dataset.type === 'art') selectArt(current)
  if (!dialog.open) dialog.showModal()
}
one('.print').onclick = () => {
  dialog.dataset.type = 'art'
  group = illustrations
  preview(artIndex)
}

function enablePreviews(buttons, type) {
  buttons.forEach((button, index) => {
    button.onclick = () => {
      dialog.dataset.type = type
      group = buttons.map(entry => {
        const image = entry.querySelector('img')
        const screen = one('[data-view][aria-pressed=true]').textContent
        return {
          src: image.getAttribute('src'),
          name: type === 'phone' ? entry.dataset.name + ' · ' + screen + ' · Early build' : entry.dataset.name,
          alt: image.alt,
          color: type === 'phone' ? '#241a24' : '#fff8eb'
        }
      })
      preview(index)
    }
  })
}
enablePreviews(phones, 'phone')
enablePreviews(sheets, 'sheet')
one('#prev').onclick = () => preview(current - 1)
one('#next').onclick = () => preview(current + 1)
one('#close').onclick = () => dialog.close()
dialog.onkeydown = event => {
  if (event.key === 'ArrowLeft') preview(current - 1)
  if (event.key === 'ArrowRight') preview(current + 1)
}
dialog.onclick = event => {
  if (event.target !== dialog) return
  const bounds = dialog.getBoundingClientRect()
  if (event.clientX < bounds.left || event.clientX > bounds.right ||
      event.clientY < bounds.top || event.clientY > bounds.bottom) dialog.close()
}
