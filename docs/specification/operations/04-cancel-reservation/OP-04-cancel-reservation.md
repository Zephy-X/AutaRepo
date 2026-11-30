# OP-04 — Cancel Reservation

### Goal / User Value
User or Approver cancels an unwanted draft, pending approval request, or confirmed booking prior to trip start time, immediately releasing any soft- or hard-lock back to the fleet inventory.

### Trigger
User or Approver submits a cancellation request for an existing reservation by its `reservation_id`.

### Observable Requirement
* **REQ-05 (v0.4, CR-08)**: The system shall allow a Reservation in state `DRAFT` or `PENDING_APPROVAL` to be cancelled if and only if the current system time is strictly earlier than the reservation start time ($\text{currentTime} < \text{Reservation.startTime}$). The system shall allow a Reservation in state `CONFIRMED` to be cancelled if and only if $\text{currentTime} < \text{Reservation.startTime} - 2\text{ h}$.

### Preconditions
* Reservation exists.
* $\text{Reservation.state} \in \{\text{DRAFT}, \text{PENDING\_APPROVAL}, \text{CONFIRMED}\}$.
* $\text{currentTime} < \text{Reservation.startTime}$ for `DRAFT` / `PENDING_APPROVAL`; $\text{currentTime} < \text{Reservation.startTime} - 2\text{ h}$ for `CONFIRMED` (evaluated against the server clock per BR-03 v0.4).

### Success Postconditions
* $\text{Reservation.state} = \text{CANCELLED}$.
* Any hard-lock or soft-lock on the vehicle is immediately released.
* OP-02 reflects the interval as `AVAILABLE`.
* System invariant BR-02 remains satisfied.

### State Change
* `DRAFT` $\rightarrow$ `CANCELLED`
* `PENDING_APPROVAL` $\rightarrow$ `CANCELLED`
* `CONFIRMED` $\rightarrow$ `CANCELLED` (only outside the 2-hour cut-off)

### Referenced Rules
* **BR-01**: Interval semantics
* **BR-02**: Exclusive Resource invariant & blocking states
* **BR-03**: Cancellation policy

### Main Success Scenario
1. Actor submits cancellation request with `reservation_id`.
2. System retrieves Reservation record.
3. System verifies the reservation is not already `CANCELLED`.
4. System verifies temporal constraint: $\text{currentTime} < \text{Reservation.startTime}$, and for `CONFIRMED` additionally $\text{currentTime} < \text{Reservation.startTime} - 2\text{ h}$; the state must be `DRAFT`, `PENDING_APPROVAL`, or `CONFIRMED`.
5. System updates $\text{Reservation.state} = \text{CANCELLED}$ and releases any held lock.
6. System returns the updated Reservation record with state `CANCELLED`.

### Alternative / Failure Outcomes
* **Unknown Reservation**: Reservation ID not found $\rightarrow$ rejected as not found (`ResourceNotFoundException`).
* **Terminal State / Re-cancellation**: state already `CANCELLED` $\rightarrow$ rejected with `ALREADY_CANCELLED`; state `REJECTED` or `EXPIRED` $\rightarrow$ rejected with `INVALID_STATE_TRANSITION` before the start time, and with `CANCELLATION_WINDOW_CLOSED` at or after it (the time check comes first).
* **Trip Already Started / Passed**: $\text{currentTime} \ge \text{Reservation.startTime} \rightarrow$ rejected with `CANCELLATION_WINDOW_CLOSED`; state unchanged.
* **Cut-off Reached (CR-08)**: state is `CONFIRMED` and $\text{Reservation.startTime} - 2\text{ h} \le \text{currentTime} < \text{Reservation.startTime} \rightarrow$ rejected with `CANCELLATION_CUTOFF_REACHED` (message: "Confirmed reservations cannot be cancelled less than 2 hours before start. Please contact the fleet manager."); state stays `CONFIRMED`, the hard-lock is kept and OP-02 keeps reporting the interval as unavailable.
