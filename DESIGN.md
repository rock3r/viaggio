# Viaggio · Design notes

**At 09:43 in Milan you have 42 minutes to board.** A design earns its place by making that fact easy to find, keeping the gate current and helping you hand off the right information to a companion.

## Interchange in the beta

Use the four-colour line once per visible window. The line connects bookings and the active station identifies the selection. Place a single value at the decision point, especially the new gate. Keep the old gate subordinate. A departing surface clears before the arriving route appears.

In compact-height landscape, the itinerary owns the line. The adjacent pane owns actions and details, with boarding time, gate and seat above the first scroll in the standard phone test. The itinerary stays available while a user changes stops. The trip picker lives in Trips. On a personal trip, Today pairs the destination with upcoming bookings and Itinerary pairs the route with the next or selected booking. When a booking has a different UTC offset, show its local clock first and the device equivalent beside it.

## Common ground

The working [product brief](PRODUCT.md) fixes the traveller, schedule and four booking categories. The Android UX Skills workflow supplied the adaptive and interaction checks. UX Studio provided the original locked Pacific palette, Outfit and Manrope samples. We applied the generated baseline in a scratch theme and replaced its colours and display roles for the three studies. The app builds directly from the Kotlin sources and bundled fonts. It has no Studio runtime requirement.

The designs share a Material 3 navigation suite, Android system insets, app bars on detail screens, standard form controls, disclosure sheets and an expressive motion scheme. Each team authored its own Today, itinerary, flight and sample hotel layouts. Import, manual entry and sharing deliberately use the same controls under each design's theme. This keeps errors and consent decisions comparable.

| System | Main signal | What moves | Cost to test |
|---|---|---|---|
| [Organic](docs/Organic.md) | Deep berry, green and midnight against quieter surfaces. Original vector scenes and distinct silhouettes. | The primary action fuses with its arrow under pressure. A gate can become a large sign. | A drawing may distract from the time. Can someone spot a changed gate while walking? |
| [Typography](docs/Type.md) | One accent, live numerals, generous cropping and [monochrome city images](docs/photography.md). | Clock replacements cross-fade in place. A rare gate update travels vertically. | At large type the cover yields space to the numbers. Do the links still read as actions? |
| [Modern retro](docs/Retro.md) | A limited print palette, warm white on dark ink and a recurring route motif. | A change notice opens beside the current flight. The related itinerary updates in place. | The stripe column takes space from long names. Can the diagram handle more stops? |

## Numbers, names and places

Use Barlow Condensed for tall headings, Outfit for humanist labels, IBM Plex Mono for index marks, Fraunces for softer headlines and Manrope for precise sans-serif text. Each family uses a subset. See [Faces.kt](app/src/main/java/dev/viaggio/Faces.kt) and the [font licenses](docs/licenses). Headings fit the width of the current pane. Booking names wrap. A local date accompanies each travel leg. NH 208 boards at 10:25 and leaves at 11:10. Its 07:30 arrival belongs to the following day.

## From pocket to desk

[MainActivity.kt](app/src/main/java/dev/viaggio/MainActivity.kt) puts Today, Itinerary, Trips and Share in a bar on compact widths and a rail from 600 dp. Navigation 3 chooses a list-detail scene when two panes fit. Today then sits beside the itinerary. Selecting a booking puts its details beside the list. The second pane omits redundant branding. A narrow or short window can change the order of information within the pane. In particular, short landscape windows condense Interchange’s masthead and the type studies can put the numbers first.

The palette button opens **Design studio**. The design is independent of trip state. Switching it keeps added bookings and the current gate. The home widget follows the chosen palette. Pressing the body opens NH 208 and the lower action switches clocks. Pinning depends on launcher support.

## Personal trips

A shared planner inherits the selected type, colours and shape family. This keeps dates, confirmation review and permissions in predictable positions. The Tokyo showcase retains its nine hand-authored covers. For another destination, Today uses a wide illustration, a legible title on the surface above it and the next day of upcoming bookings. The [print study](https://rock3r.github.io/viaggio/?prints=1) shows how the same illustration reads as a poster, a cropped header and a thumbnail.

## Interaction and motion

Two separate AI passes reviewed motion. The first considered travel frequency, attention and repeated use. The second checked transitions and their implementation. We retained the brief fades for peer destinations, added a directional transition to details, made sheets finish closing before removal and reserved the strongest replacement for a changed gate. Keyboard focus draws a line on the organic button. A held press changes its contour. Only the active pane animates or announces the shared change.

We used Material’s built-in motion tokens as the first choice. Fast spatial springs drive small responses and fast effects drive opacity and colour. Standard spatial specs keep numeric and size changes restrained. The gate notice, selected time, tracking label and icon remain meaningful with animations disabled. Haptic feedback accompanies a deliberate tracking interaction. Nothing needs a looping animation to communicate status.

The [jury report](docs/jury.md) records disagreements and selection. The [verification record](docs/verification.md) separates emulator observations from outstanding physical-device checks.
