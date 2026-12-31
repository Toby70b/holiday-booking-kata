---
pm-task: true
projectId: "t35lw0udmy8n15v5"
parentId:
id: "abje3bt3my8n15v4"
title: "HH-0003 Refuse amendments that are not allowed"
type: "task"
status: "todo"
priority: "high"
start: "2026-12-29"
due: ""
progress: 0
assignees: []
tags: ["amendments", "red-line"]
subtaskIds: []
dependencies: ["v4svkr29my8n15v4", "wb8dw0pamy8n15v5"]
createdAt: "2026-12-29T11:43:44.000Z"
updatedAt: "2026-12-31T14:48:30.000Z"
---

The red lines from the MVP meeting. Agents see whether a booking is amendable, and why not, as soon as they open it. The dates are checked once they are known. Needs the endpoint for that check designing.

**Done when:**
- Nothing is sent to Roomvista for a booking that is not amendable.
- Anything that would move money is refused.
- A booking can be amended up to the day before check-in, and not after. The new check-in date must be in the future.
- Each refusal gives a reason an agent can act on.

**Needs first:** [[hh-0001-amend-a-roomvista-booking-end-to-end|HH-0001 Amend a Roomvista booking end to end]], [[hh-0008-on-request-roomvista-bookings-are-saved-as-confirmed|HH-0008 On-request Roomvista bookings are saved as confirmed]]

Project: [[Holiday Booking Kata|Holiday Booking Kata]]
