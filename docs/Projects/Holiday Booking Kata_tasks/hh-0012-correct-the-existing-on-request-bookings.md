---
pm-task: true
projectId: "t35lw0udmy8n15v5"
parentId: "wb8dw0pamy8n15v5"
id: "q3boyo5qmy8n15v5"
title: "HH-0012 Correct the existing on-request bookings"
type: "subtask"
status: "todo"
priority: "medium"
start: "2026-12-29"
due: ""
progress: 0
assignees: []
tags: ["bug", "legacy"]
subtaskIds: []
dependencies: ["8t6c7gg7my8n15v5", "av0w85stmy8n15v5"]
createdAt: "2026-12-29T11:43:44.000Z"
updatedAt: "2026-12-29T11:56:38.000Z"
---

Bookings already saved as CONFIRMED with a provisional RVOR reference and a future check-in. Res Ops check them with Roomvista first.

**Done when:**
- No future booking is CONFIRMED with an RVOR reference.
- No points are awarded twice.

**Needs first:** [[hh-0010-save-on-request-bookings-as-pending|HH-0010 Save on-request bookings as pending]], [[hh-0011-award-points-when-res-ops-confirm-by-hand|HH-0011 Award points when Res Ops confirm by hand]]

Parent: [[hh-0008-on-request-roomvista-bookings-are-saved-as-confirmed|HH-0008 On-request Roomvista bookings are saved as confirmed]]
