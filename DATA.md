# Run Viaggio free without a receiver

**Skip the ADS-B receiver.** For a personal TripIt alternative, keep booking confirmations offline and use **FlightByte Free** for occasional status checks. Even two return trips with a connection each way fit at **$0 in flight data fees**: 80 of 120 monthly lookups, no card required ([FlightByte pricing](https://flightbyte.dev/pricing)). Keep airline notifications on and check airport boards for last-minute changes. The itinerary can work worldwide even where live updates are missing.

## Two return trips with connections leave 40 spare lookups

Budget **10 checks per flight leg**: one the day before, seven in the last three hours before departure and two around arrival. Count codeshares once. Each provider is an alternative. These estimates use published rates as of 13 December 2026, not actual invoices ([FlightByte](https://flightbyte.dev/pricing), [AeroDataBox](https://aerodatabox.com/pricing), [FlightAware](https://flightaware.com/aeroapi)).

| Travel in one billing month | Legs | FlightByte lookups | AeroDataBox units | AeroAPI before credit | Amount due* |
|---|---:|---:|---:|---:|---:|
| 1 nonstop return | 2 | 20 | 40 | $0.10 | $0 |
| 2 nonstop returns | 4 | 40 | 80 | $0.20 | $0 |
| 1 return, one connection each way | 4 | 40 | 80 | $0.20 | $0 |
| 2 returns, one connection each way | 8 | 80 | 160 | $0.40 | $0 |

\* Status only, one result page per check, no other usage or bandwidth overage. Checking every five minutes for three hours instead takes **288 lookups across eight legs**, exceeding FlightByte and AeroDataBox quotas. Count retries and manual refreshes against the same budget.

## FlightByte stops at its limit; the alternatives can bill you

**Start with lookups, not push alerts.** FlightByte Free refuses excess requests without charging. Separately, you can watch three flights per billing month. Reserve those for tight connections if you already have a server to receive updates ([terms](https://flightbyte.dev/terms), [subscriptions](https://flightbyte.dev/docs/subscriptions)). Live records appear roughly two days ahead. Match the operating flight number, route and original local departure date. Show the source and last update; missing data means **unknown**, not on time or cancelled ([flight guide](https://flightbyte.dev/docs/flights)).

**If coverage falls short**, try AeroDataBox Basic through RapidAPI, not API.Market’s seven-day trial. A [single-day status check](https://doc.aerodatabox.com/docs/openapi-rapidapi-v1.json) costs two units without flight plans, so 400 units buy 200 checks. RapidAPI caps units and requests but lists **$0.001/MB above 10,240 MB/month** and can require a card ([plans](https://aerodatabox.com/pricing), [RapidAPI](https://rapidapi.com/aedbx-aedbx/api/aerodatabox/pricing)). Credit AeroDataBox visibly and normally clear cached data within seven days ([terms](https://aerodatabox.com/terms)). Test your routes first: AeroDataBox estimates live status and time coverage at **93% in Germany versus 57% in Italy**. Those figures don’t measure gate availability ([coverage](https://aerodatabox.com/data-coverage)).

**For frequent polling**, FlightAware AeroAPI Personal charges $0.005 per flight-by-identifier page and $0.02 per schedule page. Its **$5 monthly allowance is not a spending cap**: excess goes to your card. Limit pages and stop locally before $5 ([rates](https://flightaware.com/aeroapi), [billing clarification](https://discussions.flightaware.com/t/aeroapi-4-where-is-the-developer-portal-with-apikeymanagement/86703/4)). Use it alone: combining live providers requires written permission. Keep raw data at most 30 days and never use it to substantiate compensation claims ([Personal licence](https://www.flightaware.com/commercial/aeroapi/AeroAPI_Personal_License_Jul2026_v2.pdf)).

## Feeding ADS-B saves $0 at this volume

A home receiver hears nearby aircraft positions, not worldwide schedules, cancellations or boarding gates ([OpenSky](https://opensky-network.org/about/faq)). FlightAware raises feeders’ monthly allowance from **$5 to $10**, but even eight flights with 100 checks and one schedule page each cost only **$4.16** before credit. Personal excludes API alerts, and buying a higher tier won’t improve gate or baggage coverage ([pricing](https://flightaware.com/aeroapi), [FlightAware staff](https://discussions.flightaware.com/t/when-is-inbound-fa-flight-id-populated/96100/4)).

AeroDataBox does offer non-expiring feeder credits, but only for direct accounts, not RapidAPI ([feeder rules](https://aerodatabox.com/feed)). Flightradar24’s consumer perks include **no free API access** ([FAQ](https://fr24api.flightradar24.com/docs/faq)). Install hardware only if you want the hobby.

## The booking is the best source for most of the itinerary

The [TripIt feature list](https://help.tripit.com/en/support/solutions/articles/103000063396-tripit-or-tripit-pro-) mixes data you already own with live services. Viaggio can plan a trip anywhere, but no free source I found covers every airport, operator and border. Here's where to spend the next hour of development for each use case.

| Need | Available in this build | Free option or remaining gap |
|---|---|---|
| Confirmations and tickets | Manual entry and reviewed, labelled plain text via Android Share | Add local PDF, calendar and boarding pass imports. [KDE Itinerary](https://community.kde.org/KDE_PIM/KDE_Itinerary) is a useful reference. Encrypt documents before storing them. |
| Hotels and parking | Save local times, location and private reference | Use confirmations for reservations. [Booking.com](https://developers.booking.com/demand/docs/getting-started/prerequisites) requires an affiliate agreement; municipal vacancy counts don't confirm a space. |
| Day of flight | Manual FlightByte lookup with your own key | Use airline apps for check-in, boarding passes, cancellations and rebooking. Check airport displays for the latest gate or baggage belt. |
| Rail | Store departure times in their local zones | Integrate the routes you travel. [SNCF](https://transport.data.gouv.fr/datasets/horaires-sncf?locale=en) guarantees live coverage only for selected services. [Swiss GTFS-RT](https://opentransportdata.swiss/de/cookbook/realtime-prediction-cookbook/gtfs-rt/) needs a key. |
| Weather and local time | Optional GeoNames city search and up to 16 days of forecasts via [Open-Meteo](https://open-meteo.com/en/terms) | Free for noncommercial use with attribution. Keep using city centres, not hotel coordinates. Cache results for travel days. |
| Directions and nearby places | Open a hotel or parking location in a maps app | Download regions in [Organic Maps](https://organicmaps.app/) before leaving. Use [Google Maps links](https://developers.google.com/maps/documentation/urls/get-started) for transit. Neither promises indoor directions to a boarding gate. |
| Calendar and family sharing | Calendar handoff, filtered summaries, postcards, manual JSON exchange | Add local reminders and calendar subscriptions. A shared copy won't alert family to a delayed arrival. Automatic updates require a sync service. |
| Currency, stats and loyalty | No integration yet | Use [ECB working-day rates](https://www.ecb.europa.eu/stats/policy_and_exchange_rates/euro_reference_exchange_rates/html/index.en.html) for estimates and calculate stats locally. Track points expiry manually; no free universal balance feed found. |
| Entry requirements and safety | No integration yet | Use destination authorities and [IATA Travel Centre](https://www.iata.org/en/travel-centre/) for the actual passport and transit route. Link to [government advisories](https://consular-protection.ec.europa.eu/travel-advice_en) and [MeteoAlarm](https://meteoalarm.org/en/live/). These don't replace itinerary-specific risk alerts or neighbourhood safety scores. |

## Test the feed on two trips before automating it

On your next two trips, note which updates arrived in time to change a decision. If the airline consistently beats the feed, keep its alerts and spend the effort making the next booking easy to find in airplane mode.
