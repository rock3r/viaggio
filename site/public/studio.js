const $ = (id) => document.getElementById(id);
const make = (tag, text = "") => {
  const node = document.createElement(tag);
  node.textContent = text;
  return node;
};
const studies = {
  Relay: [
    "Modern retro",
    "#ffb91c",
    "A ribbon runs from Tokyo Tower to your next train. Press the flight and follow the gold line to the new gate.",
  ],
  Vector: [
    "Modern retro",
    "#ff7844",
    "A jet cuts across the ticket. Its stripes fan out on contact, keeping gate and boarding in the same order.",
  ],
  Signal: [
    "Modern retro",
    "#ffce55",
    "A sunset becomes a departure sign. Watch the bands squeeze around the new gate while the numbers stay still.",
  ],
  Orbit: [
    "Organic expressive",
    "#dbff38",
    "A satellite pulls the edge of a luminous luggage tag. Your gate stays level as the tag stretches under your thumb.",
  ],
  Cove: [
    "Organic expressive",
    "#b4f755",
    "A wave carries the gate across a cobalt sea. Press the ticket to send a ripple along the shoreline.",
  ],
  Bloom: [
    "Organic expressive",
    "#ff9a6f",
    "Tokyo blooms around a persimmon seal. A second ring of petals opens behind the new gate when you press.",
  ],
  Folio: [
    "Type in motion",
    "#ff7251",
    "The sun moves from skyline to headline. A single stroke of vermilion corrects the old gate on warm paper.",
  ],
  Transit: [
    "Type in motion",
    "#ebf537",
    "A platform sign cuts through a blurred station. Watch the stripes advance with the gate as you press.",
  ],
  Scale: [
    "Type in motion",
    "#ff8954",
    "Big type does the wayfinding. The gate folds towards its baseline, then takes the place of the city name.",
  ],
};
const profiles = {
  portrait: [
    "Portrait",
    400,
    880,
    '<rect x="10" y="2" width="14" height="24" rx="3"/><path d="M16 23h2"/>',
  ],
  landscape: [
    "Landscape",
    880,
    400,
    '<rect x="4" y="7" width="26" height="14" rx="3"/><path d="M7 13v2"/>',
  ],
  unfolded: [
    "Unfolded",
    840,
    880,
    '<rect x="5" y="3" width="24" height="22" rx="3"/><path d="M17 4v20"/>',
  ],
  tablet: [
    "Tablet",
    1200,
    800,
    '<rect x="3" y="4" width="28" height="20" rx="3"/><path d="M14 21h6"/>',
  ],
};
const screens = {
  trip: "Trip",
  flight: "Flight",
  follow: "Following",
  add: "Add",
  review: "Email review",
  share: "Share",
  postcard: "Postcard",
  small: "Large text",
  detail: "Large text · Flight",
  wide: "Two panes",
};
const personal = {
  Shelf: "My trips",
  Lisbon: "Lisbon · Nano Banana 3",
  LisbonPainter: "Lisbon · Painter",
  Reine: "Reine · First plan",
  Brazil: "São Paulo · Forecast",
  City: "Find a time zone",
  NewTrip: "Pick a cover",
  PersonalReview: "Review a flight",
  FlightCheck: "Flight lookup",
  TripShare: "Share flights only",
  LisbonCard: "Lisbon postcard",
  DeleteTrip: "Delete a trip",
  Wide: "Lisbon · Two panes",
};
const journey = {
  ...personal,
  Add: "Add",
  Email: "Sample email",
  Review: "Check details",
  Saved: "Booking saved",
  Details: "Parking details",
  Share: "Trip summary",
  ReviewLink: "Review link",
  Transfer: "Merge plans",
  HotelActions: "Maps and calendar",
  Designs: "Design switcher",
};
const system = {
  "Widget · Times": "viaggio/screens/Times.webp",
  "Widget · Seat": "viaggio/screens/Seat.webp",
  "Ongoing notification": "alert.png",
  "Widget states": "widget.png",
};
const covers = {
  Lisbon: [
    "lisbon",
    ["Relay", "Express", "Signal"],
    "A yellow tram rounds a bend above the red roofs of Lisbon.",
  ],
  "Reine in Lofoten": [
    "reine",
    ["Cove", "Bloom", "Melt"],
    "Red fishing cabins stand beside waves and peaks in Lofoten at sunset.",
  ],
  "Above the clouds": [
    "sky",
    ["Vector", "Signal", "Relay"],
    "A plane wing points towards a red sun above golden clouds.",
  ],
};
const printers = {
  "Nano Banana 3": ["nano", "Google"],
  "Amp Painter": ["painter", "GPT Image"],
};
const film = $("film");
const picks = $("picks");
const names = Object.keys(studies);
const reduce = matchMedia("(prefers-reduced-motion: reduce)");
let design,
  device,
  selected,
  pin,
  comments = [],
  toastTimer;
function toast(text) {
  clearTimeout(toastTimer);
  $("toast").textContent = text;
  toastTimer = setTimeout(() => ($("toast").textContent = ""), 3200);
}
function thumbnail(label, url, action, eager = false) {
  const button = make("button", label);
  const image = make("img");
  image.alt = "";
  image.loading = eager ? "eager" : "lazy";
  image.src = url;
  button.prepend(image);
  button.onclick = action;
  return button;
}
function art(name) {
  return `art/${name.toLowerCase()}.webp`;
}
function coverPath(name, scene) {
  if (Object.hasOwn(covers, name) && Object.hasOwn(printers, scene))
    return art(`${covers[name][0]}_${printers[scene][0]}`);
}
for (const [scene, [, model]] of Object.entries(printers)) {
  const heading = make("strong", scene);
  heading.append(make("small", model));
  $("proofs").append(heading);
}
for (const [name, [, references, alt]] of Object.entries(covers)) {
  const caption = make("div");
  const sources = make("small");
  for (const reference of references) {
    const swatch = make("span", reference);
    const image = make("img");
    image.loading = "lazy";
    image.alt = "";
    image.src = art(reference);
    swatch.prepend(image);
    sources.append(swatch);
  }
  caption.append(make("h3", name), sources);
  $("proofs").append(caption);
  for (const scene of Object.keys(printers)) {
    const print = thumbnail("", coverPath(name, scene), () =>
      preview(name, scene),
    );
    print.setAttribute("aria-label", `Open ${name} · ${scene}`);
    print.firstChild.alt = alt;
    $("proofs").append(print);
  }
}
for (const name of names) {
  $("edition").append(make("option", name));
  picks.append(thumbnail(name, art(name), () => choose(name, device), true));
  $("prints").append(
    thumbnail(name, `archive/viaggio/prints/Tokyo-${name}.png`, () =>
      preview(name, "Print"),
    ),
  );
}
$("edition").onchange = () => choose($("edition").value, device);
for (const [key, label] of Object.entries(journey)) {
  const trip = Object.hasOwn(personal, key);
  const name =
    trip || ["HotelActions", "Transfer", "ReviewLink", "Designs"].includes(key)
      ? "Relay"
      : "Orbit";
  $(trip ? "trips" : "journey").append(
    thumbnail(label, `screens/${key}.webp`, () =>
      preview(name, "Journey · " + label),
    ),
  );
}
const trips = $("trips");
function tripControls() {
  $("previousTrips").disabled = trips.scrollLeft <= 1;
  $("nextTrips").disabled =
    trips.scrollLeft + trips.clientWidth >= trips.scrollWidth - 1;
}
trips.onscroll = tripControls;
trips.addEventListener("load", tripControls, true);
new ResizeObserver(tripControls).observe(trips);
for (const [id, direction] of [
  ["nextTrips", 1],
  ["previousTrips", -1],
]) {
  $(id).onclick = () =>
    trips.scrollBy({
      left: direction * trips.clientWidth * 0.85,
      behavior: reduce.matches ? "instant" : "smooth",
    });
}
for (const [key, [label, width, height, icon]] of Object.entries(profiles)) {
  const button = make("button");
  button.innerHTML = `<svg viewBox="0 0 34 28" aria-hidden="true">${icon}</svg>${label}`;
  button.title = `${key === "unfolded" ? "Expanded foldable" : label} · ${width} × ${height} dp`;
  button.onclick = () => choose(design, key);
  $("devices").append(button);
}
for (const [label, file] of Object.entries(system)) {
  $("native").append(
    thumbnail(label, "archive/" + file, () => preview(design, label)),
  );
}
const boards = {
  "Small phone comparison": "critique/Small-phone.jpg",
  "Jury notes": "critique/README.md",
};
for (const name of ["Orbit", "Folio", "Relay"])
  for (const screen of ["trip", "flight"])
    boards[`${name} · ${screen}`] = `${name}-${screen}.jpg`;
for (const [index, name] of [
  [3, "Melt"],
  [13, "Afterimage"],
  [17, "Express"],
]) {
  boards[name + " · Trip"] =
    `critique/phone/${String(index).padStart(2, "0")}.jpg`;
  boards[name + " · Flight"] =
    `critique/phone/${String(index + 1).padStart(2, "0")}.jpg`;
  boards[name + " · Compact"] = `critique/compact/${name}.jpg`;
  boards[name + " · Tablet"] = `critique/wide/${name}.jpg`;
}
for (const [label, file] of Object.entries(boards)) {
  const link = make("a", label + " ↗");
  link.href = "archive/" + file;
  link.target = "_blank";
  $("boards").append(link);
}
function choose(name, mode, at = null, update = true) {
  if (!Object.hasOwn(studies, name) || !Object.hasOwn(profiles, mode)) return;
  const changed = name !== design;
  design = name;
  device = mode;
  const [family, color, idea] = studies[name];
  const [label, w, h] = profiles[device];
  const index = names.indexOf(name);
  document.documentElement.style.setProperty("--accent", color);
  $("design").textContent = name;
  $("design").classList.toggle("long", name.length >= 6);
  $("family").textContent = family;
  $("num").textContent = `0${index + 1} / 09`;
  $("idea").textContent = idea;
  $("dimensions").textContent = `${w} × ${h} dp`;
  $("stage").className = device + (name === "Relay" ? " tower" : "");
  $("frame").style.setProperty("--ratio", w / h);
  Array.from($("devices").children).forEach((b, i) =>
    b.setAttribute("aria-pressed", Object.keys(profiles)[i] === device),
  );
  if (changed) {
    $("art").src = art(name);
    Array.from(picks.children).forEach((b, i) =>
      b.setAttribute("aria-pressed", i === index),
    );
    const active = picks.children[index];
    picks.scrollLeft =
      active.offsetLeft -
      picks.offsetLeft -
      (picks.clientWidth - active.clientWidth) / 2;
    $("edition").value = name;
    $("screens").replaceChildren(
      ...Object.entries(screens).map(([key, title]) =>
        thumbnail(title, `screens/${name}-${key}.webp`, () =>
          preview(name, title),
        ),
      ),
    );
    $("screens").scrollLeft = 0;
  }
  const path = `films/${name}-${mode}`;
  $("save").href = path + ".mp4";
  film.setAttribute(
    "aria-label",
    `${name}, ${label}. Press the flight, see gate B24 and return to the itinerary.`,
  );
  film.pause();
  $("frame").style.backgroundImage = `url("${path}.jpg")`;
  film.style.visibility = "hidden";
  film.onloadeddata = () => (film.style.visibility = "visible");
  film.src = path + ".mp4";
  film.defaultPlaybackRate = Number($("speed").value);
  film.onloadedmetadata = () => {
    $("scrub").max = film.duration;
    film.playbackRate = Number($("speed").value);
    if (at !== null) film.currentTime = Math.min(film.duration, at);
    else if (!reduce.matches && !$("drawer").open && !$("light").open)
      film.play().catch(() => {});
  };
  if (update) history.replaceState(null, "", `#${name}/${mode}`);
}
function fromHash() {
  const [name, mode, at] = location.hash.slice(1).split("/");
  if (Object.hasOwn(studies, name) && Object.hasOwn(profiles, mode))
    choose(name, mode, Number.isFinite(+at) ? Math.max(0, +at) : null, false);
  if (!design) choose("Relay", "portrait", null, false);
}
window.addEventListener("hashchange", fromHash);
fromHash();
function sync() {
  $("clock").textContent = film.currentTime.toFixed(1) + "s";
  $("scrub").value = film.currentTime;
  $("play").classList.toggle("playing", !film.paused);
  $("play").setAttribute("aria-label", film.paused ? "Play" : "Pause");
}
film.onplay = film.onpause = film.ontimeupdate = sync;
film.onerror = () =>
  toast("Could not load this recording. Try again in a moment.");
$("speed").onchange = () => (film.playbackRate = Number($("speed").value));
$("scrub").oninput = () => {
  film.pause();
  film.currentTime = Number($("scrub").value);
};
film.onclick = $("play").onclick = () => {
  if (film.error) film.load();
  else if (film.paused)
    film
      .play()
      .catch(() => toast("Playback unavailable. Try downloading the MP4."));
  else film.pause();
};
sync();
function preview(name, scene, at = 0) {
  film.pause();
  const first = scene.startsWith("First · ");
  const label = first ? scene.slice(8) : scene;
  const screen = Object.keys(screens).find((key) => screens[key] === label);
  const step = Object.keys(journey).find(
    (key) => "Journey · " + journey[key] === scene,
  );
  const cover = coverPath(name, scene);
  const flip = $("flip");
  flip.hidden = !cover && (!screen || screen === "detail");
  let path = cover;
  if (cover) {
    const other = Object.keys(printers).find((key) => key !== scene);
    flip.textContent = "Flip pair";
    flip.onclick = () => preview(name, other);
  } else {
    flip.textContent = first ? "View revised" : "View original";
    flip.onclick = () => preview(name, first ? label : "First · " + label);
  }
  if (scene === "Motion") path = $("save").href;
  else if (scene === "Original") path = `archive/viaggio/screens/${name}.mp4`;
  else if (scene === "Print") path = `archive/viaggio/prints/Tokyo-${name}.png`;
  else if (screen)
    path = `${first ? "archive/viaggio/" : ""}screens/${name}-${screen}.webp`;
  else if (step) path = `screens/${step}.webp`;
  else if (Object.hasOwn(system, scene)) path = "archive/" + system[scene];
  if (!path) return;
  selected = { design: name, scene, device: scene === "Motion" ? device : "" };
  const video = path.endsWith(".mp4");
  const media = make(video ? "video" : "img");
  if (video) {
    media.muted = media.playsInline = media.controls = media.loop = true;
    media.defaultPlaybackRate = scene === "Motion" ? film.playbackRate : 1;
    media.onloadedmetadata = () => {
      media.currentTime = at;
      if (!reduce.matches && !at) media.play().catch(() => {});
    };
  } else media.alt = cover ? covers[name][2] : `${name} · ${scene}`;
  media.src = path;
  $("downloadMedia").href = path;
  $("mediaTitle").textContent = description(selected);
  $("zoom").hidden = !cover;
  $("media").classList.toggle("proof", !!cover);
  $("media").replaceChildren(media);
  if (!$("light").open) $("light").showModal();
}
$("zoom").onclick = () => {
  const frame = $("media");
  const full = frame.classList.toggle("full");
  $("zoom").textContent = full ? "Fit" : "Full size";
  frame.scrollLeft = (frame.scrollWidth - frame.clientWidth) / 2;
  frame.scrollTop = (frame.scrollHeight - frame.clientHeight) / 2;
};
$("expandFilm").onclick = () => preview(design, "Motion", film.currentTime);
$("original").onclick = () => preview(design, "Original");
document
  .querySelectorAll(".close")
  .forEach((b) => (b.onclick = () => b.closest("dialog").close()));
$("light").onclose = () => {
  $("media").replaceChildren();
  $("media").classList.remove("full");
  $("zoom").textContent = "Full size";
};
function description(context) {
  return [
    context.design,
    context.device ? profiles[context.device]?.[0] : context.scene,
    context.seconds != null ? context.seconds.toFixed(2) + "s" : null,
  ]
    .filter(Boolean)
    .join(" · ");
}
async function copyReview(link) {
  try {
    await navigator.clipboard.writeText(link);
    toast("Invite copied. Anyone with it can read and post.");
  } catch {
    window.prompt("Copy this invite link", link);
  }
}
const base = location.origin + location.pathname;
$("copy").onclick = () =>
  copyReview(
    `${base}#${design}/${device}` +
      (film.paused ? `/${film.currentTime.toFixed(3)}` : ""),
  );
$("copyTrip").onclick = () => copyReview(base);
async function api(path, data) {
  const response = await fetch(
    "api/" + path,
    data
      ? {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(data),
        }
      : {},
  );
  if (!response.ok)
    throw Error(
      response.status === 429
        ? "Please wait one minute and try again."
        : response.status === 409
          ? "This trip is full."
          : "Couldn’t save. Check the fields and try again.",
    );
  return response.json();
}
function openNotes(context) {
  film.pause();
  pin = context;
  $("context").textContent = description(pin);
  $("filter").options[1].textContent = Object.hasOwn(covers, pin.design)
    ? "This pair"
    : "This study";
  $("drawer").showModal();
  $("drawer").scrollTop = 0;
  $("comment").querySelector("output").textContent = "";
  paintFeed();
  refreshNotes();
}
$("notes").onclick = $("note").onclick = () =>
  openNotes({ design, device, scene: "Motion", seconds: film.currentTime });
$("mediaNote").onclick = () => {
  const seconds = $("media").firstChild.currentTime ?? null;
  $("light").close();
  openNotes({ ...selected, seconds });
};
try {
  $("author").value = localStorage.getItem("reviewer") || "";
} catch {}
function paintFeed() {
  const visible = comments.filter(
    (c) => $("filter").value === "all" || c.design === pin.design,
  );
  const feed = $("feed");
  feed.replaceChildren();
  if (!visible.length)
    feed.append(make("p", "No notes yet. What would you keep or change?"));
  for (const c of visible) {
    const item = make("article");
    const when = new Date(c.created).toLocaleString(undefined, {
      dateStyle: "medium",
      timeStyle: "short",
    });
    item.append(make("strong", c.name), make("small", when), make("p", c.text));
    if (Object.hasOwn(studies, c.design) || coverPath(c.design, c.scene)) {
      const jump = make("button", description(c) + " ↗");
      jump.onclick = () => {
        $("drawer").close();
        if (c.scene === "Motion") {
          choose(c.design, c.device, c.seconds);
          $("stage").scrollIntoView({ block: "center" });
        } else preview(c.design, c.scene, c.seconds ?? 0);
      };
      item.append(jump);
    }
    feed.append(item);
  }
}
async function refreshNotes() {
  try {
    const result = await api("feedback");
    if (
      result.length < comments.length ||
      (result.length === comments.length && $("feed").childElementCount)
    )
      return;
    comments = result;
    $("count").textContent = comments.length || "";
    if ($("drawer").open) paintFeed();
  } catch {
    if ($("drawer").open)
      $("feed").textContent = "Couldn’t load notes. Retrying shortly.";
  }
}
$("filter").onchange = paintFeed;
function submit(form, action) {
  form.onsubmit = async (e) => {
    e.preventDefault();
    const save = form.querySelector("button"),
      output = form.querySelector("output");
    save.disabled = true;
    output.textContent = "Saving…";
    try {
      output.textContent = await action();
    } catch (error) {
      output.textContent =
        error.message || "Couldn’t reach the server. Please try again.";
    } finally {
      save.disabled = false;
    }
  };
}
submit($("comment"), async () => {
  const name = $("author").value.trim(),
    text = $("body").value.trim();
  if (!name || !text) return "Please enter a name and note.";
  await api("feedback", { ...pin, name, text });
  try {
    localStorage.setItem("reviewer", name);
  } catch {}
  $("body").value = "";
  await refreshNotes();
  return "Posted to the shared discussion.";
});
for (let day = 14; day <= 21; day++) $("day").append(make("option", day));
async function refreshTrip() {
  try {
    const { plans } = await api("trip");
    $("itinerary").replaceChildren(
      ...plans.map((plan) => {
        const row = make("div"),
          detail = make("div");
        row.className = "booking";
        detail.append(
          make("strong", plan.title),
          make("small", [plan.kind, plan.detail].filter(Boolean).join(" · ")),
        );
        row.append(make("time", `${plan.day} May ${plan.time}`), detail);
        return row;
      }),
    );
  } catch {
    $("itinerary").textContent = "Trip unavailable. Retrying shortly.";
  }
}
submit($("planForm"), async () => {
  const form = $("planForm");
  const data = Object.fromEntries(new FormData(form));
  data.day = Number(data.day);
  if (!data.title.trim()) return "Enter a booking name.";
  await api("plans", data);
  form.reset();
  await refreshTrip();
  return "Saved. Identical bookings appear only once.";
});
refreshTrip();
refreshNotes();
setInterval(() => {
  if (document.hidden) return;
  refreshNotes();
  if ($("lab").getBoundingClientRect().top < innerHeight) refreshTrip();
}, 12000);
