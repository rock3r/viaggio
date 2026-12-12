# Verification record · 12 December 2026

The figures below describe tests on a development machine and an isolated API 37 Android emulator. All trip data was synthetic.

## What ran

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
| Gallery | All 117 images decoded locally. Both recordings played, gallery zoom and keyboard navigation worked, and the page stayed within viewport widths of 320, 390, 770, 1024 and 1440 CSS pixels. Phone comparison on narrow displays scrolls horizontally within the gallery. |

## Adaptation and motion

The gallery contains eight phone scenes, two narrow scenes at 320 dp and 130% type, two 1200 × 800 dp tablet scenes and one crop of the launcher widget with its Live Update per finalist. The app screens were captured on the debug build with deterministic entry points. The launcher crops came from the optimized showcase build. Recordings combine three emulator captures with labels. They illustrate interactions and cannot establish frame pacing.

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
