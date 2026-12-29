---
pm-task: true
projectId: "t35lw0udmy8n15v5"
parentId:
id: "wb8dw0pamy8n15v5"
title: "HH-0008 On-request Roomvista bookings are saved as confirmed"
type: "task"
status: "todo"
priority: "high"
start: "2026-12-29"
due: ""
progress: 0
assignees: []
tags: ["bug", "legacy"]
subtaskIds: ["b6x79puzmy8n15v5", "8t6c7gg7my8n15v5", "av0w85stmy8n15v5", "q3boyo5qmy8n15v5"]
dependencies: []
createdAt: "2026-12-29T11:43:44.000Z"
updatedAt: "2026-12-29T11:56:38.000Z"
---

When Roomvista answer a new booking with ON_REQUEST, `BookingService` ignores the result and saves CONFIRMED. The customer is told it is confirmed, points are awarded, and it never reaches the ops pending list. It also makes the "confirmed bookings only" rule for amendments unreliable.

Pinned by `roomvista_on_request_reservation_is_shown_as_confirmed` in `HotelBookingTest`.

**Done when:**
- An on-request booking is not shown as confirmed until the hotel accepts it.

Project: [[Holiday Booking Kata|Holiday Booking Kata]]

## Subtasks
- [ ] [[hh-0009-agree-the-intended-on-request-behaviour|HH-0009 Agree the intended on-request behaviour]]
- [ ] [[hh-0010-save-on-request-bookings-as-pending|HH-0010 Save on-request bookings as pending]]
- [ ] [[hh-0011-award-points-when-res-ops-confirm-by-hand|HH-0011 Award points when Res Ops confirm by hand]]
- [ ] [[hh-0012-correct-the-existing-on-request-bookings|HH-0012 Correct the existing on-request bookings]]
