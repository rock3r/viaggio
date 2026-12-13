# Viaggio trip sessions

[Check the service](https://viaggio.seebs.biz/health) · [Worker source](src/index.ts) · [Database schema](schema.sql) · [Local companion](../service/README.md)

A session lets two devices, a script or an MCP client read the same trip. The Cloudflare Worker stores a snapshot and revision in D1. The Tokyo flight and gate changes are simulated. No airline feed is connected.

**Use fictional trips only.** Anyone with the bearer key can read, edit or delete the entire trip. The service has no accounts, recovery flow or separate viewer keys. It returns the key once, when the session is created, and stores its SHA-256 digest. Keep the key out of URLs, logs and source control. Avoid sending notes, email bodies or reservation references. The API only retains the four public booking fields, but any information in the trip name or booking title will be visible to everyone with the key.

## Run the live checks

From the repository root with Node.js 20 or later, run `npm run check:trips`. The [smoke test](../scripts/check-trips.mjs) creates two disposable sessions on the live service. It ignores existing credentials and prints no keys. It checks access without a key, field filtering, session isolation, duplicate handling, date and time validation, rejected batch rollback, gate changes and revision consistency. Cleanup requests deletion even when a check fails and verifies each trip returns HTTP 404.

Allow a minute between runs. The service limits session creation to five requests and other session operations to 100 requests per IP address per minute. A 429 means to wait before trying again. Sessions expire seven days after creation. Reads stop working at expiry and an hourly job removes expired rows.

## Try the REST API

Run this block in Bash with curl and jq. It creates a fictional trip, adds a train, checks the itinerary, changes the demo gate and fetches the updated flight. The subshell keeps the key local and deletes the session when it exits. The authorization header goes to curl over standard input.

```bash
(
  set +x
  set -euo pipefail
  api=https://viaggio.seebs.biz/v1
  key=$(curl -fsS "$api/session" -H 'Content-Type: application/json' \
    -d '{"demo":true,"gate":"B12","bookings":[]}' | jq -er '.key')

  trip_request() {
    printf 'Authorization: Bearer %s\n' "$key" | curl -fsS -H @- "$@"
  }
  trap 'trip_request -X DELETE "$api/session" | jq .' EXIT

  trip_request "$api/bookings" -H 'Content-Type: application/json' \
    -d '{"bookings":[{"kind":"Train","title":"Sample express","date":"20 May","time":"09:16"}]}' | jq .
  trip_request "$api/trip" | jq .
  trip_request "$api/gate" -H 'Content-Type: application/json' -d '{"gate":"B18"}' | jq .
  trip_request "$api/flight" | jq .
)
```

All trip POST requests require JSON with a content length up to 64 KiB. After creation, send `Authorization: Bearer <key>` on every trip request. The independent [destination artwork](#destination-artwork) endpoint needs no key. Browser requests must originate from `https://rock3r.github.io`.

| Request | Behaviour |
| --- | --- |
| `POST /v1/session` | Accepts a trip and bookings. Returns HTTP 201, the trip, a 32-character key, revision 1 and an expiry in Unix milliseconds. |
| `GET /v1/trip` | Returns the current trip, bookings, simulated flight if present, revision and expiry. |
| `GET /v1/flight` | Returns the flight and revision. The flight is null for custom trips. |
| `POST /v1/bookings` | Merges a `bookings` array into the trip and returns the resulting snapshot. |
| `POST /v1/gate` | Sets the demo gate to `B12` or `B18` and returns the updated trip. Custom trips return HTTP 404. |
| `DELETE /v1/session` | Closes the session for every device and returns `{"closed":true}`. |

The Tokyo demo accepts dates from `18 May` through `26 May` in 2027. Set `demo` to true and supply the starting gate. Bookings are supplied by the caller, so an empty array starts with no itinerary entries. For a custom trip, replace the creation payload with a name of up to 60 characters and real calendar dates between 1900 and 2199 formatted as `YYYY-MM-DD`.

```json
{
  "name": "Fictional leap day",
  "bookings": [
    { "kind": "Parking", "title": "Sample car park", "date": "2028-02-29", "time": "08:00" }
  ]
}
```

Each booking has a kind (`Flight`, `Hotel`, `Train` or `Parking`), a title of up to 80 characters, a date and a local time in 24-hour `HH:mm` format. A matching kind, case-insensitive title, date and time identify a duplicate. Sending the same booking twice leaves one entry. Every accepted update increments the revision. The service sorts by date and time, accepts up to 200 bookings per batch and stores up to 200 distinct bookings per trip. Invalid entries reject the whole batch. Omitting an existing entry leaves it in the trip.

HTTP 400 means invalid input. A missing or malformed key returns 401. A well-formed key for a closed, expired or unknown trip returns 404 on reads. If concurrent updates produce a 409, fetch the trip again and review it before retrying.

## Use MCP with a cloud session

Run `node /absolute/path/to/viaggio/service/mcp.mjs` as a stdio server from your MCP client. Supply `VIAGGIO_CLOUD=1` and the session key as `VIAGGIO_KEY` through your client's environment settings. Use a session that is still open. The REST example above closes its session automatically.

The read-only tools `get_itinerary` and `get_flight` accept empty arguments. The client can read the resulting public trip data. Its environment still contains the full bearer key, so choose a trusted client. With cloud mode unset the server uses the [local API](../service/README.md).

## Destination artwork

Send a public place name to `POST /v1/art` to get an illustrated destination. The response is a binary JPEG. The model can invent details or add inaccurate lettering. A wide centre crop leaves room for an accurate destination label in the app. Use the image as decoration only.

```bash
curl -fsS --max-time 150 -D - -o reykjavik.jpg \
  -H 'Content-Type: application/json; charset=utf-8' \
  -d '{"place":"Reykjavík, Iceland"}' https://viaggio.seebs.biz/v1/art
```

Send only `place`. Omit the trip key, personal details, addresses and reservation data. The UTF-8 JSON request must include a content length up to 2 KiB. The name accepts up to 120 Unicode characters, including letters, combining marks, numbers, spaces and common place-name punctuation. At least one letter is required. Extra fields, control characters and arbitrary model settings are rejected. The Worker normalizes Unicode, spacing, punctuation and case for lookup.

| Response | Meaning |
| --- | --- |
| `200 image/jpeg` and `X-Art-Cache: MISS` | A new image was rendered and saved. |
| `200 image/jpeg` and `X-Art-Cache: HIT` | The same bytes were read from the shared cache. |
| `400`, `413` or `415` | Correct the place, body size or content type. |
| `429` | A request limit or the daily generation quota was reached. Respect `Retry-After` in seconds. |
| `503` | A render is pending or unavailable. Show a local fallback and check again later. |

The [Worker](src/art.ts) passes the normalized place to [FLUX.1 Schnell](https://developers.cloudflare.com/workers-ai/models/flux-1-schnell/) with a fixed illustration prompt and four steps. D1 stores a SHA-256 digest of the normalized name, the date and up to 1,000,000 bytes of image data. Anyone requesting the same place can reuse the result. There is no link to a trip or traveller. The Worker does not log the request or save the input name. The hourly cleanup drops images older than 60 UTC days and reservation records older than 24 hours.

One atomic SQL statement reserves a slot before each inference. **The service allows four generation attempts globally per UTC day.** A failed request uses its slot. Concurrent requests for the same place share a three-minute waiting period before another attempt can start. Cache hits remain available after the daily cap. Per-IP request limits are 20 artwork requests and two uncached attempts per minute.

[Cloudflare's Workers AI pricing](https://developers.cloudflare.com/workers-ai/platform/pricing/) lists a shared free allocation of 10,000 Neurons each day. At the listed 4.8 Neurons per 512-pixel tile and 9.6 per step, four 1,024 × 1,024 images at four steps total about 230.4 Neurons. Other workloads on the same account consume that allocation too. The application cap only covers this endpoint.

To check the Worker locally, run `npm run typecheck` and `npm run build` inside `trips/`. Run `node --experimental-strip-types --test test/art.test.mjs` with Node.js 22.13 or later for offline tests using in-memory SQLite and a stub model. The [schema](schema.sql) is additive. Apply it to the bound D1 database before deploying the Worker. Local tests require no AI credentials.
