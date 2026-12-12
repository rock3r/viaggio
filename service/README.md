# Local trip companion

One fictional Tokyo trip lives in memory until the process exits. Node.js 20 or later runs the service with built-in modules. The Android app also works offline.

## Try it with two devices

1. Run `node service/api.mjs` from the repository root. The server prints a random session key unless you supply one through `VIAGGIO_KEY`. It listens on 127.0.0.1 port 8714.
2. On each connected development device, use `adb -s SERIAL reverse --no-rebind tcp:8714 tcp:8714`. Substitute the correct serial from `adb devices`. Use a free port mapping on each device.
3. Add a train on device A. Open **Share → Share between devices**, enter the session key and press **Send**. This publishes the public fields of all bookings on this trip. Device notes stay local.
4. Choose **Fetch** on device B, review the additions and the server’s gate, then choose **Apply to this device**. Repeating the operation skips duplicates. Deleting a booking locally leaves the service copy intact. A gate simulated inside the app is local. The gate endpoint below changes the server copy.
5. Remove the mapping you created with `adb -s SERIAL reverse --remove tcp:8714` on each device and stop the server. Restarting it restores the initial trip.

Use fictional data. The service uses HTTP over local loopback and ADB, one shared bearer token and manual refresh. Production deployment would require accounts, encrypted transport, persistent storage, consent and conflict handling.

## HTTP API

In a second terminal, set `VIAGGIO_KEY` to the current session key. Keep it out of source control. The requests below each return the current snapshot.

```sh
base=http://127.0.0.1:8714/v1
curl -fsS -H "Authorization: Bearer $VIAGGIO_KEY" "$base/trip"

curl -fsS -H "Authorization: Bearer $VIAGGIO_KEY" -H 'Content-Type: application/json' \
  -d '{"bookings":[{"kind":"Train","title":"Tokyo to Kamakura","date":"20 May","time":"09:16"}]}' \
  "$base/bookings"

curl -fsS -H "Authorization: Bearer $VIAGGIO_KEY" -H 'Content-Type: application/json' \
  -d '{"gate":"B18"}' "$base/gate"
```

Booking kinds are Flight, Hotel, Parking and Train. Dates run from 18 May through 26 May 2027, formatted as in the example. Times use a 24-hour local clock. The key combines kind, case-insensitive title, date and time. Only these four fields are retained. The API accepts up to 200 distinct bookings per trip, 64 KiB per request, and gates B12 or B18.

## MCP

Launch `node /absolute/path/to/viaggio/service/mcp.mjs` as a stdio server from your MCP client, passing the same session key in its `VIAGGIO_KEY` environment variable. The local API must already be running. Use the executable directly so the stream contains only JSON-RPC.

The server implements initialization, ping, tool listing and calls for protocol 2025-06-18. The two read-only tools `get_itinerary` and `get_flight` accept empty arguments. This is a small prototype. It exposes the service snapshot to the client you choose and has no built-in connection to a model provider.

Run `npm run check` for service tests. The [emulator smoke test](../scripts/companion-test.sh) uses a temporary key, a fresh service and a single ADB reverse mapping.
