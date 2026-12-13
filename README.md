# Viaggio · Android travel planner

A Jetpack Compose travel companion, built twelve ways and narrowed to nine. Open the **[interactive gallery](https://rock3r.github.io/viaggio/)** to compare the same journey across designs. Install the **[Android prototype](https://github.com/rock3r/viaggio/releases/latest/download/viaggio.apk)** to try the gestures, gate updates and Home widgets.

[![Hanami, Dispatch and Interchange on Android](docs/winners.jpg)](https://rock3r.github.io/viaggio/)

| Direction | First | Second | Third | Alternate |
|---|---|---|---|---|
| [Organic](https://rock3r.github.io/viaggio/?family=1) | Hanami | Grove | Firefly | Tidepool |
| [Typography](https://rock3r.github.io/viaggio/?family=2) | Dispatch | Interval | Aperture | Folio |
| [Modern retro](https://rock3r.github.io/viaggio/?family=3) | Interchange | Airpost | Afterglow | Orbital |

**Interchange** opens first. Its route stripes lead from boarding time and gate to the rest of the trip. Two of three AI reviewers chose it overall. The third preferred Hanami, whose gate tile doubles as a sign you can show someone across a crowded lounge. [Read the ballots and disagreements](docs/jury.md).

## Plan another trip

Choose **Trips → Create a trip**. Try “Lisbon in spring” for the two bundled illustrations. A new trip has its own bookings and private notes. Add a flight, hotel, train or parking reservation manually, or send confirmation text from the Sharesheet or the Android text selection menu. Review the date and time before saving. Open a booking to edit it, remove it, draft a calendar event or hand a search to a maps app.

- **Today → photo icon** switches between the offline horizon, a local photo and a destination print. Lisbon also has ImageGen and Nano Banana 3 versions. [Compare the two prints](https://rock3r.github.io/viaggio/?prints=1).
- **Set city for time and weather** looks up a city, saves its time zone locally and lets you request a forecast. Check the calendar zone when a leg departs from another city. Each draft is one hour long.
- **Check flight status** uses your own Aviationstack key for on-demand lookups. See the [personal travel data guide](docs/data.md) for costs, coverage and alternatives.
- **Share → Share between devices** creates or joins a seven-day [test session](trips/README.md). Use fictional data. Anyone with a trip key can read, add to or delete its shared copy. Refresh and review incoming bookings before merging them. Edits and deletions stay local. Keep this key separate from a gallery feedback invitation.

## Watch and review

The [design gallery](https://rock3r.github.io/viaggio/) has a solo walkthrough of every finalist in portrait, landscape, an expanded foldable window and a tablet window. Switch among the four full walkthroughs at the same moment. Each design also has a shorter Spotlight film of its own interaction. Tap the 60 fps label to see browser playback statistics and step by one frame. [Films](https://rock3r.github.io/viaggio/?film=0) contains two comparisons and three solo gestures. [Archive](https://rock3r.github.io/viaggio/studio/) collects original artwork, screenshots, alternate directions and studio notes.

Review links enable shared notes. Anyone holding one can read the thread and add comments. A note can point to a particular screen, comparison, or frame. **Share → Copy public view** omits the review key. Offline files show the public gallery. The [review service](review/README.md) runs separately from the travel API.

## Take the trip

The trip is fictional. It is 09:43 in Milan on 18 May 2027. You have 42 minutes before boarding NH 208. The arrival at Haneda is the next morning. Times in this demo stay fixed so every design faces the same test.

1. Open **Flight details**, turn on tracking and choose **Simulate gate change**. Go back to Today. Follow B12 to B18 in the [gallery](https://rock3r.github.io/viaggio/?scene=2), the itinerary, the notification and the widget.
2. Tap the **palette** to switch designs. Try holding Hanami’s flight button, enlarging the yellow gate, tapping Interval’s 42 and reading Airpost’s tickets. **Show 3 alternates** opens the other candidates. The same sheet lets you reset the gate and, on supported launchers, add the flight widget.
3. Open **Itinerary → Hotel Kumo**. Find check-in, checkout and station directions. Reveal the reservation code. Try landscape or a tablet for paired panes.
4. Choose **Add booking → Import confirmation → Use sample train email → Review details**. Correct the draft before saving. You can also share selected text from another Android app, paste a confirmation or type a flight, hotel, parking or train booking. Saved additions are local and removable.
5. Compare the flight’s Share icon with the **Share** destination. One previews the selected booking. The other previews the trip. Private notes start off. The Android Sharesheet sends a snapshot.
6. Under **Share → Share between devices**, start sharing and copy the trip key. Enable tracking and paste the key into [Trip control](https://rock3r.github.io/viaggio/flight/). Switch the gate there. The phone polls every 12 seconds while active. Android schedules background checks approximately every 15 minutes or later. This simulation drives the Tokyo widget and notification. The Android AppFunctions `nextFlight` and `tokyoItinerary` expose the demo on supported versions. The [local companion](service/README.md) remains available for development.

## Install or build

The [release](https://github.com/rock3r/viaggio/releases/latest) includes a locally debug-signed, optimized showcase APK for Android 9 and later, its checksum and an offline gallery. Use a test device and fictional information. The Tokyo travel feed is simulated. There are no user accounts, automatic inbox or PDF connectors, production sync or airline push alerts. Live Update promotion depends on Android and notification settings.

For a source build, install Android SDK 37 and a compatible JDK. We used JetBrains Runtime 25, Gradle 9.7.1, Android Gradle Plugin 9.4.1 and Kotlin 2.4.21. Set `ANDROID_HOME` or create an untracked `local.properties` with `sdk.dir`. The commands below use the repository wrapper with build-brief. If build-brief is unavailable, omit that command prefix.

```sh
build-brief ./gradlew :app:assembleDebug :app:assembleShowcase :app:testDebugUnitTest :app:lintShowcase
npm run check
```

The showcase APK is in `app/build/outputs/apk/showcase/`. Node.js 20+ runs the optional companion and its tests without an install step. The gallery runs directly from [docs/index.html](docs/index.html) or through a static server rooted at `docs`.

## Inside

- [Product assumptions](PRODUCT.md) and [design decisions](DESIGN.md)
- [Organic](docs/Organic.md), [typographic](docs/Type.md) and [retro](docs/Retro.md) studio notes
- [Verification and reproduction steps](docs/verification.md)
- [Kotlin sources](app/src/main/java/dev/viaggio), [companion service](service) and [gallery assets](docs/screens)
- [Generated city images and prompts](docs/photography.md) and [font licenses](docs/licenses)
