# The type studies

Every title, number and place name is live Compose text. The images carry atmosphere. The traveller can read the journey without interpreting a photograph or learning a colour key.

## Aperture

A street fills the screen until it meets the black flight panel. The destination occupies the transition between the two. The Details button opens NH 208, while the title and dates open the itinerary. Tap City clocks to reveal Milan and Tokyo side by side through a round aperture. The fixed scenario places Tokyo seven hours ahead. Small chartreuse details identify links, the current gate and the live flight state. The photograph fades into a solid surface with a static gradient.

## Folio · alternate

A landscape print with a vermilion disc sits between the destination and the next flight. Fraunces in mixed case gives both cities their names in full. In the itinerary, each date starts a new section like a chapter in a travel book. The warm paper colour continues into review and sharing. Tap Arrival day to lift a red insert over the photograph showing arrival at Haneda, the onward train and the hotel check-in.

## Dispatch

A condensed destination, a strip of street photography and a blue gate number share a rigid grid. The flight link pairs MXP Terminal 1 with the destination and an explicit details action. The traveller follows the gate number from the departure board to the detail view. Tap Flight times to turn the triptych into a three-stop departure board. The three panels descend in sequence to mark boarding, departure and next-day arrival. A gate change reverses the blue and white in the gate cell while the boarding time and seat stay put. Solid blue date strips speed up scanning across days.

## Interval

The practical question is how much time is left before boarding. Tap the amber counter to switch between remaining minutes and the local clock. A 60-tick scale follows the number on screen. It marks 42 minutes remaining, or minute 25 of the boarding hour. The control reappears next to the gate and seat on the detail page. The screenshot fixture freezes the clock at 09:43 in Milan.

## Compact and paired panes

The initial small-screen review exposed an important weakness. On the 320 dp phone with 1.3× text all four gates needed a scroll. The compact layouts now place boarding and gate before the photograph. On a short pane at least 500 dp wide the destination and the photograph move to the left of the flight. The active itinerary entry distinguishes departure at 11:10 from boarding at 10:25. A changed gate keeps the old B12 in view alongside the new assignment.

The embedded itinerary omits its second masthead and palette button. A companion pane follows changes immediately, leaving motion and live announcements to the active pane.

## Motion and reading

- Tap the arrival time in any edition to compare Tokyo and Milan clocks. The date remains 19 May for this flight. Changing clocks leaves the departure time untouched.
- Only the infrequent gate change moves vertically. Frequent clock switches and tracking labels cross-fade in place. Unrelated labels stay still.
- These interactions can recur throughout a trip. The fast tier keeps them brief. The photo inserts use the default effects spec for a single draw-phase mask. Their buttons keep focus and provide tactile feedback. No layout or travel datum changes size during the reveal. The Material defaults used here are rung 1, with `MotionScheme.standard().fastSpatialSpec` for numeric travel and sizing, and `MaterialTheme.motionScheme.fastEffectsSpec` for opacity. Ordinary taps keep the platform state layer.
- With animations disabled, the final time and city, new gate and change notice, or tracking action remain visible. Gate changes are marked as a polite live region.
- The large headlines fit the available width. Booking titles and notes wrap, and each pane scrolls. A physical-device release build is needed for frame pacing and a TalkBack walkthrough is needed to verify reading order.
