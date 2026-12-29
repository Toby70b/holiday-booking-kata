---
pm-task: true
projectId: "t35lw0udmy8n15v5"
parentId:
id: "v4svkr29my8n15v4"
title: "HH-0001 Amend a Roomvista booking end to end"
type: "task"
status: "todo"
priority: "high"
start: "2026-12-29"
due: ""
progress: 0
assignees: []
tags: ["amendments", "walking-skeleton"]
subtaskIds: []
dependencies: ["qmrw4evomy8n15v4"]
createdAt: "2026-12-29T11:43:44.000Z"
updatedAt: "2026-12-29T11:56:38.000Z"
---

Walking skeleton: `POST /api/v1/bookings/{booking_reference}/amendments`, through the use case and database, to Roomvista (WireMock). Happy path only: Roomvista confirm straight away.

**Not releasable on its own:** it needs the refusals and the other outcomes first.

**Done when:**
- The amendment is recorded as REQUESTED before Roomvista are called.
- Confirming the amendment and changing the booking's dates are saved together.
- A black-box test covers it, and the characterisation tests still pass.

**Needs first:** [[hh-0002-booking-and-amendment-domain-rules|HH-0002 Booking and Amendment domain rules]]

Project: [[Holiday Booking Kata|Holiday Booking Kata]]