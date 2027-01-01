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

---

## 2026-11-17: Martin (Finance Manager)

### My notes (summarised)
- Finance don't see a date change: they see a cancellation (refund event) then a new sale.
- Daily refund report; Finance pay refunds by hand and mark them paid. (Is the report automated? Check the code.)
- Customer cancellation terms (hotels), calendar days to check-in: 14+ full; 3–13 half (rounding? check); under 3
  nothing. NRF: never refunded but can still be cancelled (ask Sophie what NRF is commercially).
- Refunds are on the cash paid only. Points cover at most half the price after any promo code.
- Car hire: free cancellation up to 48 hours (2 calendar days) before pick-up; DriveAway's terms passed on.
- Supplier cancels on us: always a full refund.
- On cancellation: earned points removed; spent points returned in full (disputed); promo code stays used
  (Priya's rule).
- "Cancellable": Martin = they'd get money back; Donna = Care can still cancel.
- Date changes create goodwill refunds requested by email, not on the report, weakly linked to the booking.
- Takings count a change's new sale as new money and its refund separately, so the figures look worse than they are.
- Double refunds: contained by a manual check (an hour a day); a missed one is money lost.
- Martin's position on changes: £20 fee, max two changes, only allowed 14+ days before the original check-in.
  Fallback if Donna's 3 days wins: no refund of a lower price unless changed 14+ days before the original
  check-in. Has heard Ellie wants the fee waived for members and Priya wants no fee.
- Roomvista's own deadline: free before it (usually 7 days, some properties 3), full cost charged after. Our
  terms and theirs don't line up: sometimes we gain, sometimes we lose. A late cancel-and-rebook can mean paying
  Roomvista twice. Unknown whether an amendment counts as a cancellation (ask Sophie).

### Discussed
- Corrections:
  - The points disagreement is Martin vs **Ellie**, not Sophie.
  - Ellie wants the **change** fee waived for members, not cancellation fees.
  - Martin's rule allows changes only 14+ days **before** the original check-in, i.e. none inside 14 days.
  - Goodwill refunds: the problem is tracing them back to the booking (audit), not paying them.
  - Roomvista: it's **us** cancelling late with Roomvista; they cancel and charge the full stay.
- Missed:
  - Returned points are a **liability**: they cost Finance even though they're not on the refund report.
  - The change fee is never refunded, even if the customer later cancels.
- Suggestion: split notes into (a) today's rules, (b) problems with today, (c) **positions** on the new feature,
  which are contested and need a decision, not implementing as given.
- Language: Martin's unit is the **transaction** (sale, refund event). How would a date change look in his terms
  if it were one thing rather than two?

### Revision: notes reorganised
- Reorganised into today's rules / problems with today / positions on the new feature. Moved the points
  disagreement into problems; added Martin's "never refunded" to the fee position; noted Ellie's reasons as
  unclear (ask her).
- Still to tidy: duplicated block in today's rules; takings listed twice; the 14-day wording ("before", not
  "outside"); goodwill = hard to trace, not hard to pay; Roomvista charge is for *our* late cancellation; add the
  points liability.
- Suggested a fourth pile: **words** (e.g. "cancellable"), since that's a language difference, not a rule.

### Glossary: "cancellable" (first entry)
- Martin: cancelling would refund at least some of the customer's money or points.
- Donna: Customer Care can still cancel the booking.
- Discussed: Martin's own words were "any money at all"; including points is my reading of his liability point,
  so confirm. Donna's definition so far is second-hand (from Martin); ask her. Others (Gareth, Sophie, Priya)
  may have their own meaning. Suggested recording the source for each definition.
- Donna (asked directly): the customer can still cancel it, true right up until the stay starts (car: until
  pick-up). Whether money comes back is a separate question. Care press the button, but it's the customer's
  decision; customers can also cancel on the website.

---

## 2026-11-17: Sophie (Partnerships Manager)

### My notes (summarised)
- Partnerships: two people; negotiate contracts, rates and cancellation terms with partners.
- Today's rules:
  - Customer-facing terms are set by Product and Claire, not Sophie; she has raised the mismatch.
  - Roomvista: all flex. Free cancellation up to the deadline (7 days before arrival, 3 for some properties),
    full stay charged after. Amendments (new arrival date / number of nights): free before the deadline; after
    it, charged only for nights dropped.
  - StayLink: FLEX (free up to 7 days before arrival, full charge after) and NRF (cheaper, charged in full,
    non-refundable, can't be changed). No amendments, contractually or technically.
  - DriveAway: our terms copy theirs. They can amend a rental (dates or "station", our "depot").
- Problems with today:
  - No reporting: can't tell StayLink's cancellations from the customer's, so can't hold them to contract. The
    reason is on StayLink's message, so the data should be obtainable.
  - StayLink messages unreliable (as Gareth said).
  - Roomvista amendment clause unused.
  - DriveAway: thin margins, no promo codes allowed; unclear whether that's enforced; Sophie needs visibility.
  - Doesn't like points being spent on car hire.
  - Mostly wants better reporting on partners; later.

### Discussed
- NRF is charged in full **when StayLink confirm it**, not when we send the request. Matters while it's pending.
- Roomvista amendment clause: Sophie did say "clauses we're paying for and not using" (my earlier correction was
  wrong). The cost she described is that not using it makes us pay for cancel-and-rebook. Whether the clause
  itself has a price (a fee, or traded off in the rates) is unclear; ask her if it matters.
- Missed: car hire doesn't earn points (agreed with Ellie). Both car hire rules can be checked against the
  code/tests yourself.
- Points on car hire: Sophie's reason is **margin**, not liability (Martin's word). Watch whose vocabulary you
  write in.
- StayLink's reason is on the message, but does our system *keep* it? Check before assuming the report is easy.
- Missed, and directly relevant to the feature: date changes count as cancellations, which weakens Sophie in
  partner reviews; she wants the number of StayLink date changes for the April renewal.
- Her positions on the feature (third pile): NRF can't be changed (contractual hard line); wants change numbers.
- Words pile: partner/provider, rate plan, flex, NRF/"saver", station/depot.

---

## 2026-11-17: Ellie (Loyalty & CRM Manager)

### My notes (summarised)
- Two people; Harbour Rewards (launched 2023); CRM: welcome emails, monthly statements, campaigns with Priya.
- Today's rules: join with email, separate from an account (not every customer is a member; may be hard to track);
  earn 1 point per £1 actually paid on hotels (not car hire); burn 100 points = £1; balance and statement.
- Handles member queries from Care ("where are my points?", "why's my balance gone down?").
- Why spent points come back in full: a launch promise (trust); losing points is a double penalty, points feel
  different from money; data suggests Martin's gaming fear is unjustified; may change her mind if shown data.
- Problems: defending the scheme to Martin and Priya; a date change is four entries and the last appears only on
  confirmation; manual confirmation by Res Ops awards no points (frequent complaint).
- Positions on the feature: spent points stay spent; earned points worked out once after the change; car hire
  earns nothing; no fee for members.
- Also: tiers (wishlist); points should be pending until after the stay (gap).

### Discussed
- **15% correction:** Ellie said the average booking that *uses* points covers about 15% of the **price** with
  them; not that 15% of bookings use points. What she admits not knowing is whether points-heavy bookings are
  cancelled more often.
- The four entries are on the member's **points statement**, not the booking. Also the agent has to *remember*
  to re-spend the points on the new booking.
- Earned points after a change: recalculated on the total paid, so they go up if she pays more, down if she gets
  money back.
- "Pending until after the stay" is a gap in **today's** scheme (pile b), not a position on the date change.
  Tiers are a wishlist, unrelated to the feature.
- Priya: Ellie's remark was half a joke; record it as "Ellie feels she defends the scheme to Priya", and hear
  Priya's side.
- Cross-interview links: manual confirmation without points = Gareth's stuck-StayLink spreadsheet. The
  Martin/Ellie points dispute could be settled with data neither has looked at.
- Next: Priya (promo codes, website cancel button, "trip"), then a first [COACH] draft of the date change.
- Pending-points gap, my wording: "points are awarded before the stay is complete, allowing a customer to cancel
  and receive points, costing the business." Discussed: cancelling *takes back* earned points; the risk is
  points **spent elsewhere before** the cancellation, which can't be taken back as points. What happens to the
  balance then (negative? clawed back?) is unknown: check the code, and ask Ellie what should happen.

---

## 2026-11-18: Priya (Head of Product & Ecommerce)

### My notes (summarised)
- Three people; owns the website journey, conversion (fewer steps), campaigns with promo codes ("voucher codes"
  in marketing emails; Product create them and set the rules: discount, minimum spend, uses), customer-facing
  terms (signed off with Claire), "My bookings", checkout.
- Every call to Care is a failure of the website; customers should be able to change dates themselves.
- Problem: hotel + car in one checkout is a "trip" to the customer; the old 2022 car hire page is still live, so
  there are two ways to book a car.
- Positions on the feature:
  - "Change dates" on My bookings; before committing, show the new price, the difference, that the promo code
    still applies, anything else that changes.
  - Promo codes: percentage re-applied to the new price even if the campaign has ended; fixed amount kept;
    minimum spend not re-checked. Disagrees with Martin (keep the original discount in pounds).
  - No fee: customers would call for a free change instead. Needs interrogating.
  - Don't cancel before the new dates are confirmed.
  - Prompt the customer about changing the car too.
  - Fine for Care to get it first, then the website.

### Discussed
- It's the **change** fee, not a cancellation fee. Her argument assumes a phone change is free; would Martin's
  fee apply to Care-made changes too? Ask.
- Today's rules are in there; move them: what a promo code consists of; customer terms set by Product with Claire.
- Missed requirement: "build it so the website can use it too, without starting again". One capability, two
  ways in (Care now, website later).
- The "show before commit" preview implies a change can be **priced before it's made**.
- Agreements across interviews: Priya and Gareth both want the original kept until the new dates are confirmed
  (Donna's team cancel first only because of the system). Priya and Gareth both accept *asking* about the car;
  only moving it automatically is contested.
- Spanish hotels: customer sees "we're confirming your new dates; your current booking is safe", then an email
  either way.
- Words pile: trip, promo vs voucher code, "My bookings". Ask Priya what "booking" means to her.
- Summarise in your own words rather than quotes; it forces interpretation, which is where gaps show.
- My response: I had the rollout order (Care first, then customers). Discussed: that's the *order*; "without
  starting again" is a separate constraint on *how* it's built (one capability, reused).
- My response: technically we don't have to cancel first; Donna's concern is the customer being charged twice.
  Discussed: also the promo code and points being stuck on the old booking. Keeping the original until
  confirmed means the system needs somewhere for the money, code and points to wait ("no in progress" today).
- Priya on StayLink: the customer has **one booking**; charging twice, cancelling first, or losing the code or
  points are all unacceptable. "Your current booking is safe until then"; pay or receive only the difference;
  code and points stay on the booking. Two reservations at StayLink for a while is fine, as long as the customer
  doesn't see it or pay for it.
- My core tenet: a date change must have minimal impact on the customer: no risk of losing their current dates,
  no double charge. Keep Leah involved in customer-facing wording. Follow up with Martin (when money goes back)
  and Ellie (points).
- Discussed: the tenet is Priya's and mine so far, and it conflicts with contested positions: Martin's fee and
  "no refund of the difference inside 14 days" both leave the customer worse off. Treat it as a principle that
  needs sign-off, not a given. Martin and Ellie have given positions already; the follow-up is reconciling them.
- All six stakeholders now interviewed.

---

## 2026-11-22: Follow-ups on promo codes and points

### What I heard
- Priya: promo code validity is about the **booking date** (made between start and end, inclusive); travel dates
  don't matter. Moving the stay doesn't make a code invalid.
- Ellie, dearer change: **offer** to spend more points on the difference (never automatic), within the 50% cap
  of the new price after any promo code. Those points are **held** (set aside, not spendable) until the change is
  confirmed, then taken, or put back if it fails.
- Ellie, cheaper change: don't break the cap; return just the points over 50% of the new price. Remaining
  difference is cash. Nothing moves until the change is confirmed. How returned points look: parked.
- Martin: cash first; points only as far as the cap forces (returned points are an open-ended liability). Agrees
  the cap comes first. Cash refunds from a change go through the refund report as one line labelled as a date
  change. Ellie agrees: "cap first, then cash".
- Martin's late-change rule (only if Donna's 3-day window wins): cheaper change less than 14 days before the
  original check-in returns nothing, cash or points. Clashes with Ellie's cap if points kept exceed half the new
  price.
- Glossary: **pending** (Ellie) = earned points not spendable until after check-out (not built). **Held** =
  points the member has agreed to spend on a change, not spendable until confirmed. "Pending" also means a
  StayLink booking awaiting an answer (Gareth).

### My summary
- Dearer: prompt to spend points (cap respected); those points are held.
- Cheaper: return points over the cap first, then cash; Ellie and Martin agree.
- Earned points on extra cash paid: earned as normal, and pending.

### Discussed
- Held points: add the failure path (put back if the change fails); the offer is never automatic.
- Cheaper changes: the "cap first, then cash" agreement holds only where a difference is refunded at all;
  Martin's late-change rule is still contested and Ellie hasn't heard it.
- Earned points: Ellie's rule is recalculation on the total paid after the change, so they also go **down** if
  money comes back; earned when the change is confirmed.
- "These points will be pending": pending isn't built today; earned points are spendable straight away. Making
  them pending is the parked gap. Keep it out of the date change unless deliberately brought in.
- The loophole is mainly about shortening a stay, not moving it; options to put to Martin, Donna and Priya
  together. Martin's discount view so far is second-hand (via Priya): confirm with him.

---

## 2026-11-22: Pricing a moved stay, and the MVP

### What I heard
- Martin: one contracted nightly rate per hotel (no seasonal pricing); price = rate x nights, locked at booking.
  Rates change when Partnerships renegotiate. He'd price a change at the **current** rate.
- Sophie: Roomvista rates mostly change each January (up 3–5%); 10–15 of ~200 properties change mid-year. On an
  amendment, Roomvista keep the **originally booked rate** for the same number of nights or fewer; extra nights
  at the current rate. Roomvista amendment charges after their deadline apply only when the stay gets shorter.
- Priya: keep the booked rate ("your price doesn't change"), or the lower current rate if it's dropped (expects
  Martin to object). Extra nights at today's rate. Asked whether this works for the Spanish hotels.

### My thinking
- MVP: Care can move a confirmed Roomvista booking to other dates with the **same number of nights**. With the
  booked rate and no fee, no money moves, so no points or refund rules are needed yet.
- StayLink: a change is a new reservation at StayLink's current rate, so what StayLink charge us may change, but
  what we charge the customer could stay the same if HH absorbs the difference. A business decision, deferred
  until StayLink changes are in scope.

### Discussed
- A "price unchanged" guard (compare the new price with what was paid) is simpler than tracking rate changes.
- Decisions the MVP still needs: booked vs current rate (Priya, then Martin, who should hear that Roomvista's cost
  doesn't change); the £20 fee (provisional for the pilot). Priya's "lower rate" case moves money: refuse it in
  the MVP, or decide it.
- Next: answer Priya ("for now, Roomvista; StayLink needs its own decision"), then Martin, then the MVP
  conversation with Donna and Gareth.

### Rates, continued
- Priya: website promise "You'll always see exactly what you'll pay before you confirm"; the customer keeps one
  booking and one reference even for StayLink; the lower-rate idea can wait if rare.
- Sophie: on a Roomvista amendment the original rate applies even if the rate has gone **down**; reductions aren't
  passed on. Giving the customer the lower rate would cost HH the difference.
- Martin: pick one rule. Booked price (HH absorbs rises, keeps falls) or current rate (cheaper-change rules apply).
  Rejects "best of both". With Roomvista our cost doesn't change, so there's no saving to pass on.
- Priya on rate drops: agents tell the customer honestly; **don't block** amendments; long term she wants the
  lower price offered and will take it to Claire.

### My summary
- MVP guard: allow if the price hasn't changed.
- If cancel-and-rebook would be a better deal, Care tell the customer; discuss with Donna how agents get that
  information.
- Guard against amending when the supplier would charge.
- The £20 fee still to agree, and how it would be paid.

### Discussed
- With the booked-price rule, a same-length Roomvista move is always the same price, so "price unchanged" always
  holds. The real MVP question is the rate **drop**: flag it to the agent (not refuse: Priya says don't block).
  Show the hint only when cancelling would actually be cheaper (14+ days before check-in).
- Booked price looks close to agreed (Priya wants it; Martin accepts it as "one rule"). Confirm with both.
- Supplier charge guard: Roomvista only charge amendments that shorten the stay, so same-length never triggers it.
  StayLink is out of the MVP. No such guard needed yet.
- Fee: needs a provisional decision; check how payment is handled in the code before designing how it's taken.

---

## 2026-11-30: Roomvista amendment API (docs/suppliers/roomvista-amendments-v2.yaml)

### My notes
- Optional idempotency key (24 hours): could stop repeated requests creating multiple amendments; we could also
  prevent that our side. Need to work out how to generate it effectively.
- Confirmation number is mandatory; Roomvista seem to use two (RVOR… when a reservation comes back on request).
- Request body: arrival (dd/MM/yyyy) and nights.
- Amendments have an id worth capturing, though their API doesn't seem to use it.
- Two outcomes: AMENDED (immediate) or AMENDMENT_ON_REQUEST (awaiting the property; could take time). Ask Gareth
  how to handle this in the MVP and in v1.
- Errors: 404 not found; 409 no availability, or an amendment already on request (only one at a time?); 410
  cancelled; 422 not allowed or invalid, e.g. reservation not confirmed yet.
- Charges are summarised in the response, which keeps the MVP simple.

### Discussed
- Idempotency: its main value is safe **retries**. If our call times out, did the amendment happen? One key per
  change request, reused on every retry, answers that. Also: GET the reservation to check.
- RVOR… is the provisional number while a reservation is on request; it changes when the hotel confirms.
  Amendments need a confirmed reservation (422 RESERVATION_NOT_CONFIRMED), so the MVP only meets RV… numbers.
  Still guard "confirmed only" on our side, before calling.
- The amendment id is used: GET /reservations/{confirmationNumber} returns `pendingAmendment.amendmentId` with
  its status (ON_REQUEST / ACCEPTED / DECLINED). That's how an on-request amendment is matched and followed up.
- On request: the reservation **stays on its original dates** while waiting (the customer can't lose the holiday);
  no notifications from Roomvista; poll GET or use the extranet; ~48 hours.
- 409 AMENDMENT_IN_PROGRESS: yes, one amendment awaiting the property at a time.
- 422 also: NOTHING_TO_AMEND (same dates), STAY_STARTED, INVALID_DATES (1–28 nights), FIELD_NOT_AMENDABLE.
- Missed, and answers two expected Gareth questions: the confirmation number **doesn't change** on amendment;
  Roomvista **notify the hotel** themselves.
- Also useful: the response returns nightlyRate and totalCost (a check that the booked rate was kept, so the
  price really didn't change) and a recalculated cancellationDeadline (matters later for HH's own costs).
- `pendingAmendment` (clarified in the spec): only for amendments that went on request; present while deciding
  and for 7 days after accept/decline; immediate AMENDED never appear.
- Max nights: HH's own rule (1–28? confirm with Priya) vs Roomvista's limit (1–28). The effective limit is the
  stricter of the two; HH must never be looser than a supplier. Ask Sophie for StayLink's limit.
- Keep our own record of every amendment. Needed by Donna (history, agreed), Gareth (on-request follow-up),
  Sophie (change counts), Martin (audit; the change limit if agreed).

### Risk to raise (not decide)
- **Roomvista amends but our record fails to save.** Rare. Roomvista's reservation still shows the true dates,
  so it's detectable by comparing; only the amendment details expire after 7 days. Impact in the MVP is a wrong
  history entry, not money. Options: record what was attempted before calling Roomvista; a reconciliation check
  (Res Ops already do a daily check for StayLink); heavier safeguards only if the impact justifies them.
  For the business (Donna as owner, Gareth, Martin) to decide.

---

## 2026-11-30: On-request amendments (Sophie, Gareth)

### My notes
- Sophie: Roomvista never notify us of the decision; Res Ops look it up. (Hope for async messaging in future;
  alternatively a scheduled check.) SLA: the property has 48 hours; then Roomvista chase and must answer within
  72 hours of the request; undecided at 72 hours = automatically declined; for an amendment the original dates
  stay. Same terms for bookings and amendments.
- Gareth: ~4% of Roomvista bookings go on request, mostly the same small properties; unknown for amendments. Res
  Ops work through on-request bookings on the ops screen, check the extranet, confirm or fail in our system.
  Wants amendments on the same list, clearly marked as a date change, showing booking ref, hotel, current dates,
  requested dates, when requested, when the 72 hours expire. (Find out which API powers that screen.) Ideally
  the system checks Roomvista and only shows Res Ops what's still on request. The booking shows the old dates
  until Roomvista confirm. Res Ops don't tell the customer: Care or an automatic email; declines must be obvious
  to Care.

### Discussed
- Twice a day (~10:00 and 15:00), not "a few days a day". "Nearly all at about thirty small properties".
- Async notifications from Roomvista: not ours to build; a commercial ask for Sophie. A scheduled check is the
  part in our control. Don't assume messaging is needed.
- Gareth's red line covers **everywhere**: Care, the customer, any screen or email.
- Declined: Care need to see it so someone can ring the customer about other dates.
- The ops screen's API is in the code (look at the ops endpoints).
- Big question for the MVP: an amendment can't be known to go on request until Roomvista answer, so the MVP
  can't simply refuse it up front. It needs at least a minimal on-request path (keep the old dates, put it in
  front of Res Ops, show declines to Care). How minimal can that be?
- Gareth's real need: the list is accurate when Res Ops look, and decisions are picked up without his team
  having to find them. Checking Roomvista only when the screen loads leaves declines invisible to Care until Res
  Ops look.
- My direction: a scheduled job that periodically checks Roomvista for on-request amendments. Raise push
  notifications with Sophie as a possible future improvement from Roomvista.
- Open for the design: how often (ask Donna/Gareth how quickly declines must reach Care); what the job does on
  each outcome; when it stops (Roomvista auto-decline at 72 hours); what happens if Roomvista is unreachable.
  MVP or later slice: manual resolution on the pending list first, the scheduled check next?
- Decision (mine, to agree with Gareth): **scheduled check is not in the MVP.** The MVP lists on-request
  amendments as HH knows them; Res Ops check the extranet. If Res Ops won't agree, the check comes into the MVP.
- Discussed: the MVP still needs a way for Res Ops to **record the outcome** (accept/decline, like confirm/fail for
  bookings) and for Care to **see declines**, or the manual route has no end. Agenda item for the MVP meeting.
- My thinking: Res Ops need an internal tool to record confirm/decline, visible on Care's screens. Res Ops don't
  work Care's hours, so weekend or out-of-hours coverage may need a task.
- Discussed: weekends don't break anything (old dates kept; Roomvista's 72-hour SLA and 7-day visibility mean
  Monday's check still finds the decision). What suffers is **timeliness**: a Friday-afternoon on-request
  amendment may not reach Care until Monday morning. Question for Donna: is up to ~2.5 days acceptable for those
  customers? If not, the scheduled check moves into the MVP.
- Next: look at the ops screen's existing confirm/fail actions before designing the amendment equivalent.

---

## 2026-12-06: MVP meeting (Donna, Gareth, Martin)

Agreed **for the pilot only**, reviewed afterwards:
- Scope: Care move a confirmed Roomvista booking to new dates, same number of nights. Everything else stays on
  the existing process.
- No fee; the customer pays the originally booked price (no money moves; promo codes and points unaffected).
- Changes allowed up to the day before check-in.
- Red lines: old dates shown everywhere until Roomvista accept (Gareth); nothing sent to Roomvista for an
  unconfirmed booking (Gareth); cars never move automatically (Gareth); the system refuses anything that would
  move money (Martin); agents see eligibility straight away (Donna).
- On-request amendments resolved by hand by Res Ops; Gareth to review the volume after a month.
- Review data Martin wants: number of changes, how close to check-in, Roomvista late-cancellation invoice line.
- Martin: record these in the brief as "agreed for the pilot" with the date, not as dependencies.

### MVP meeting agenda (before the meeting)
- Booked-price rule (Priya, Martin to confirm).
- £20 fee: provisional decision for the pilot.
- Gareth: red lines; manual resolution of on-request amendments in the MVP.
- Donna: acceptable wait for on-request outcomes (weekends); how agents get the "rate dropped" hint; share of
  calls the MVP would cover; baseline numbers.
- Risk: Roomvista amends but our record fails to save (how to detect; worth guarding?). Next: consolidate requirements and open decisions, then a first [COACH]
  draft.

---

## 2026-12-30: Cancelling while an amendment is on request, and unchanged dates (found while coding HH-0002)

### Cancelling a booking with an open amendment
- I'd assumed an amendment means the customer still wants the booking. They could cancel while it's on request.
  This never came up in the interviews.
- Once the amendment is confirmed, it's a normal cancellation on the new dates.
- Roomvista's specs don't say what cancelling a reservation does to an open amendment. The API can't withdraw an
  amendment; Res Ops would have to do it on the extranet. Customers can also cancel on the website, with no agent
  involved.
- Options discussed: withdraw first, then cancel (manual, so the customer waits); block cancelling until it's
  decided (up to 72 hours, could push them into a worse refund band); cancel now and close the amendment (relies on
  Roomvista dropping the request). Claude leans towards the third if Sophie confirms that. **Not decided.**
- Whichever is chosen, confirming an amendment should be refused if the booking isn't confirmed. What happens if
  Roomvista accept after the cancellation is open; suggested settling it before the pilot.
- To ask:
  - Sophie: what happens to an open amendment when we cancel? Could the hotel still accept it, and could we be
    charged?
  - Gareth: would his team need to do anything on the extranet?
  - Martin: is the refund based on the original dates? What if the hotel has accepted but we haven't recorded it?
  - Donna: what should the customer be told?

### Amending to the dates the booking already has
- Currently allowed by the new domain code. I think it's pointless and likely an agent's mistake.
- Roomvista's spec refuses it: 422 NOTHING_TO_AMEND. Sending one could never succeed, so refusing it ourselves
  doesn't depend on a stakeholder.
- Optional, for Donna: would an agent ever do this on purpose, e.g. to get a confirmation resent? If so, that's a
  separate need.

---

## 2027-01-01: To discuss later: a shared word for "the hotel"

- When car hire is picked up, a booking could be for a hotel or a car. "The hotel" won't fit both, so I'd like a
  shared term for whoever finally provides the service. My first thought: "ultimate service provider" or similar.
- Keep it separate from **supplier** (Roomvista, StayLink, DriveAway), which is who we book through.
- To ask: what do Gareth, Donna and Sophie call it, and do they ever need one word for both? For car hire, is there
  a separate party behind DriveAway, or are they the provider themselves?
- Where it shows up now: the ON_REQUEST description ("passed to the hotel") and the amendment state diagram.
- **Not decided.** No change needed for the Roomvista MVP, where it's always a hotel.
