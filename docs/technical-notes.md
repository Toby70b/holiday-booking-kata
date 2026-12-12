# Technical notes

Technical decisions made so far, and technical work to revisit in later stories. Business findings live in
`discovery-log.md`; the API draft is in `api/amendments-api.yaml`.

---

## Decisions so far

| Decision | Notes |
| --- | --- |
| New endpoints are versioned in the path (`/api/v1/...`) | Existing endpoints stay unversioned under `/api/...` until revisited. No versioned booking resource exists yet. |
| Resource-based endpoints, not action endpoints | Avoids action endpoints multiplying. |
| One resource schema per entity for requests and responses, with `readOnly` server-set fields | readOnly fields sent by a client are ignored. Check code generators/validators handle required + readOnly correctly. |
| New endpoints return RFC 9457 Problem Details (`application/problem+json`) | Extension members: `code` (machine-readable reason) and `errors` (one entry per failed field, with a JSON Pointer) so a UI can show every 400 validation error at once. 400 = malformed request; 422 = valid but not allowed. Legacy endpoints keep their format. |
| Idempotent creates replay the original response | Same status (201) and body, plus `Idempotent-Replayed: true`; 409 while in progress; 422 for a reused key with a different request; 400 if the key is missing. |
| Creates return a `Location` header | Points at the new resource; `GET /api/v1/amendments/{id}` still to be added. |
| New resources carry a read-only `created_at`; no `updated_at` | What changed is answered by the history entries, not a bare timestamp. Revisit if a resource needs one for sorting, sync or optimistic concurrency. |
| New versioned endpoints use lower_snake_case field names | Existing endpoints use camelCase; the two styles coexist until the old ones are revisited. Configure the JSON mapper per API (not globally) so legacy responses don't change. |
| Amendments are created under the booking: `POST /api/v1/bookings/{bookingReference}/amendments` | Identified by the booking reference customers quote (HH…). |
| Request carries new check-in and check-out dates | Industry norm; nights are derived. Converted to arrival + nights only in the Roomvista adapter. The pilot refuses a change in length. |
| Requester (agent/customer, name, team) is sent by the caller for now | Temporary for the kata; to come from the authenticated caller (e.g. a JWT) later. |
| Resolving an on-request amendment will be a PATCH of its status | Only CONFIRMED / DECLINED (+ reason code and optional note) from the caller; who and when set by the server; only from ON_REQUEST. The adapter maps the PATCH to the matching use case. |
| Amendment is recorded as REQUESTED before calling Roomvista | Second transaction updates the amendment, adds a history entry and changes the booking's dates together. |
| History entries are appended, never updated | One entry per state change (and anything notable, e.g. flagged for review). |
| Money check after Roomvista answers is a safety net, not a guard | The real guard is validation before calling. An unexpected charge leaves the amendment CONFIRMED and is flagged: same-day email to Partnerships, listed for Finance's invoice reconciliation. |
| Outcome unknown is shown as unconfirmed, never as failed | The booking keeps its original dates until the outcome is resolved with Roomvista. |

| Amendment status is explicit; "not finished yet" is its own status | Internally REQUESTED; external name REQUESTED or IN_PROGRESS still to settle (not "pending", which already has two business meanings). Never inferred from missing fields such as the supplier reference. |
| An amendment that stalls is still shown | Hiding it leads the agent (or later the customer) to try again. A new attempt has a new idempotency key, so it's caught by the "open amendment exists" check instead, and refused with a clear reason. Website wording for this case to be designed with Product/UX later. |

---

## To revisit: amendments with an unknown outcome (before the pilot goes live)

**When:** after the happy-path stories (Roomvista confirms, puts on request, or declines).

**Separate two kinds of failure:**
- **Definitely not applied** (failed before sending; RV gave a definite refusal): safe to record DECLINED with a
  system reason.
- **Ambiguous** (timeout; connection dropped after sending; RV said yes but our save failed): never record
  DECLINED; RV may have moved the reservation (RAID risk 1).

**Tools already available:** retry with the same RV `Idempotency-Key` (safe: RV return the original answer);
`GET /reservations/{confirmationNumber}` to see what actually happened.

**For genuine leftovers:** keep the amendment REQUESTED (shown as "being checked"); either an internal task that
re-checks RV, or a way for Res Ops to restart the amendment so it re-contacts RV. Response to the caller: 202 or
201 with REQUESTED; never anything an agent could read as "failed".

**Watch:** a stuck amendment still affects the customer: it blocks new amendments (open-amendment check) and RV
may have moved their stay. Amendments allowed up to the day before check-in make resolution time-critical.

**Stakeholders:** Gareth (do Res Ops pick these up from the same list?), Donna (what agents tell the customer).
Draft diagram 5 before the discussion.

---

## To revisit: generic HTTP idempotency layer (later story)

**Why:** amendment creation needs idempotency now, and booking creation (`POST /api/bookings`) will need the same
once bookings are revisited. Build it once, reusable, rather than per endpoint.

**Shape:**
- A self-contained component in the HTTP (inbound adapter) layer: an `idempotency_keys` table, a filter or
  interceptor, and an opt-in marker on controller methods (e.g. `@Idempotent`). Knows nothing about amendments.
- Table: key, scope (client + method + path), request fingerprint (hash of method, path, normalised body), state
  (IN_PROGRESS / COMPLETED), stored response (status, headers, body), created/expiry times. Unique constraint on
  key + scope.
- Claim the key in its own short transaction before the controller runs; store the response as COMPLETED after.
- A clean-up job removes expired keys.

**Rules (to add to API conventions):**
- `400` if the key is missing on an endpoint that requires it.
- Same key, same request: replay the stored response exactly (same status code), with `Idempotent-Replayed: true`.
- Same key, different request: `422`.
- Same key while the first is still in progress: `409`.
- Requests rejected before processing (malformed body) are not stored, so the client can fix and retry.
- Retention: at least 24 hours, documented.

**Keep the domain backstop:** the amendment still stores its key with a unique constraint (per booking), and
REQUESTED is the business view of "in progress". This guarantees one amendment per request even if the HTTP layer
is bypassed (e.g. a scheduled job calling the use case directly) and drives the outcome-unknown recovery.

**To decide when building it:**
- Crash recovery is split: a stuck IN_PROGRESS key in the layer vs a REQUESTED amendment. Decide how stuck keys
  expire, so a retry after a crash gets a sensible answer (ideally the amendment's real state once recovered)
  rather than `409` forever.
- It covers HTTP only. The StayLink queue listener needs its own deduplication on message identity (a separate
  design problem for the StayLink slice).

**Until then:** the create endpoint relies on the domain-level key on the amendment row, with the same external
rules as above.

**Spec:** the create endpoint's responses already follow these rules.
