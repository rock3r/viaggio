# Viaggio

Viaggio is a local Android trip planner. The first launch opens a fictional trip to Tokyo in Relay. Choose **Trips → New trip** for any destination or **Trips → Open trip file** to try the [Lisbon example](backend/lisbon.json). The app reopens the last selected trip.

<img src="site/public/screens/Relay-trip.webp" alt="Relay’s Tokyo itinerary" width="29%"> <img src="site/public/screens/Relay-flight.webp" alt="Gate change in the Tokyo demo" width="29%"> <img src="site/public/screens/Lisbon.webp" alt="A personal Lisbon trip" width="29%">

**Build `app` from this branch for the Relay edition** (`dev.viaggio.lab`). It installs alongside the [Interchange beta](https://github.com/rock3r/viaggio/tree/v0.4.0) and uses separate local storage. The [public gallery](https://rock3r.github.io/viaggio/), `docs/`, `review/`, `trips/` and `service/` still belong to that earlier release. The current app uses the [Python companion](backend/README.md) and has its own [review site](site/README.md) and [motion studies](site/public/films).

## Plan a trip

1. Set the destination, default time zone and inclusive dates. Type a zone such as `Europe/Lisbon` offline, or tap **Find time zone** and pick a city. This sends the destination text to Open-Meteo and enables **Show forecast** on the itinerary. Forecasts cover trip dates within the next 16 days. The forecast request includes the city's coordinates and zone, never the itinerary.
2. Pick a cover from Nano Banana 3 or Amp Painter. Both used the same briefs and sets of three reference prints. Lisbon and Reine (Lofoten) have dedicated illustrations. Other destinations use a view above the clouds. All covers ship with the app. **Designs** changes the palette and type while keeping your cover.
3. Add up to 100 flights, trains, hotels or parking reservations per trip. Enter each start in its own local time zone, including the origin zone for departures. The timeline orders bookings by instant. For a clock change, Viaggio rejects skipped times and uses the first occurrence of a repeated hour.
4. Share selected plain text from a mail app or choose **Add → From email**. Check the proposed fields before saving. Viaggio looks for labels, ISO or English dates and 24-hour times. It doesn't read your inbox or parse attachments. For example:

   ```text
   Flight: TP 821
   Route: Rome FCO to Lisbon LIS
   28 February 2028 09:30
   Zone: Europe/Rome
   Reference: TESTONLY
   ```

5. Open a flight near departure and tap **Check flight status**. Confirm the IATA flight number, both airport codes and departure date. Supply a [FlightByte key](https://app.flightbyte.dev/signup) for this check. Only **Check now** contacts FlightByte. Closing the check clears the key. There is no polling. Keep airline alerts on: coverage and gate availability vary. See [free travel data and limits](DATA.md).
6. Share a summary, flights only, a postcard, or a `viaggio/2` file through **Share → Whole trip → Save Viaggio trip file**. Matching destination, dates and default zone? You can preview and merge new bookings. Otherwise the import creates a separate trip. The [local HTTP and MCP companion](backend/README.md) also reads these files. Transfer is manual, with no account or cloud sync.

Bookings live in app-private storage without extra encryption. Exports omit private references. Check free text yourself, and keep sensitive documents out of this prototype. Uninstalling clears the local trips. The shared review site is for fictional data only.

## Try the Tokyo design studies

Choose **Trips → Tokyo · Demo**. The study clock stays at 13:25 in Milan on 14 May 2027. **Designs** switches between twelve native layouts. [DESIGN.md](DESIGN.md) explains the nine finalists and [MOTION.md](MOTION.md) describes their shared interactions.

1. Find the gate change from B12 to **B24**. Press and hold the flight in Orbit, then release. Check boarding (13:35), departure (14:15), the next-day arrival and your seat. On a wide window both screens appear together.
2. Turn on flight tracking. Keep it in the app, request a notification or pin the widget. Switch the widget between times and seat details. Tap the gate to reopen Flight. Android and the launcher control Live Update promotion and pinning.
3. Choose **Add → From email → Use sample email**. Correct the time and save. Alternatively, share plain text to Viaggio from another Android app. For example:

   ```text
   Hotel: Nami House
   Location: Asakusa
   16 May 15:30
   Reference: VN991
   ```

4. Add a train, flight, hotel or parking reservation manually. Switch designs, open the booking, then edit or remove it. All times are local. The featured flight always heads the list, with other bookings sorted below it.
5. Open Share from Trip. Check the whole-trip and flight-only text previews. The app omits seat and private reference fields. Review free text yourself. **Postcard** sends just the artwork as a PNG.
6. Use **Save Viaggio trip file** on one device, transfer the JSON, then choose **Add → Open trip file** on another. Android previews new entries and merges them without replacing existing references. The [local HTTP and MCP companion](backend/README.md) uses the same format. Its command-line import replaces its own list.

7. In the [review site](site/README.md), add a sample booking to **Trip lab**. Copy the review link and choose **Add → Open trip link → Review plans**. The app downloads a snapshot over HTTPS, checks the same format as a trip file and waits for confirmation. It never uploads your itinerary or saves the invite.
8. Long-press the app icon and choose **Demo flight**. Open **Gate** on a wide screen to show a full-size departure board. Add the flight to Calendar from its details, tracking sheet or flight-only share preview. Open a hotel or parking booking to search Maps or create an event. Check the time zone before saving: the sample assumes Milan on 14 May and Tokyo on subsequent days.

The flight widget, shortcut, Live Update, review link and Android App Function `getFlightStatus` use the fixed demo. They never report a personal flight.

## Run and compare

Open the root project in Android Studio with Android SDK 37 and a compatible Gradle JDK (17 or later). Run `app` on Android 10 or newer. Use Android 16 or newer to exercise the App Function and Live Update request. The [parameterized previews](app/src/debug/kotlin/dev/viaggio/StudyPreviews.kt) render the actual Trip and Flight content without system chrome. Use the APK for interaction.

The Gradle tasks are `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:connectedDebugAndroidTest`. Run instrumented tests on a clean emulator. Passing `-Pandroid.testInstrumentationRunnerArguments.capture=true` also writes comparison PNGs and exported postcards under `app/build/outputs/connected_android_test_additional_output/`.

The device run used an Android 16 phone emulator. Window tests use Compose configuration overrides at 360 × 640 dp with 1.3× text and 1200 × 800 dp. These exercise the compact and paired layouts, not a physical fold, hinge, outdoor readability or frame pacing.

The project bundles generated destination artwork and typefaces from Google Fonts. The [OFL notices](licenses/) also ship in the APK assets.
