# Organic

How much personality can a boarding screen hold while someone is walking through a terminal? The design panel shortlisted Hanami, Grove and Firefly. Tidepool remains available as an alternate.

## Tidepool · Alternate

A day trip in one picture. A white train runs past Tokyo Tower, Fuji and a torii gate. The itinerary sits just below the cobalt boarding pass. Yellow picks out the gate. The traveller can tap **Times** between the airport codes to see local departure and arrival, then **Airports** to switch back. The boarding time stays put.

The trade-off is that seeing all three times takes an interaction. Test whether a first-time visitor recognizes the switch and notices the next-day arrival.

## Hanami

A beckoning cat, Fraunces type and two large fields in pink and gold invite a close look. Each field has one job. The clock stays on the left. The gate on the right opens a large-print sheet with the terminal, flight, boarding time and seat. A companion across a row of chairs should be able to read it.

Check whether the expand icon draws enough attention and whether the gate is still easy to find after it changes.

## Firefly

The trip revolves around the last hour before boarding. At 09:43, 18 minutes of that hour have passed. The lime arc marks those 18 minutes. Tap the night skyline on Today to switch between the 42 remaining minutes and the 10:25 Milan clock. The dial is tied to the demo scenario and stays still between taps. On the detail screen the skyline moves beside the gate to bring tracking within reach.

Ask someone what the arc represents before explaining it. Look for confusion between boarding and departure.

## Grove

A red-crowned crane crosses a river valley. The dark green bank carries the departure gate and identifies MXP Terminal 1. Tap the arrival row to switch the destination between English and Japanese. This is a fixed airport name for showing someone nearby. It uses no network or translation service.

Check whether the Japanese label is obvious enough at a glance and whether the gate stays readable on narrow displays.

## Touch and motion

The primary button is a single touch target with two lobes. Hold it down to see the bridge fill and the symbol tilt in. Releasing or cancelling restores the shape. A stroke identifies keyboard focus. A hand cursor and Material state layer indicate hover. The outline is drawn from cubic curves in Compose. The hit rectangle stays the same throughout.

On narrow screens and at larger type sizes, flight details lead with the gate, boarding time, seat and tracking control. The route and schedule follow. The itinerary separately labels boarding at 10:25 and departure at 11:10. When the itinerary appears beside Today it omits the duplicate masthead and illustration.

Input feedback uses Material 3 Expressive motion defaults (rung 1). The bridge and symbol use `fastSpatialSpec`. Changes of information use `fastEffectsSpec`. The app switches the text and icon when tracking changes, announces a new gate and leaves the new location visible. With animations disabled, the resting states convey the same information. Check touch latency and frame pacing on a release build on a physical phone.

All four illustrations are original Android vector drawables in `app/src/main/res/drawable/o_*.xml`. Dates, times, city names and gate numbers are live Compose text.
