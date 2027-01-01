---
pm-task: true
projectId: "t35lw0udmy8n15v5"
parentId:
id: "qmrw4evomy8n15v4"
title: "HH-0002 Booking and Amendment domain rules"
type: "task"
status: "in-progress"
priority: "high"
start: "2026-12-29"
due: ""
progress: 0
assignees: []
tags: ["amendments"]
subtaskIds: []
dependencies: []
createdAt: "2026-12-29T11:43:44.000Z"
updatedAt: "2027-01-01T12:33:27.815Z"
timeLogs:
  - date: "2026-12-29"
    hours: 1.5
    note: ""
  - date: "2026-12-30"
    hours: 1.5
    note: ""
  - date: "2026-12-31"
    hours: 2
    note: ""
  - date: "2027-01-01"
    hours: 1.5
    note: ""
---

The new `Booking` and `Amendment` in plain Java, written test first. No Spring, database or supplier.

**Done when:**
- Only a confirmed booking can be amended.
- In the MVP, the new dates keep the same number of nights.
- A booking has at most one open amendment.
- Only the transitions in the state diagram are possible.
- Confirming changes the booking's dates; declining leaves them alone.

Project: [[Holiday Booking Kata|Holiday Booking Kata]]