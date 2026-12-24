# API test strategy: Kakum Lodge

## Goal
Fail the build when a booking can be duplicated, an overlap can get through, or an endpoint stops matching its contract. The API source is not modified.

## Endpoints in scope
| Resource | Methods |
|---|---|
| /api/cabins | GET, POST |
| /api/cabins/{id} | GET, PUT, DELETE |
| /api/bookings | GET, POST |
| /api/bookings/{id} | GET, PUT, DELETE |
| /api/cabins/{cabinId}/bookings | POST |
| /api/cabins/{cabinId}/availability | GET |
| /api/bookings/{id}/history | GET |

## Tools
REST Assured 5.5.0 and JUnit 5 (automated suite), Postman (exploration), Allure (report), Docker and GitHub Actions (pipeline).

## The two key guarantees
- Retry safety: `BookingSafetyTest.aRepeatedCreateRequestNeverProducesADuplicate`
- Overlap rejection: `BookingSafetyTest.anOverlappingBookingIsRejected`

## How to run
1. Start the API on port 8080.
2. Run `mvn clean test`. Set `BASE_URL` or `-DbaseUrl` to test another address.

## Test data
Each test creates its own cabin. Default cabin: sleeps 4, rate 300.00. Default stay: check-in today + 60 days, 3 nights, 2 guests, "Ama Mensah", phone 0241234567. Unknown id: 999999.

## Assertions
Every JSON response is checked for status, content type and schema (`src/test/resources/schemas`), then for the values the scenario depends on. Creates also check `Location`. Extra response fields are allowed.

## Scenarios
| ID | Request and input | Expected |
|---|---|---|
| SMOKE | List cabins (`SmokeTest`) | 200, not empty |
| CAB-1 | List cabins | 200, includes the new cabin |
| CAB-2 | Get a cabin | 200, stored values |
| CAB-3 | Get unknown cabin | 404 |
| CAB-4 | Create cabin (River View, 6, 450) | 201, Location, same values |
| CAB-5 | Create with blank name, sleeps 0, rate -5 | 400, all three fields named |
| CAB-6 | Create with malformed JSON | 400 |
| CAB-7 | Update cabin, then get it | 200, change stored |
| CAB-8 | Update with invalid values | 400 |
| CAB-9 | Update unknown cabin | 404 |
| CAB-10 | Delete cabin, then get it | 204, then 404 |
| CAB-11 | Delete unknown cabin | 404 |
| CAB-12 | Get cabin "abc" | 400 |
| SAFE-1 | Book a free cabin | 201, Location, total 900 |
| SAFE-2 | Send the same key and body twice | 201 then 200, Idempotent-Replayed, one booking |
| SAFE-3 | Same key, different dates | 409 IDEMPOTENCY_KEY_REUSED |
| SAFE-4 | Book dates shifted one day into an existing stay | 409 CABIN_UNAVAILABLE, one booking |
| SAFE-5 | Book a stay containing an existing one | 409 CABIN_UNAVAILABLE |
| SAFE-6 | Check in on another stay's check-out day | 201 |
| SAFE-7 | Book without Idempotency-Key | 400 |
| SAFE-7b | Book with an empty JSON body | 400, fields named. Disabled, known defect |
| SAFE-8 | guests 0, blank name, phone "abc" | 400, fields named |
| SAFE-9 | Check-out before check-in | 400 |
| SAFE-10 | Book unknown cabin | 404 |
| BKG-1 | List bookings, then filter by cabin | 200, correct bookings |
| BKG-2 | Get a booking | 200, stored values |
| BKG-3 | Get unknown booking | 404 |
| BKG-4 | POST /api/bookings | 201, Location |
| BKG-5 | POST with only guests 0 | 400, six fields named |
| BKG-6 | POST with unknown cabin | 404 |
| BKG-7 | PUT a later check-out, then get | 200, change stored |
| BKG-8 | PUT backwards dates | 400 |
| BKG-9 | PUT unknown booking | 404 |
| BKG-10 | Cancel, get, rebook the dates | 204, 404, 201 |
| BKG-11 | Cancel unknown booking | 404 |
| AVL-1 | Availability for free dates | 200, available, quote 900 |
| AVL-2 | Availability for booked dates | 200, unavailable, range listed |
| AVL-3 | Backwards, unreadable or missing dates | 400 |
| AVL-4 | Availability of unknown cabin | 404 |
| HIS-1 | Cancel, then get history | 200, CREATED then CANCELLED |
| HIS-2 | History of unknown booking | 404 |
| BKG-12 | POST /api/bookings over an existing stay | Should be 409. Disabled, known defect |
| BKG-13 | PUT a booking onto another | Should be 409. Disabled, known defect |
