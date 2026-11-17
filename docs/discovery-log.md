# Discovery log

My drafts, the evidence behind them, and how they changed.

---

## 2026-11-17: The date-change request

**Source:** Donna (Customer Care Team Leader), on how date changes work today.

### What I heard
- No way to change dates. Agents cancel the booking, then make a new one on the customer's behalf.
- The cancel is treated as the customer walking away: cancellation terms apply, earned points are removed, the
  promo code is marked as used.
- The new booking gets a new reference (doesn't match the customer's confirmation), the promo code won't apply
  again, and its history starts from scratch.
- Agents then repair it by hand: goodwill codes, goodwill points, or asking Finance for a goodwill refund, all
  written up in case notes.
- A linked car stays on the old booking.
- Spanish hotels: the rebooked stay sits "pending" rather than confirming; Gareth's team are unhappy about how
  Care handle these. Customers have rung back with no hotel.
- About 20 minutes a call, dozens of calls a week.

### My initial analysis
- Changing a booking's dates is a common business operation the code doesn't support or model at all.
- The workaround (cancel, then rebook) causes lost promo codes, cancellation fees, cars not carrying over, and
  manual work for Finance.
- Large operational burden across several teams.
- Something specific to the Spanish hotels; need to speak to Gareth. Possibly needs modelling separately.
- Need the business rules before starting development.

### Discussed
- Things in the interview not yet in the analysis: the reference changing, and history being lost.
- Assumptions to test rather than take as given: whether the car *should* move with the hotel; whether a date
  change should ever cost the customer anything.
- "Booking" is Donna's word for everything under the reference, including a car. Check whether others mean the
  same.
- Interview plan per concern: money, points, promo codes, suppliers.

### Open questions
- (to fill in as interviews go on)

---

## 2026-11-17: Interview plan for the date change

### Concerns and my guess at owners
| Concern | Who I think owns it |
|---|---|
| Money (refunds, goodwill) | Martin (Finance) |
| Points | Ellie (Loyalty) |
| Promo codes | Sophie (Partnerships), assumed |
| Suppliers | Gareth (Res Ops) and/or Sophie (Partnerships), depending on what "partners" covers |
| Linked car | Priya, Gareth or Sophie |
| Booking reference and history | Donna and/or Gareth |
| Case management | Donna and/or Gareth |

### Discussed
- Promo codes: Partnerships may have a view, but check who creates and runs the codes.
- Suppliers: two people, day-to-day dealings vs contracts; likely both.
- Case management: part of the date change, or a separate request? Watch the scope.
- Still to decide: the order of interviews.

### Order
- My reasoning: start with external concerns, since a supplier integration could make the change hard or
  impossible: hotels, car hire, and possibly promo codes (the easiest of the three).
- Discussed: promo codes are internal rules, unless a contract restricts them, so they come later. Is the car in
  scope for the first slice, or a follow-on? Hotels first.
- Plan: Gareth first (what each hotel supplier can do, and the Spanish hotels), then Sophie (what the contracts
  allow).

---

## 2026-11-17: Gareth (Reservations Operations Manager)

### What I heard
- Roomvista: confirms almost instantly; "the odd small property" comes back **on request** (hotel must accept,
  usually within a couple of days; Res Ops chase). Roomvista can **amend** a reservation (new arrival, new
  nights); we've never used it.
- StayLink: can't amend; a change has to be a new reservation. Answers arrive later (minutes to hours).
  Care cancel first, then rebook; if StayLink says no, the customer loses the room and the rate. Res Ops'
  process: request the new dates, wait for confirmation, **only then** cancel the original. "Never cancel first."
- StayLink messages: sometimes duplicated, sometimes out of order, sometimes never arrive (spreadsheet of stuck
  pending bookings).
- "Confirmed" = the supplier has given a conf number. On request and pending are not confirmed.
- Car hire: separate contract (DriveAway) and separate per the T&Cs; must never move automatically. Reasons: car
  dates often differ from hotel dates; price/availability may change; no refund within 48 hours of pick-up; the
  hotel change may not go through (StayLink). Fine to ask the customer. "A trip is something the customer has in
  their head; we've got two contracts with two companies."
- Contract questions → Sophie.

### My analysis
- The supplier is the differentiating factor, not the country.
- Roomvista: ideal; it has an amend API we don't use and replies almost instantly; there's a manual chasing
  process in some cases (I said roughly 10%).
- StayLink: cancel and rebook; we can't influence their system so we have to work with it. Care and Res Ops
  rebook differently, and Care's way can leave the customer with nothing. Need one process; assume the business
  prefers Res Ops' process.
- Car shouldn't carry over automatically; assuming Gareth decides this given his role.
- How the customer sees it (e.g. prompting them to change the car) is secondary for now.

### Discussed
- "Roughly 10%" was Gareth's "nine times out of ten": anecdotal; Res Ops could give the real figure. And if we
  amend via Roomvista, can *that* come back on request too?
- Roomvista amend: Gareth says it's possible; does the contract allow it (Sophie)?
- StayLink is "rebook, then cancel" in Res Ops' process. The order is the point.
- The unreliable StayLink messages matter more now, because Res Ops' process waits on a confirmation.
- Language: Gareth says "reservation", Donna says "booking". If StayLink needs a new reservation, does the
  customer get a new booking reference?
- Assumptions to check: that the business prefers Res Ops' process; that Gareth decides the car question (the
  T&Cs agree with him; others may not).

---

## 2026-11-17: Gareth on StayLink messages

### What I heard
- We send a request (hotel, dates, guests, lead name, **our booking reference**, which StayLink call the "client
  reference"). They reply at once with "got it" and a request number. Not a yes: the booking is **pending**.
- Later, a message on the queue, carrying our reference, their reference, a time and (for cancellations) a
  reason:
  - BOOKING_CONFIRMED: confirmed.
  - BOOKING_REJECTED: customer gets money, promo code and points back, "as if it never happened".
  - BOOKING_CANCELLED, two meanings: reason CUSTOMER_REQUEST = acknowledging *our* cancel request (not a new
    cancellation; treating it as one refunds twice; Gareth's theory for Martin's double refunds). Other reasons
    (overbooked, property closed, rate error) = StayLink cancelled on us: customer gets everything back
    regardless of dates or rate; Care should see StayLink cancelled, and currently can't.
- Duplicates (~1 in 200, more during StayLink's maintenance) and out-of-order messages (a cancellation has
  arrived before a confirmation).
- No message: each morning Res Ops check StayLink bookings pending for more than ~4 hours, ask StayLink, then
  confirm or fail by hand in the ops screen and log it. Manually confirmed bookings don't earn points (Ellie
  complains). Lost cancellation acknowledgements aren't chased.
- Each booking has two numbers: ours (HH…, the customer's) and the supplier's. Res Ops' manual StayLink rebook
  uses the HH reference plus "-2". Unknown whether StayLink accepts two live requests with the same reference;
  ask StayLink (via Sophie).

### My analysis
- The system creates a booking with StayLink; two ids (our client ref and StayLink's ref). Responses are slow,
  so they're processed asynchronously from a queue.
- Confirmed: proceed (e.g. cancel the old booking in a date change; not discussed yet). Rejected: customer
  refunded, which implies we take everything from them at submission. Cancelled: our cancellation confirmed, or
  they cancelled on us; Care need to know who cancelled.
- Messages may be duplicated or out of order; need to understand the payload to deal with it.
- Existing bug: double refunds on StayLink cancellations. Possibly higher priority; ask Martin about impact.
- StayLink also has a manual extranet process.
- Booking vs reservation: hopefully the same thing in different bounded contexts.
- Need a decision-maker for conflicts. First: why do two teams cancel and rebook, and why differently?

### Discussed
- Who sends the request: the system sends it for **every** StayLink booking, not just agents' rebookings.
- A third identifier: the request number in the immediate "got it".
- Telling the two kinds of cancellation apart: Gareth said the message carries a **reason**.
- Double refunds: Gareth's theory is our own cancellation being refunded, then refunded again when StayLink's
  CUSTOMER_REQUEST acknowledgement arrives; not StayLink cancelling on us twice. Duplicates could add to it. It's
  his theory: check with Martin, and with the code/tests.
- Booking vs reservation: a hypothesis, not a finding yet. Test: during a StayLink date change done Gareth's way,
  how many reservations exist under the customer's one booking reference? And for Donna, is the car part of the
  booking?

---

## 2026-11-17: Why two teams do date changes (Gareth, then Donna)

### What I heard
- Gareth: changes were Res Ops' until 2021. As volumes grew, Care took over customer-facing changes so customers
  weren't passed around. Care only have the system's cancel and book buttons; Res Ops have supplier extranet
  logins and know to wait for the yes. Nothing written down; an informal "send StayLink ones to us" rule isn't
  followed at busy times. He'd send all StayLink changes to Res Ops; concedes Donna has a point.
- Both report to Claire Harbour (MD); no head of operations. Claire tends to say "sort it out between
  yourselves", so it stays unresolved.
- Donna: Res Ops are 4 people, 9:00–17:30 weekdays; Care are 12, 8:00–20:00 weekdays plus Saturdays. Many change
  calls are evenings/Saturdays; a handover means a next-day callback.
- Donna: booking first means the customer is charged for both until the old one is cancelled, and the promo code
  and points are stuck on the old booking. Cancelling first frees everything up. "Our screens can't hold a change
  open... There's no 'in progress' for a date change."
- Donna wants the system to do it properly, whoever is on the phone. Raised the split with Claire; told to work
  it out with Gareth.

### My analysis
- At some point it was decided changes should be handled for the customer straight away. Res Ops (smaller, shorter
  hours) didn't have the capacity.
- Donna's reason for cancelling first is valid: customers don't want to be charged twice. Assuming a StayLink
  limitation prevents anything clever, but that needs questioning.
- Question for Claire or Martin: which is worse, charging twice or losing the booking? Possibly a process change,
  e.g. HH absorbing the cost of the second booking while waiting. Complex; needs more thought.
- Some customer wait is unavoidable with StayLink.
- Care can't see the progress of a StayLink reservation; relevant while they're on the phone.

### Discussed
- Donna's point was "handled by whoever answers the call", not necessarily "completed instantly".
- Separate the supplier's constraints (StayLink can't amend; answers later) from our system's (charging, promo
  code and points tied to the old booking). Charging twice comes from *our* system treating a change as a second
  booking, not from StayLink.
- Reread: "There's no 'in progress' for a date change." If a change were a thing of its own rather than two
  bookings, where would the money, code and points sit while waiting for StayLink?
- Charged twice vs losing the booking may be a false choice; test it before taking it to Martin.
- Does the customer have to wait on the phone, or only the change? New StayLink bookings are already "pending"
  without the customer waiting.
- Claire isn't available to interview; Martin is, for the money side.

### Where I've landed (for now)
- **Requirement:** Care can start a StayLink date change while on the phone, at any hour, and see that it's being
  handled, rather than waiting for Res Ops (most requests come in outside Res Ops' hours).
- If our system charges the customer twice, we should probably stop doing that.
- Next: ask Martin about the financial risk of each approach (book then cancel vs cancel then book). Claire would
  likely decide, given enough detail on the options.
- Discussed: when the options go to Martin, don't limit them to the two existing workarounds; include whatever
  the model suggests once a change is treated as something in its own right.
- StayLink only supports cancel and rebook, so at some point HH or the customer holds financial risk. Leaning
  towards HH; complex, parked for now.
- Discussed: two different flows of money. What the **customer** pays us, and what **StayLink** charges us. Two
  reservations existing at StayLink for a while doesn't mean the customer is charged twice. Questions for Sophie:
  does StayLink charge us for a reservation we cancel within minutes or hours, and do their cancellation terms
  depend on how close the stay is?
