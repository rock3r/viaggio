# The retro studies

Four ways to read the same departure. Each uses a dark Android surface, a limited set of solid printing inks, Outfit for human-readable labels and an itinerary grouped by local date. The screen prints, route markings and globe are original Compose drawings. Text stays live and selectable controls keep their Android semantics.

## Afterglow

A trip as a destination poster. A four-colour contrail leads the eye from Tokyo Tower to a jet above Fuji. The last train crosses the skyline where the illustration meets the flight information. The poster has no frame. Its shadows use the screen background itself.

The itinerary action sits with the dates. A single orange action leads to the flight. Boarding time, gate and seat form one reading line. Narrow panes keep time and gate together and move the seat to the flight detail.

Select **HND 07:30 +1** to preview the next morning. A gold sun rises over the skyline, the aircraft noses down and a train crosses the foreground. The destination date stays beside the local arrival time. Select **MXP 11:10** to see departure again. The boarding details stay in Milan time throughout.

## Interchange

A trip as a transit diagram. The four stripes at the top bend around the corner into a vertical route. A yellow interchange marks the next decision. Time and gate get equal space so a traveller can answer both questions without opening the flight.

The line continues through Milan and Tokyo, then bends back out. In the itinerary, condensed amber date headings separate days from the individual stops. Each station follows the height of its own text, including wrapped booking notes. The departure airport sits with the terminal on wider panes.

Select **Transfer** at Tokyo on Today or Flight. The card connects a 07:30 landing with the 09:05 Keikyu train and shows 1 h 35 min between them. The platform and schedule come from this fictional journey. **Ask in Japanese** brings a red commuter train across the four stripes and reveals a large question to show someone in the station. The English text stays in view for the traveller. The phrase is written into the app and works offline. **View train booking** opens the matching reservation.

## Airpost

A trip as an illustrated airline ticket. A perforated edge divides the flight information and the picture of Tokyo Bay. Navy on warm paper separates the ticket from the rest of the app. A vermilion strip opens the flight.

The set of tickets becomes a filing system in the itinerary. Each local date gets its own strip. Reservations on the same day share a sheet, divided by tear lines.

Open **Checklist** below the ticket. Each of four essentials has its own check box. A green check stamps the paper when the last item is packed. Four small ink marks below the checklist label show progress back on Today. Uncheck any item to reopen the list. Only the four check marks are saved, locally on this device for the sample departure.

## Orbital

A trip as two places sharing one moment. An orthographic globe connects Milan and Tokyo across central Asia. The route and coastlines are illustrative. Select either clock to illuminate its location. The fixture freezes both clocks at the same instant, 09:43 in Milan and 16:43 in Tokyo. The flight schedule always remains in airport-local time.

A mint outline and a persistent locator identify the selected city. The same ink picks out the time column in the itinerary. Select **TOKYO NOW** to see the entire flight in Japan time, 18:10 to 07:30 the following day. Select **MILAN NOW** to see 11:10 to 00:30. A small dot carries the selection across the arc. It indicates the time zone, with no claim about the aircraft’s position.

## Motion and accessibility

- The Material 3 token fallback is rung 1. Repeated clock selection and tracking changes use the fast effects spec. The selected clock's two rings and the four bands under the tracking action change on the drawing pass. Press feedback and the packing stamp use the fast spatial spec. The skyline, train and direction markers use the standard spatial spec to settle without overshoot.
- The high-contrast gate notice expands and fades in. Its collapse and fade use the fast tier. The size change uses the standard spatial spec to avoid bounce. A single live region in the active pane names both gates. A companion pane updates immediately and silently.
- With animations off, the notice, selected clock, tracking label, checklist count, translation and new gate remain readable. The posters only change in response to a selection. No timed or looping decorations compete with flight updates.
- Compact layouts put boarding and gate before any illustration, globe or airport pair. The illustrations carry no required information. The second pane omits a duplicate Viaggio header. Frame pacing on physical hardware and TalkBack reading order need separate checks.
