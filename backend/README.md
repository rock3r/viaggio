# Viaggio local bridge

This optional companion is **not live sync**. HTTP, MCP and the file commands share **one** itinerary in `backend/viaggio.sqlite3`, seeded with the [Tokyo demo](sample.json). Only use fictional data. There are no accounts or credentials: any local process can use the HTTP API while it runs. Don't expose it on a network.

From `backend/`, use [uv](https://docs.astral.sh/uv/) (it installs the script dependencies on first use):

```sh
uv run viaggio.py http  # 127.0.0.1:8787 only; Ctrl+C stops it
```

In another terminal:

```sh
curl http://127.0.0.1:8787/trip
curl http://127.0.0.1:8787/plans --json '{"kind":"Parking","title":"MXP P2","detail":"","day":14,"time":"09:45"}'
```

For a local MCP stdio client, set command `uv` and arguments `["run", "/absolute/path/to/backend/viaggio.py", "mcp"]`. HTTP need not be running. `read_trip` (`{}`) and `GET /trip` return the current itinerary. `add_plan` (`{"plan": <plan>}`) and `POST /plans` (bare plan as above) accept only its plan format and return the saved plan. Exact repeats are deduplicated.

## Android file exchange

Transfer a UTF-8 JSON file (max 1 MiB) manually. Review it first: a valid import **replaces** the entire companion itinerary, including its format. Invalid input leaves it unchanged. Export first to keep a copy.

```sh
uv run viaggio.py export > to-android.json
uv run viaggio.py import < lisbon.json  # fictional personal trip; use sample.json to reset Tokyo
curl http://127.0.0.1:8787/plans --json '{"kind":"Train","title":"Return","detail":"","date":"2028-03-01","time":"08:00","zone":"Europe/Lisbon"}'
uv run --with-requirements viaggio.py python -B -m unittest -v  # isolated tests
```

- **[Tokyo demo](sample.json)**: `{"format":"viaggio/1","plans":[...]}` contains 1–100 plans with integer `day` (14–21 May 2027). Reads return `{featuredFlight, plans}`. The fixed NH 208 flight isn't in the file.
- **[Personal trip](lisbon.json)**: `viaggio/2` requires `format`, nonblank `destination` (max 80), `start`, `end`, `zone` and `plans` (0–100). Each plan replaces `day` with `date` and its own `zone`. Dates are real `YYYY-MM-DD` dates in 1900–2100. Each local plan date must fall between `start` and `end`, inclusive. Use `UTC` or a geographic IANA ID like `Europe/Rome` (not an offset) for each zone. Reads return the full snapshot sorted by instant using each plan's zone, without a demo flight.

All plans also require `kind` (`Flight`, `Train`, `Hotel` or `Parking`), nonblank `title` (max 80), `detail` (may be empty, max 120) and local `time` (`HH:MM`). Text limits count UTF-16 code units. Extra fields, including `reference`, are rejected at both levels. Keep private details out of free text too.

## Shortlist unlabelled Fastmail messages

`fastmail_export.py` is a separate local tool for preparing extractor examples. It never writes to Fastmail, the bridge, the review site or Android. Use Python 3.11+ and a [Fastmail JMAP token](https://app.fastmail.com/settings/security/tokens) with **read-only** mail access. The token can read more than the matching messages. Store it in 1Password and revoke it after the export. Replace the example reference with your own.

```sh
OP_BIOMETRIC_UNLOCK_ENABLED=true op read 'op://Private/Viaggio Fastmail/credential' | python3 fastmail_export.py scan
```

Fastmail searches the past 365 days by sender and English or Italian subject terms, excluding Spam, Trash, Sent and Drafts. Use `scan --since 2023-01-01` to go further back. This is a shortlist: it can include ads and miss bookings with unfamiliar senders and subjects. The scan saves metadata only. Read `review.txt` in the printed folder, grouped by sender domain. A `+` marks mail with attachments.

Only after review, substitute the scan folder name and approved row numbers below. The export saves the original messages with attachments as numbered `.eml` files. It does not open them or train a model. Keep the entire `~/Viaggio-private/` folder private: the files are unencrypted and even subjects can contain booking references. Delete the folder when no longer needed.

```sh
OP_BIOMETRIC_UNLOCK_ENABLED=true op read 'op://Private/Viaggio Fastmail/credential' | python3 fastmail_export.py export fastmail-example 1,4-7
```
