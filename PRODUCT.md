# Viaggio

## Platform & Form Factors
Android with Jetpack Compose, adaptive on phones, foldables and tablets. One identity across devices. The working name Viaggio and package dev.viaggio are inferred from the workspace.

## Users
Independent travellers planning a multi-leg trip, people in transit who need the next change immediately, and companions who need a copy of the plan (inferred).

## Product Purpose
Organise travel from confirmation to arrival. Track flights, plan and share a trip, and take bookings directly from Android's Sharesheet or enter them by hand.

## Positioning
A personal alternative to TripIt with programmatic API access, MCP access for AI assistants, Android AppFunctions, interactive widgets and live flight updates.

## Current milestone

Interchange is the selected product direction. The initial beta targets personal travel in February 2027. The [readiness checklist](docs/roadmap.md) covers data recovery, trustworthy updates, ingestion, companion access and the offline rehearsal. The studio remains available for comparison.

## Operating Context
In a queue at the airport with one hand free, at home with a large screen, or on a train with unreliable connectivity (inferred). Calendar days and local time zones can change between stops.

## Capabilities and Constraints
The first booking types are flight, hotel, parking and train. The optional hosted backend supports time-limited test sessions. Personal trips work offline, with opt-in city, weather, illustration and flight lookups. The exploration must exercise the same tasks across all visual systems. Where a live provider would be required, show simulated state honestly.

## Evidence on Hand
The studio studies share one fictional Tokyo itinerary. Lisbon and Reykjavík exercise independent destination artwork. User-entered trips can use other places and dates. Only synthetic bookings were used in testing.

## Product Principles
- Make the next action and its local time readable at a glance (inferred).
- Review imported data before saving it (inferred).
- Keep a trip usable offline and let the traveller choose what to share (inferred).
- Make transitions legible with motion turned off (inferred).

## Screens & Flows in Mind
- Find the trip in progress and follow a gate change.
- Inspect the itinerary and open a reservation.
- Review a shared confirmation or add a booking manually.
- Send a companion the itinerary and continue on another screen.
