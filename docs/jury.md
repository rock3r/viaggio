# Why Interchange won

A traveller has a bag in one hand and a phone in the other. The loudspeaker cuts out. Where should they be, and when?

**Interchange** puts 10:25 and B12 in equal-sized type, then puts the terminal under the gate. Its four stripes do something useful. They turn into the line joining the bookings, with a ring around the current stop. The same idea works on a dark phone, a wide two-pane layout and a day with several reservations. Its main cost is the width of that line on a small screen.

![Family leads on Android](winners.jpg)

## How we chose

The three design agents each built four candidates around one shared trip and navigation model. We adapted the Clanker UXR Panel format for a design critique. Three separate AI reviewers took opposing briefs. One rewarded graphic identity, one prioritized hurried travellers, and one looked for continuity between interactions. Each saw the same numbered Android renders and worked independently before reading the other ballots. These reviewers share a model family. Their agreement cannot establish what real travellers prefer.

In round one, each reviewer inspected Today, the itinerary and flight details for all twelve candidates. Each ranked every family and proposed a cut. Round two added the twelve Today screens at 320 dp with 130% type, plus the other reviewers’ arguments. Rankings are in preference order from left to right. The shortlist uses the majority ordering in the second round. The fourth design in each family is still playable under **Show 3 alternates**.

### Organic

![Hanami, Grove and Firefly](organic.jpg)

| Reviewer | First look | After the small-screen review |
|---|---|---|
| Art direction | Grove, Hanami, Firefly, Tidepool | Hanami, Grove, Firefly, Tidepool |
| In transit | Hanami, Tidepool, Firefly, Grove | Hanami, Grove, Firefly, Tidepool |
| Interaction | Hanami, Firefly, Tidepool, Grove | Hanami, Grove, Firefly, Tidepool |

**Hanami** earns its illustration by giving the gate its own bright, expandable tile. **Grove** saved its place when the entire details action and both key numbers fit on the narrow phone. We added MXP so the neighbouring Japanese arrival label cannot be mistaken for the departure airport. **Firefly** makes the last hour memorable, with a risk that travellers read the arc as flight progress. Tidepool’s landscape and seat information crowded the primary action.

### Typography

![Dispatch, Interval and Aperture](type.jpg)

| Reviewer | First look | After the small-screen review |
|---|---|---|
| Art direction | Dispatch, Folio, Aperture, Interval | Dispatch, Folio, Aperture, Interval |
| In transit | Dispatch, Interval, Aperture, Folio | Dispatch, Interval, Aperture, Folio |
| Interaction | Dispatch, Interval, Aperture, Folio | Dispatch, Interval, Aperture, Folio |

**Dispatch** won every ballot in its family. The enormous blue gate anchors both screens. **Interval** was the only type candidate to show both the boarding clock and minutes remaining on the original narrow screen. **Aperture** turns the city itself into the cover. The art director fought to keep Folio’s warm book typography. The other reviewers found its arrow ambiguous and its route harder to see.

The first narrow comparison exposed a problem shared by **all four**. Every gate needed a scroll. The compact layouts now bring the flight facts ahead of the photograph.

### Modern retro

![Interchange, Airpost and Afterglow](retro.jpg)

| Reviewer | First look | After the small-screen review |
|---|---|---|
| Art direction | Interchange, Airpost, Afterglow, Orbital | Interchange, Airpost, Afterglow, Orbital |
| In transit | Interchange, Orbital, Airpost, Afterglow | Interchange, Airpost, Afterglow, Orbital |
| Interaction | Afterglow, Airpost, Orbital, Interchange | Interchange, Airpost, Afterglow, Orbital |

**Airpost** makes each day a ticket. **Afterglow** had the interaction director’s first overall vote for the way the flight facts stay aligned between screens. Its poster took up too much of the narrow viewport. Orbital made a strong time-zone comparison but put the second clock ahead of the gate. Interchange won over its initial detractor once the marker could be traced between Today and the itinerary. We shortened the terminal label on constrained panes and condensed the masthead in landscape.

## The dissent matters

Two directors chose Interchange overall. The interaction director ultimately chose Hanami. I would take both into a timed walking test, with Dispatch as the alternative for frequent flyers. Show the gate for two seconds, hide the screen and ask for the gate and boarding time. Repeat with a changed gate. Ask for the arrival day and have the traveller send a companion just the flight. Record time, wrong answers, accidental disclosures and missed changes. Those are open questions.

## What changed after voting

- Every active itinerary identifies boarding separately from departure. A gate change persists across navigation and is visible without animation.
- A contextual Share action previews just the selected booking. Expanding it to the whole trip clears the private-notes choice.
- The designated hotel now has arrival directions, two dates and a reveal control for the reservation reference.
- Two additional motion reviewers inspected the code independently. Repeated clock switches stay in place, the gate change gets a stronger cue, and keyboard focus is distinct from a held press. See the [design notes](../DESIGN.md).

The panel judged earlier builds. The [verification record](verification.md) describes the follow-up checks on the revised app. The panel did not perform a usability study or validate the final release on physical hardware.
