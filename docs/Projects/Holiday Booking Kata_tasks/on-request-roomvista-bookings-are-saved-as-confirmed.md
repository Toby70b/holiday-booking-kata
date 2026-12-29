---
pm-task: true
projectId: "t35lw0udmy8n15v5"
parentId:
id: "wb8dw0pamy8n15v5"
title: "On-request Roomvista bookings are saved as confirmed"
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
updatedAt: "2026-12-29T11:43:44.000Z"
---

When Roomvista answer a new booking with ON_REQUEST, `BookingService` ignores the result and saves CONFIRMED. The customer is told it is confirmed, points are awarded, and it never reaches the ops pending list. It also makes the "confirmed bookings only" rule for amendments unreliable.

Pinned by `roomvista_on_request_reservation_is_shown_as_confirmed` in `HotelBookingTest`.

**Done when:**
- An on-request booking is not shown as confirmed until the hotel accepts it.

Project: [[Holiday Booking Kata|Holiday Booking Kata]]

## Subtasks
- [ ] [[agree-the-intended-on-request-behaviour|Agree the intended on-request behaviour]]
- [ ] [[save-on-request-bookings-as-pending|Save on-request bookings as pending]]
- [ ] [[award-points-when-res-ops-confirm-by-hand|Award points when Res Ops confirm by hand]]
- [ ] [[correct-the-existing-on-request-bookings|Correct the existing on-request bookings]]
