# Personal travel data

Provider terms checked 13 December 2026.

Start in **My trips → Create a trip**. Enter bookings or share confirmation text from Android, then review the draft. Your itinerary works offline. Keep real bookings on your device. Use fictional data for [shared test sessions](../trips/README.md) because anyone with the trip key can read, change or delete the shared copy.

## What works in Android

### Personal trips and assistant access

A booking stays in the app’s local preferences unless you share it. The Android share target accepts plain text, HTML, one email file (.eml) or one calendar file (.ics), subject to the sender providing a compatible content type and read access. The file limit is 256 KiB. Review text is limited to 12,000 characters. Parsing runs locally. Only the first calendar event is offered. Verify the kind, title, start, time zone and trip before saving. Supply missing or ambiguous fields yourself. Multi-leg documents, PDF and inbox sync are still open work.

Personal bookings store the time zone you accept. A valid calendar TZID can supply it. Otherwise check the proposed city or device zone, especially for outbound flights. A clock change can skip a local time entirely or repeat it. Viaggio blocks skipped times and warns when it uses the first occurrence of a repeated hour. Older bookings without a zone follow the trip city or device until edited. Shared test sessions carry the title, category, local date and time. Recheck the zone on a receiving device.

In **Trips**, open a personal trip’s menu. Pin its widget only if the home screen may show booking titles. Its arrow cycles through upcoming bookings. Its body opens the trip. Android may defer timed refreshes.

The same menu allows AppFunctions for one personal trip at a time. Access starts off. A compatible caller can request the type and local schedule of the next booking, including the zone. It can submit confirmation text as a draft. Viaggio keeps up to twelve suggestions locally, discards expired entries when the inbox is read after seven days, and removes that trip’s suggestions on deletion. Check the original before accepting. Assistant compatibility varies. The two legacy Tokyo functions are separate and can return demo additions, so keep private details out of the demo.

### Check a flight near departure

1. Add a flight with its IATA number in the title and the scheduled departure date at the origin airport.
2. Open the booking and tap **Check flight status**. Verify the number, enter your personal Aviationstack key and tap **Check status**.
3. If several segments match, choose your airport pair. Compare scheduled and updated times, gate, terminal and baggage claim where available. Confirm changes with your airline.

The [lookup](../app/src/main/java/dev/viaggio/FlightLookup.kt) sends the flight number and key directly to Aviationstack over HTTPS. The masked key stays in memory while the panel is open. Viaggio checks the scheduled local departure date on the device, even after a midnight delay. An empty result means no verified match. Try the operating carrier’s number for a codeshare.

[Aviationstack’s free personal plan](https://aviationstack.com/pricing) lists 100 monthly requests for noncommercial use. Viaggio uses the [real-time endpoint](https://docs.apilayer.com/aviationstack/docs/api-documentation) without paid historical or future schedule queries. Refreshes are manual. Each installation counts even failed attempts toward rolling limits of **8 per leg in 24 hours** and **80 total in 31 days**. Check your account for other usage and possible overage fees.

### Get local time and weather

Choose **Set city for time and weather**. Edit the search text before sending it to [Open-Meteo’s GeoNames search](https://open-meteo.com/en/docs/geocoding-api). Viaggio saves the city and time zone locally without location permission. **Get weather** sends the city coordinates and time zone. The app selects trip days locally from [up to 16 days of forecasts](https://open-meteo.com/en/docs). [Free noncommercial terms](https://open-meteo.com/en/terms) require attribution and limit usage to under 600 calls per minute, 5,000 per hour and 10,000 per day.

## Optional sources outside Viaggio

- **FlightAware** offers [ADS-B contributors](https://www.flightaware.com/adsb/) an Enterprise account. [AeroAPI Personal](https://www.flightaware.com/commercial/aeroapi/) separately includes up to USD 5 of monthly usage or USD 10 for feeders. It limits requests to 10 result sets per minute, charges by page and excludes alerts and history. Check billing before enabling it.
- **ADS-B** [broadcasts aircraft position, speed and altitude](https://www.faa.gov/air_traffic/technology/equipadsb/capabilities/ins_outs). A receiver alone cannot confirm boarding, gate changes, cancellations or baggage belts.
- **Transit** planners can pair [GTFS schedules](https://gtfs.org/documentation/schedule/reference/) with [GTFS Realtime](https://gtfs.org/documentation/realtime/reference/) where operators publish updates. [Milan](https://dati.comune.milano.it/dataset/ds929-orari-del-trasporto-pubblico-locale-nel-comune-di-milano-in-formato-gtfs) publishes timetables. [SNCF](https://transport.data.gouv.fr/datasets/horaires-sncf) also publishes delays and service alerts. Check coverage, dates and licensing for each feed.

## Where TripIt still goes further

[TripIt](https://help.tripit.com/en/support/solutions/articles/103000063396-tripit-or-tripit-pro-) adds automatic inbox import and calendar sync. Viaggio currently opens a calendar draft for one booking. Check the time zone for departures outside your selected city. TripIt Pro also offers proactive flight alerts, connection guidance and alternative flights. Viaggio’s Tokyo gate changes, widget and Live Update remain simulations.
