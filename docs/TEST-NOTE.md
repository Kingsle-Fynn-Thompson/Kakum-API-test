# Test note and rationale

## Findings
1. **KD-1:** `POST /api/bookings` has no overlap check, so it can double-book a cabin.
2. **KD-2:** `PUT /api/bookings/{id}` has no overlap check either.
3. `POST /api/cabins/{cabinId}/bookings` with `{}` is reported as missing or malformed JSON instead of returning field-level validation errors.
4. The older `POST /api/bookings` takes no Idempotency-Key, so a retry can create a duplicate.
5. The OpenAPI spec lists 200 for creating cabins and old-route bookings, and for deletes. The API returns 201 and 204. The spec also omits most error responses for these routes.

**Until KD-1 and KD-2 are fixed, the retry and overlap guarantees hold only for `POST /api/cabins/{cabinId}/bookings`. The front desk should use that route.**

## Decisions
- **Known defects are disabled, not deleted.** They appear as skipped in Allure with the reason. Enabling them would keep every build red, because the API is outside this lab's scope to change. A green build therefore does not mean these three paths are safe.
- **201 and 204 are asserted** where the spec says 200, because the API's behaviour is the correct REST convention and the spec looks incompletely generated.
- **Schemas are written from the OpenAPI components**, with required fields added. Extra fields are allowed, so seasonal pricing will not break unrelated tests. A contract change needs the schemas updated by hand.
- **Each test creates its own data**, so order and reruns do not matter. Data stays in memory until the API restarts.
- **The pipeline builds the API from its main branch** and runs the tests in Docker.

## Limits
- Concurrent booking requests, load and security are not tested.
- Pushes to the API repository do not trigger this workflow. Run it manually, or add a trigger in that repository.
