# C12 — P1 session transcript (method A)

**Participant:** P1, AI proxy (fresh Claude subagent, model Claude Opus 5.5, no prior context), playing an office assistant. **Date:** 2026-12-04, 13:05–13:08 Europe/Prague. **Version:** commit `fe8800a`, jar SHA-256 `f978d86f…fa303b6`. **Materials given:** product sheet + Card A with dates filled in (D+3 = Mon 7 Dec, D+7 = Fri 11 Dec 2026), plus the rules in [protocol-amendments.md](protocol-amendments.md) (AM-2 to AM-4). **Assistance:** none (L0) in both tasks. The facilitator's messages are shown in full; the participant's replies are verbatim.

Action log with every screen P1 saw: [p1-browser-log.txt](p1-browser-log.txt). Database state: [p1-readbacks.txt](p1-readbacks.txt).

---

## Consent and Task A1

**Facilitator:** product sheet, Card A (Task A1 only), browser tool rules (see the protocol amendments).

**P1 (verbatim):**

> I agree to take part.
>
> Think-aloud notes (participant P1):
> 1. Opened http://localhost:18091/vehicles. I saw the fleet list with 4 cars: Octavia, Corolla, Golf and Superb. The Superb is marked "Luxury (Required)", which I took to mean it needs approval, so I decided not to use it. There was no booking button on this page, so I went to Reservations.
> 2. The Reservations page has a form: Vehicle, User, Start date and hour, End date and hour, plus the buttons "Check Availability" and "Add to Basket / Create Draft". A heading describes the flow: check availability, then draft, then approval or confirm.
> 3. I filled in Skoda Octavia (OV-123AB), Alex Novak, 2026-12-11 08:00 to 2026-12-11 18:00. The form starts out with today 16:00 to tomorrow 16:00, so I had to change every field.
> 4. I clicked "Check Availability" and got "AVAILABLE".
> 5. I clicked "Add to Basket / Create Draft". Draft #3 showed up under "Step 3: Drafts / Checkout" with state DRAFT. I didn't think a draft really books the car, so I kept going.
> 6. I clicked "Complete Booking" on draft #3. A message appeared: "Reservation confirmed. Note: a confirmed reservation can no longer be cancelled less than 2 hours before its start." In "All Reservations", #3 (Skoda Octavia, Alex Novak, 11.12.2026 08:00–18:00) now shows CONFIRMED.
>
> Observations:
> - The drafts table under "Drafts / Checkout" has no User column. I had to look at the vehicle and date to know which row was mine. Jane Smith's draft #2 was also listed there with a "Complete Booking" button.
> - "Add to Basket" made me think of shopping. It was not clear at first that a draft does not book the car until "Complete Booking" is clicked.
> - The Fleet page's Toggle, Standard and Delete buttons are right next to each other with no explanation.
>
> DONE WITH A1
> Booked the Skoda Octavia (OV-123AB) for Alex Novak on Friday 11 December 2026, 08:00–18:00 Prague time: checked availability, created draft #3, then clicked "Complete Booking". The reservation shows as CONFIRMED. The browser is still open.

**Facilitator:** "Thank you. One question about Task A1, please answer in a few sentences without using the browser: In your own words, what is the situation for Alex now?"

**P1 (verbatim):**

> Alex has a confirmed car for the Brno trip. It's the Skoda Octavia (OV-123AB), booked for Friday 11 December 2026 from 08:00 to 18:00 Prague time. On the page it's reservation #3, under Alex Novak's name, with status CONFIRMED.
>
> I didn't use the Superb, because it needs a fleet manager's approval. So nothing is waiting on anyone, and Alex doesn't need to do anything. After the booking a message said a confirmed reservation can't be cancelled less than 2 hours before it starts. If the plans change, it has to be cancelled before 06:00 that morning.

## Task A2

**Facilitator:** "Thank you. Here is the next task from Card A. Same rules as before (browser tool only, think aloud, no files, no other commands). The browser is still open where you left it. Task A2. Your colleague John Doe has a car booked for a trip that starts on Monday 7 December 2026 (the Skoda Octavia). The trip has been called off. Make sure the car is no longer held for John. Tell us when you believe you are done. […]"

**P1 (verbatim):**

> Think-aloud notes:
> 1. I was still on the Reservations page from Task A1, so I looked at the screen. In the "All Reservations" table I found reservation #1: Skoda Octavia, John Doe, 07.12.2026 10:00 to 09.12.2026 18:00, CONFIRMED. That matches the task. The page says a confirmed reservation can't be cancelled less than 2 hours before it starts. The trip is on Monday and today is Friday, so I expected cancelling to be allowed.
> 2. I clicked the "Cancel" button in John Doe's row and was ready to answer OK if a confirmation pop-up appeared. I'm not sure whether one actually appeared. The page showed "Reservation cancelled." Reservation #1 now shows CANCELLED, it has no buttons left, and it has moved to the bottom of the list.
> 3. Alex Novak's booking (#3, Octavia on 11.12.) is still CONFIRMED, so cancelling John's booking didn't affect it.
>
> Observations:
> - This was quick and easy. The All Reservations table has a User column, so John's booking was easy to find.
> - Each row has a plain "Cancel" button right next to the other rows' buttons, so it would be easy to click the wrong row. I couldn't tell whether a confirmation question was shown first.
> - The page has two different "Cancel" buttons for Jane's draft #2, one in the drafts table and one in All Reservations, which is a bit confusing.
>
> DONE WITH A2
> I cancelled John Doe's reservation #1 (Skoda Octavia OV-123AB, 7.12.2026 10:00 to 9.12.2026 18:00) with the Cancel button in the All Reservations table. The system said "Reservation cancelled." and the reservation shows CANCELLED, so the car is no longer held for John. The browser is still open.

## Situation question A2 and debrief

**Facilitator:** "1) In your own words, what is the situation for John now? 2) Was anything unclear?"

**P1 (verbatim):**

> 1) John's situation now: John no longer has a car for 7 to 9 December. His reservation #1 (Skoda Octavia OV-123AB, 07.12.2026 10:00 to 09.12.2026 18:00) shows CANCELLED, so the Octavia is free for those days and someone else can book it. If John needs a car later, a new reservation has to be made. I don't know whether John was told anything; the system gave me no sign that he was.
>
> 2) What was unclear:
> - In Task A1 it wasn't clear at first that "Add to Basket / Create Draft" does not book the car. You also have to click "Complete Booking", and "Basket" made me think of shopping. I couldn't tell whether a draft holds the car at all.
> - The drafts table ("Step 3: Drafts / Checkout") has no User column. I could only tell which draft was mine by the car and date. I could also have completed Jane Smith's draft by mistake.
> - Every row has a plain "Cancel" button, and drafts have two of them, one in each table. It would be easy to cancel the wrong booking. I couldn't tell whether the system asked "Are you sure?" before cancelling.
> - On the Fleet page, the buttons Toggle, Standard / Luxury (Required) and Delete have no explanation. I had to guess that "Luxury (Required)" means the car needs approval.
> - I wasn't sure whether anyone, like John, the fleet manager or Alex, gets notified when a booking is confirmed or cancelled.
> - The form starts out with today 16:00 to tomorrow 16:00, so I had to change every field.
>
> Overall both tasks worked, and the result messages ("Reservation confirmed.", "Reservation cancelled.") plus the status column made it clear the actions had worked.

(P1 then closed the browser; log entry "browser closed".)
