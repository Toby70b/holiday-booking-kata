---
pm-task: true
projectId: "t35lw0udmy8n15v5"
parentId:
id: "izqc6wjsy1qq3zv3"
title: "HH-0014 Refuse amendments to unchanged dates"
type: "task"
status: "todo"
priority: "medium"
start: "2026-12-31"
due: ""
progress: 0
assignees: []
tags: ["amendments"]
subtaskIds: []
dependencies: ["qmrw4evomy8n15v4"]
createdAt: "2026-12-31T14:48:30.000Z"
updatedAt: "2026-12-31T14:48:30.000Z"
---

Amending a booking to the dates it already has is most likely an agent's mistake, and Roomvista refuse it anyway (422 NOTHING_TO_AMEND).

**Done when:**
- An amendment to the booking's current dates is refused, with its own reason.
- Nothing is sent to Roomvista.
- The other tests amend to different dates, so each one fails only for the reason in its name.

**Optional question for Donna:** would an agent ever do this on purpose, e.g. to get a confirmation resent?

**Needs first:** [[hh-0002-booking-and-amendment-domain-rules|HH-0002 Booking and Amendment domain rules]]

Project: [[Holiday Booking Kata|Holiday Booking Kata]]