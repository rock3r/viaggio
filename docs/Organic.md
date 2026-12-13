# Organic

How much personality can a boarding screen hold while someone is walking through a terminal? The design panel shortlisted Hanami, Grove and Firefly in the first round. Tidepool remains available as an alternate. These second-round designs use the same trip and the same fixed 09:43 Milan clock.

## Hanami

The beckoning cat sits beside a Fraunces title. Tap the pink **Boarding** field to change 10:25 to **42 min**. The raised paw waves and three sparks follow its arc. The cat itself is a second way to change the clock.

A tap on the gold gate opens a sign you can hold up for a companion across a row of chairs. **Meet at gate** gives the gate number the most space, with the terminal, flight and boarding time in support. Your seat and reservation reference stay private. Change the gate in Flight details, then open the sign again to see the new meeting point.

Check whether the two controls are easy to tell apart and whether a companion can read the sign from a distance.

## Grove

The green riverbank pairs a large gate number with an equally prominent boarding time. The line underneath gives the departure airport, terminal and seat. Tap **日本語** below the bank to show the Haneda arrival and the onward train to Shinagawa in Japanese. The crane lifts its wing as the two lines change together. Tap **EN** to return to English. Both versions are stored in the app.

Check whether a traveller can show the right station to someone nearby without losing sight of the gate.

## Firefly

The dial shows the last hour before boarding. At 09:43, 18 minutes have passed since 09:25. The lime arc marks that time. Tap the night skyline to switch between the 42 remaining minutes and the 10:25 Milan boarding clock.

A mint star marks when to leave for the gate. Use **−** and **+** beneath the flight to allow 5 to 35 minutes for the walk. With ten minutes set aside, the star points to 10:15. Add five minutes and it moves back to 10:10. The text gives the same answer. This is a personal estimate with no extra margin. The demo has no indoor routing, live countdown or alarm.

Ask someone what the two arcs mean, then have them change the walking time and tell you when they would leave.

## Tidepool · Alternate

A white train passes Tokyo Tower, Fuji and a torii gate. Tap **Times** between the airport codes to see local departure and arrival with their dates. Milan on 18 May and Tokyo on 19 May occupy the same two lines as the airport names. On the full-size illustration the train travels along the viaduct. Tap **Airports** to go back. Boarding, gate and seat stay put in both views.

Check whether a first-time visitor recognizes the switch and notices the next-day arrival.

## Hotel Kumo

Showing the reservation code opens the illustrated doors of the inn and lights the lanterns. In Hanami, look for a familiar face in the doorway. Hiding the reference or losing window focus removes the code immediately, even while the doors are still closing.

## Touch and motion

The primary button is a single touch target with two lobes. Hold it down to see the bridge fill and the symbol tilt in. Releasing or cancelling restores the shape. A stroke identifies keyboard focus. A hand cursor and Material state layer indicate hover. The outline is drawn from cubic curves in Compose. The hit rectangle stays the same throughout.

On narrow screens and at larger type sizes, flight details lead with the gate, boarding time, seat and tracking control. The route and schedule follow. The itinerary separately labels boarding at 10:25 and departure at 11:10. When the itinerary appears beside Today it omits the duplicate masthead and illustration.

Motion uses Material 3 scheme tokens at rung 1. Short spatial responses acknowledge a press. The longer spatial response settles the paw, wing or train. Text changes use effects tokens. The app announces a new gate and leaves the updated location visible. All essential information is available with motion disabled. Physical-device touch latency and frame pacing still need a release-build check.

All four illustrations are original Android vector drawables in `app/src/main/res/drawable/o_*.xml`. `OrganicMotion.kt` groups paths into moving parts and preserves the surrounding illustration. The drawings use a flat path order. If you edit those paths, check the layer ranges and expected counts. An unexpected group or path count falls back to the full static drawing. Dates, times, city names and gate numbers are live Compose text.
