# Viaggio review site

The review server runs on loopback with Python 3.9+ and SQLite. Set `PORT` and `VIAGGIO_INVITE` (32 random hex digits), then run `python3 site/server.py`. Use an HTTPS reverse proxy that forwards the original host and scheme. Open `/<invite>/` with the trailing slash. The root deliberately returns 404. The review link is a shared invitation: anyone with it can download the app and source, read and add notes, and add sample bookings. Names are self-reported. Use only fictional data.

The site stores feedback and plans in `.amp/in/review.sqlite3`. An invitation change revokes old URLs without removing data. Stop the public tunnel to stop sharing. The SQLite file, personal configuration and invitation do not belong in a source download.

## Review a take

Choose a study and window, then scrub or pause. **Leave a note** pins the video time. Select the link on a note to revisit the frame. The link icon copies the selected study and device, plus the time when paused. **Archive** has both editions of each screen, the earlier synchronized player, jury book, prints and downloads. Reduced-motion browsers start paused.

**Covers** (`#covers`) compares six offline prints for personal Android trips. Each pair used the same brief and references with Nano Banana 3 (Google `gemini-nano-banana-3`) and Amp Painter (GPT Image, exact version not exposed). Open a print, choose **Full size**, and use **Flip pair** to compare the same area. **Leave a note** pins the visible destination and model. The wing is the fallback when no destination matches.

**Personal trips** (`#personal`) shows the covers in Relay, city search and weather, flight lookup and sharing. These are screenshots of fictional trips on an Android 16 emulator. They use the same feedback controls as the original studies. The archived APK and source are the Tokyo study edition. Build the current Android project for personal trips.

`GET api/trip` downloads a `viaggio/1` trip. `POST api/plans` takes JSON such as `{"kind":"Hotel","title":"Nami","detail":"Asakusa","day":16,"time":"15:30"}`. Duplicates are ignored. All URLs are relative to the invite. This shared demo is independent of the local stdio MCP companion. Run `python3 -B -m unittest discover -s site` to exercise the API, media ranges and storage.

## Rebuild the films

Run the Android connected test task on a clean Android 16 phone emulator with `android.testInstrumentationRunnerArguments.class=dev.viaggio.FilmTest` and `android.testInstrumentationRunnerArguments.film=true` as Gradle project properties. Before another device run replaces the outputs, run `python3 site/encode.py app/build/outputs/connected_android_test_additional_output` with FFmpeg on PATH. Each recording contains a press, gate opening, and return to the itinerary. Camera profiles use Compose forced sizes in dp, not physical hinge or performance measurements.

The repository includes the current films, screens and artwork in `site/public/`. The server maps `archive/` to `.amp/in/review-assets/`. Restore that directory from the review bundle to enable the older gallery, jury and packaged downloads. Keep the invitation and feedback database out of this directory.
