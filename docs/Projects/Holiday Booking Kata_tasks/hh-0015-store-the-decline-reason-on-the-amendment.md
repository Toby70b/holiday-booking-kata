---
pm-task: true
projectId: "t35lw0udmy8n15v5"
parentId:
id: "xubw2lvjulwlm0ev"
title: "HH-0015 Store the decline reason on the amendment"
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

Declining an amendment takes a reason, but the reason is only logged. The amendments API returns `decline_reason`, so the amendment needs to keep it.

**Done when:**
- A declined amendment has the reason it was declined.
- An amendment that has not been declined has no decline reason.

**Needs first:** [[hh-0002-booking-and-amendment-domain-rules|HH-0002 Booking and Amendment domain rules]]

Project: [[Holiday Booking Kata|Holiday Booking Kata]]