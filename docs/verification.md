# Verification record · 13 December 2026

## Viaggio 0.4.0 · Interchange beta

Only fictional bookings were used. This section supersedes earlier entries about the default screen, supported imports, personal widgets and AppFunctions.

- Both Android builds, the instrumentation APK and 28 JVM tests passed. Lint caught a locale fallback that could miss language changes. The final lint run reported zero errors and nine warnings covering version updates, backup metadata, widget layouts and preference writes. The APK signature verified. The Android UX motion scan returned no findings on 38 Kotlin files and the manifest after moving the gate fill into drawing and naming the timing specs.
- The API 37 emulator suite with the loopback companion reported 27 cases including six conditional skips. The 21 executed cases include saving an assistant suggestion, changing its zone, recreation, editing, privacy checks, widget rendering and the REST round trip. A separate motion-disabled run executed eight journey, workspace and review cases with two conditional skips. The opt-in wide test passed separately at 1616 × 720, 1260 × 1052 and 1680 × 1120. It requires exactly one visible boarding time and one new gate and checks switching to a hotel and back.
- On a separate emulator, an Android share opened a booking for review. A personal trip was created during import. The launcher's pin dialog linked a widget to that trip. An Android shell AppFunctions call first returned the disabled response. Once enabled, the assistant suggestion stayed pending until reviewed. After upgrading to the optimized APK, the widget cycled from the flight to the train and opened Lisbon. Android invoked both personal functions on the optimized build. The train showed 09:16 in Lisbon and 10:16 on the device. These checks used the Android system interface, without a conversational assistant.
- The four Interchange tours, Spotlight and gate comparison were re-rendered with the Compose test clock. Decoded ticks were compared against the captures or source tours. All 50 MP4s passed the 60 Hz presentation timestamp checks. This verifies the encoded timeline. It does not measure live rendering performance on a physical phone.
- A local Playwright pass at 320, 390 and 1440 CSS pixels checked the shared landscape moment without page overflow. The six new personal-trip images opened and cycled. Switching devices preserved the playback position. On a local server a cold seek once landed at zero. The player now waits for the first decoded frame before seeking to a shared moment.
- Physical fold posture, real provider updates, restore, companion access control and assistant-app compatibility still need testing. See the [readiness checklist](roadmap.md).

## Viaggio 0.3.0

All travel test data was fictional. The [first ballot](jury.md) predates this revision.

- The debug and minified showcase builds passed. All 11 JVM tests passed. Android lint found no errors and seven warnings. Six concern dependency versions, the backup declaration and widget layout. One suggests a preferences shortcut that discards the write result. The flight meter needs that result to avoid spending an unrecorded request. The Android UX motion detector scanned 31 Kotlin files and the manifest with no findings.
- On an API 37 emulator, the core suite passed with normal animation and with animation scales at zero. The runner reports 20 cases, including five opt-in cases that skip without their flags. The core exercises all nine gate changes, stored city separation, flight parser fixtures, booking import and edit through recreation, local API and MCP, notification changes, widget actions, intent construction and OS registration. The APK signature and generated metadata for both AppFunctions were verified. The signed showcase build registered all three launcher shortcuts. Their actions opened My trips, Add booking and Flight.
- A separate live run created a shared Tokyo session, checked that notes stayed off the service, changed the gate over HTTP and waited for the Android notification to show B18. Cleanup deleted the session. In a separate browser test on GitHub Pages, Trip control created a session, changed B12 to B18 and added a train. The session was then deleted. The [hosted tests](../scripts/check-trips.mjs) checked isolation and deletion with two additional temporary trips. Three local companion tests passed.
- The [art service](../trips/README.md) passed six offline tests, including concurrent misses, quota enforcement and retry after interruption. One live generation attempt timed out. A successful Reykjavík render returned a 1,024 × 1,024 JPEG. The repeat request took 0.33 seconds and returned identical bytes. Android requested the cached print and redisplayed it after activity recreation. Two combined test runs timed out with the keyboard covering the action. The picker now clears focus on Done. After dismissing the keyboard and invoking the print action through Compose semantics, both cover tests passed together. The Lisbon picker switched from ImageGen to Google Nano Banana 3. See [the screen captures](https://rock3r.github.io/viaggio/?prints=1).
- Each of 50 MP4 files passed a full presentation timestamp check. The 36 device tours and gate comparison have 720 frames each. The nine Spotlights, three gesture films and gesture comparison have 510 frames each. All 33,270 timestamps are spaced at 1/60 s. These renders use the Compose test clock. A device can still drop frames at playback.
- Playwright exercised gallery tabs at 320, 390, 800, 1,024 and 1,440 CSS pixels with no page overflow. The Lisbon comparison supports keyboard switching, a share link for each print and feedback targets. The new targets were checked with a mock review response. The earlier real two-browser feedback test is recorded below. A gallery-only Impeccable exception keeps the bundled Fraunces face used by the app.
- A live authenticated Aviationstack lookup, assistant invocation, calendar insertion and real airline alerts remain unverified. Only the Tokyo demo drives the widget and Live Update. Personal trips use manual refresh and a shared planner in each visual theme. See the [provider guide](data.md).

## Original release · 12 December 2026

The figures below describe tests on a development machine and an isolated API 37 Android emulator. All trip data was synthetic.

### Original checks

| Check | Result |
|---|---|
| Android UX Skills and UX Studio 1.1.0 | The product check passed with assumptions marked. Studio started locally and its exported baseline was applied in scratch. The final source detector scanned 22 Kotlin files and the manifest with zero blockers or advisories. The optional modern Android CLI was absent from PATH. Rendering and interaction used Gradle, the emulator, ADB and Android UX adaptive probes. |
| Clanker UXR Panel 1.0.0 | Verified installed. Adapted the critique roles to three AI design directors, two rounds and a separate motion review. See [jury](jury.md). |
| Android build | Debug app, debug Android tests and minified showcase APK built. Four JVM tests passed. The showcase APK passed apksigner verification and launched on the emulator. |
| Android lint | Zero errors. Six warnings cover dependency versions, the backup declaration, the widget background and layout. |
| Instrumented application | Nine tests passed with notifications allowed and the companion service attached. The core suite exercises gate changes and hotel code disclosure across all nine finalists, imported text review across activity recreation, manual input, scoped sharing and the incoming share path. |
| System integration | The optimized app pinned its widget through the launcher. Tapping the lower action showed Haneda 07:30 +1, the body opened NH 208, and the changed gate propagated. The notification record carried PROMOTED_ONGOING. The system chip displayed B18 and opened the update. The widget followed all nine palettes. |
| Android AppFunctions | Checked service registration, binding permission and the generated nextFlight metadata inside the APK. External invocation from an assistant remains untested. |
| Local service | Three Node tests passed. Checked authorization, duplicate handling, atomic batches, note exclusion and read-only MCP. The smoke script called get_flight over stdio, posted a booking from Android via ADB reverse and fetched it back over REST. A simultaneous two-device session remains untested. |
| Gallery | All 117 screens and 41 posters decoded on the hosted site. All 41 movies loaded and sought to 3.25 seconds. The playhead stayed at that time across four layout and design changes. The gallery, comparison zoom, archive and keyboard navigation were exercised with Playwright, including widths of 320 and 390 CSS pixels. Narrow comparisons scroll horizontally within the gallery. |
| Playback | Each movie passed the 60 Hz presentation timestamp check. One browser run on the hosted Hanami portrait movie reported one dropped frame out of 698 processed. Another check advanced three frames and stepped back three frames, verifying the counter and comment position on each step. The timeline calculation round-tripped all 720 frame positions. |
| Feedback | In a disposable room, a desktop browser posted a note at 3.5 seconds in Interchange’s tablet view. An independent phone-sized browser opened the note at that time and replied from the hotel screen. The desktop received the reply automatically. The two profiles could delete their own comments. A public view link omitted the invitation. |
| Downloads | The public gallery ZIP and Android APK matched the published SHA-256 checksums. The expanded-foldable movie and the archive worked from an extracted copy in a browser. |

## Adaptation and motion

The gallery contains eight phone scenes, two narrow scenes at 320 dp and 130% type, two 1200 × 800 dp tablet scenes and one crop of the launcher widget with its Live Update per finalist. The app screens were captured on the debug build with deterministic entry points. The launcher crops came from the optimized showcase build. The two original 30 fps comparison edits were replaced with the following 60 fps set.

### Motion capture

The first 60 fps gallery had 36 solo tours, three solo gestures and two comparisons. The new gallery adds nine portrait Spotlights. All nine finalists run through the same gate change, itinerary and hotel sequence in four emulator window sizes. The landscape and expanded foldable cases use resized windows on the emulator. They do not simulate hinge physics.

| Layout | Video pixels | Density |
|---|---:|---:|
| Portrait | 720 × 1616 | 280 dpi |
| Landscape | 1616 × 720 | 280 dpi |
| Expanded foldable | 1260 × 1052 | 240 dpi |
| Tablet | 1680 × 1120 | 224 dpi |

The first recordings used variable-rate screen captures. The new walkthroughs advance the Compose test clock by one tick per frame. Android finishes drawing before each screen sample. Reading holds reuse the settled image. The encoder sets H.264 presentation timestamps at 1/60 s and does no motion interpolation. These deterministic renders illustrate the interactions. Measuring real-time frame pacing requires a separate device benchmark. Playback counters come from the browser and depend on the viewing device.

The recording script requires an isolated disposable emulator with both debug APKs installed, FFmpeg with libx264, ImageMagick, Python 3 and cwebp. It changes the emulator window and animation settings. The Android test is opt-in.

```sh
scripts/record-motion.sh
LAYOUTS=portrait SCENE=touch DESIGNS="1 7 10" scripts/record-motion.sh
LAYOUTS=portrait SCENE=encore scripts/record-motion.sh
python3 scripts/encode-motion.py
python3 scripts/encode-motion.py --encore
python3 scripts/encode-motion.py --encore --verify
python3 scripts/encode-motion.py --gestures
python3 scripts/encode-motion.py --verify
python3 scripts/encode-motion.py --gestures --verify
```

The Android UX launch probe exercised the default Interchange design at the sizes below after a fresh start. The process survived all six sizes with no detected clipping or letterboxing. All 54 measured touch targets met the 48 dp floor. Tab traversed five distinct controls. The compact landscape header was revised after an earlier run left the time and gate below the fold.

| Window in dp | Targets checked |
|---|---:|
| 412 × 915 | 5 |
| 915 × 412 | 7 |
| 841 × 701 | 10 |
| 1024 × 640 | 9 |
| 1280 × 800 | 11 |
| 1600 × 900 | 12 |

A separate run with keyboard focus already on Flight details scrolled the pane to keep that action visible. The probe then measured only a slice of the palette button at the top on four sizes. This remains a keyboard and resize edge case. The launch probes cover a subset of interactions. Eight formal checks per tier remain unverified in the Tier 3 and Tier 2 audit. There is no adaptive certification claim.

The app was exercised with Android’s animation scale at zero and at normal speed. The next steps for a shipping product would include TalkBack reading order and announcements, physical fold and hinge states, real keyboard and pointer navigation, older Android releases, tactile feedback, release frame timing and field testing with travellers.

## Repeat the checks

Use a fresh development emulator with no personal bookings or port mapping on 8714. Commands run from the project root. Replace the serial with the intended emulator. The instrumentation uses the installed app’s local trip and exercises notifications.

```sh
export ANDROID_SERIAL=emulator-5554
build-brief ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:assembleShowcase :app:lintShowcase
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell pm grant dev.viaggio android.permission.POST_NOTIFICATIONS
npm run check
scripts/companion-test.sh
```

The capture script needs ImageMagick. It uses debug-only navigation extras. To reproduce the three lead designs on the current viewport, run the following command.

```sh
DESIGNS="1 6 9" PAGES="Today Flight Changed Plan Booking Add Share Manual" scripts/capture.sh
```

The UX plugin’s CLI can run `product check`, `detect --json app/src/main` and `adaptive test --package dev.viaggio --activity .MainActivity --serial "$ANDROID_SERIAL" --label fresh --probes orientation,touch-targets,keyboard-nav`. Choose a new label for further runs.
