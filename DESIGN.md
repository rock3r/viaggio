# Viaggio design study

## Visual Direction & Domain Exemplars

**Relay is the starting point.** Tokyo Tower’s ribbons meet the itinerary at the aircraft and continue down to the train and hotel. That gives the brand a job even after the poster scrolls away. The strongest alternative is Folio: crossing out B12 makes the correction explicit, and its short layout still shows the next train.

### Nine finalists, ranked within each family

| Family | Design | Display face | Signature | Trade-off |
| --- | --- | --- | --- | --- |
| Organic | 1. Orbit | Unbounded | Pistachio `#DBFF38` on pine. A satellite stretches the gate badge around level digits. | Departure has more weight than boarding. |
| Organic | 2. Cove | Bricolage Grotesque | An elastic lime strip cuts across cobalt `#0D339B`. | The wave takes space from onward plans. |
| Organic | 3. Bloom | Caprasimo | A persimmon `#C33219` seal opens over a garden. | Decorative numerals ask for a closer look. |
| Type | 1. Folio | Instrument Serif | A vermilion correction on paper `#F9F6EF`. The sun moves from the city title to the gate. | Test the hairlines outdoors. |
| Type | 2. Transit | Archivo ExtraCondensed | Black lettering on a platform sign in `#EBF537`. | A cancellation would need a stronger cue than colour. |
| Type | 3. Scale | Anton | The gate takes the headline position. The word folds against a still photograph. | The wing pushes the seat down on Flight. |
| Retro | 1. Relay | Asap Condensed | A gold `#FFB91C` route connects the poster to the travel sequence. | Long itineraries may need quieter stripes. |
| Retro | 2. Vector | Figtree | An orange `#FF602C` wedge holds gate and boarding in the same order on both screens. | The jet competes with the alert. |
| Retro | 3. Signal | Asap | The sunset becomes a gold `#FFCE55` sign beside a countdown. | A small phone needs a tighter crop. |

## Color & Atmospheric Polarity

Organic pairs a bright gate marker with a deeper field. Type uses neutral photography and one accent. Retro borrows its signal colours from the poster and carries them into a dark itinerary. Dynamic colour is off so each study keeps its intended contrast.

## Typography & Scannable Hierarchy

Trip names the city, then distinguishes boarding from departure. Flight makes the new gate the headline. Keep the former gate subordinate and explicitly mark it as obsolete. Reserve the display face for short labels, numbers and titles rather than paragraphs or form fields.

## Layout, Spatial Architecture & Focal Point

Below 600 dp the app uses a short navigation bar. Wider windows get a rail. The adaptive Navigation 3 list-detail strategy decides when both panes fit. With both visible, tapping the flight opens a focused gate view. The gate does not travel between simultaneously visible panes.

### The small phone changed the result

Six independent AI design teams made two studies each. A Clanker panel adapted for design critique used six separate AI directors: art direction, accessibility, wayfinding, typography, motion and Android interaction. They ranked anonymous Trip and Flight captures, then challenged other rankings against compact and wide layouts. This is expert-role critique, not measured traveller behaviour.

Four directors initially favoured Signal. Its original small layout clipped the gate at 1.3× text. In the second round, three chose Folio, two Relay and one Vector overall. All six ranked Orbit first for organic and Folio first for type. Relay won four retro ballots, Vector two. The small layouts now sacrifice picture height before the gate. The screens shown after that change were checked again, not re-voted.

The alternates remain in **Designs**. Melt devoted too much of the first viewport to the landscape. Afterimage made the flight and boarding numbers compete with the reflections. Express repeated its route motif on the tracking control, making an action look ornamental.

The next test is a walking glance in bright light. Ask someone to name the current gate and boarding time in Relay and Folio, then find the monorail after arrival. Use a new flight for the second trial so memory cannot answer for the design.

## Elevation, Shapes & Component States

The booking sheets use a scrim and opaque surfaces. Their top corners echo each family: 42 dp for organic, 6 dp for type, 16 dp for retro. Tracking has an explicit on/off label alongside the switch.

## Motion & Interaction Signature

Follow B24 into Flight and back. In Orbit a press pulls the badge around stationary numbers. In Scale scrolling folds the city name. See [MOTION.md](MOTION.md) for reduced motion and shared transitions.

## Android Platform Structure

Each `Study` owns two layouts, artwork, type and a fixed Material 3 colour scheme. A shared `Journey` provides the plans and actions. Material Expressive controls, system insets, the navigation suite, back behaviour and modal sheets stay native.

## Anti-Patterns & Banned Defaults

Crop artwork before hiding the new gate. Keep route decoration off switches and out of form fields. A gate change must still make sense without motion or colour.
