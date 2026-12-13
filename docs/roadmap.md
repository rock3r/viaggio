# Readiness for February 2027

The 0.4 build is for testing. Keep the airline, hotel, parking and train confirmations separately. These are proposed milestones. Each needs a passing rehearsal before relying on Viaggio away from home.

## December · Protect the itinerary

- [x] Use personal trips in Interchange, share a confirmation into a draft, check per-booking zones and pin a trip widget.
- [ ] Migrate local data into versioned storage with stable booking IDs and migration tests. Add an encrypted export and a restore flow. Recover an entire trip onto a fresh device in airplane mode, including notes, time zones, attachments and booking references.
- [ ] Establish a dedicated release signing key and a private update channel. Verify an upgrade with existing plans and a rollback or recovery path before moving real bookings over.

## Early January · Rehearse the full journey

- [ ] Test redacted confirmations from actual providers. Support multiple legs, PDFs, schedule changes, cancellations, boarding passes, hotel checkout and parking collection. Show the source and uncertain fields before accepting. Keep repeated imports idempotent.
- [ ] Validate personal flight status, provider limits and fallback behaviour. Show the source and last successful refresh. Test delays, gate changes, time-zone changes, a dead network and notification permission denied. Confirm a real personal Live Update and widget rollover.
- [ ] Test shares from several mail and calendar apps and a compatible assistant on real hardware. Confirm that an assistant can only submit a pending draft and can never accept it.

## Before departure · Two travellers, two phones

- [ ] Provide authenticated, revocable sharing with per-trip permissions, offline changes, duplicate and conflict handling and a deletion policy. Enforce the same boundaries on the API and MCP. Stop using temporary test rooms for any trip with personal data.
- [ ] Walk the complete itinerary with both travellers. Reboot, switch time zones, change gate, temporarily lose one phone, then restore and verify every booking offline. Repeat with large text, screen reader, reduced motion and a real launcher.
- [ ] Use a short lower-stakes trip to test the release candidate. Keep a second itinerary and original documents available throughout the rehearsal.
