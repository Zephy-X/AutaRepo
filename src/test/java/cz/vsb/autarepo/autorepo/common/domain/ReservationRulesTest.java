package cz.vsb.autarepo.autorepo.common.domain;

import cz.vsb.autarepo.autorepo.feature.reservation.ReservationState;
import cz.vsb.autarepo.autorepo.common.exception.DomainErrorMessages;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservationRulesTest {
    private final ReservationRules rules = new ReservationRules();

    @Test
    void halfOpenIntervalDoesNotOverlapAdjacentSlots() {
        LocalDateTime start = LocalDateTime.parse("2026-01-01T10:00:00");
        LocalDateTime middle = LocalDateTime.parse("2026-01-01T12:00:00");
        Interval first = new Interval(start, middle);
        Interval second = new Interval(middle, middle.plus(2, ChronoUnit.HOURS));

        assertThat(first.overlaps(second)).isFalse();
        assertThat(rules.overlaps(first, second)).isFalse();
    }

    @Test
    void reservationWindowMustBeInFutureAndWithinMaximumDuration() {
        LocalDateTime now = LocalDateTime.parse("2026-01-01T09:00:00");
        LocalDateTime validStart = now.plus(3, ChronoUnit.HOURS);
        LocalDateTime validEnd = validStart.plus(2, ChronoUnit.HOURS);
        LocalDateTime tooSoonStart = now.plus(1, ChronoUnit.HOURS);

        assertThat(rules.isValidReservationWindow(validStart, validEnd, now)).isTrue();
        assertThat(rules.isValidReservationWindow(tooSoonStart, tooSoonStart.plus(1, ChronoUnit.HOURS), now)).isFalse();
    }

    @Test
    void exactlyTwoHoursLeadTimeIsAllowed() {
        LocalDateTime now = LocalDateTime.parse("2026-01-01T09:00:00");
        LocalDateTime start = now.plus(2, ChronoUnit.HOURS);
        LocalDateTime end = start.plus(1, ChronoUnit.HOURS);

        assertThat(rules.isValidReservationWindow(start, end, now)).isTrue();
    }

    @Test
    void lessThanTwoHoursLeadTimeIsRejected() {
        LocalDateTime now = LocalDateTime.parse("2026-01-01T09:00:00");
        LocalDateTime start = now.plus(90, ChronoUnit.MINUTES);
        LocalDateTime end = start.plus(1, ChronoUnit.HOURS);

        assertThat(rules.isValidReservationWindow(start, end, now)).isFalse();
    }

    @Test
    void blockingStatesAndExpirationAreDetected() {
        LocalDateTime now = LocalDateTime.parse("2026-01-01T08:00:00");
        LocalDateTime start = now.plus(1, ChronoUnit.DAYS);
        LocalDateTime deadline = now.plus(2, ChronoUnit.HOURS);

        assertThat(rules.isBlockingState(ReservationState.CONFIRMED)).isTrue();
        assertThat(rules.isBlockingState(ReservationState.PENDING_APPROVAL)).isTrue();
        assertThat(rules.shouldExpire(ReservationState.PENDING_APPROVAL, deadline, deadline, start)).isTrue();
        assertThat(ReservationRules.canCancel(ReservationState.DRAFT, now.plusSeconds(1), start)).isTrue();
    }

    @Test
    void confirmedCancellationWindowClosesTwoHoursBeforeStart() {
        LocalDateTime start = LocalDateTime.parse("2026-01-02T10:00:00");
        ReservationState confirmed = ReservationState.CONFIRMED;

        assertThat(ReservationRules.canCancel(confirmed, start.minusHours(2).minusMinutes(1), start)).isTrue();
        assertThat(ReservationRules.canCancel(confirmed, start.minusHours(2), start)).isFalse();
        assertThat(ReservationRules.canCancel(confirmed, start.minusHours(1), start)).isFalse();
        assertThat(ReservationRules.canCancel(confirmed, start, start)).isFalse();

        assertThat(ReservationRules.cancellationRejectionCode(confirmed, start.minusHours(2), start))
                .isEqualTo("CANCELLATION_CUTOFF_REACHED");
        assertThat(ReservationRules.cancellationRejectionCode(confirmed, start, start))
                .isEqualTo("CANCELLATION_WINDOW_CLOSED");
    }

    @Test
    void draftAndPendingCancellationWindowStillClosesAtStart() {
        LocalDateTime start = LocalDateTime.parse("2026-01-02T10:00:00");

        for (ReservationState state : new ReservationState[]{ReservationState.DRAFT, ReservationState.PENDING_APPROVAL}) {
            assertThat(ReservationRules.canCancel(state, start.minusHours(1), start)).isTrue();
            assertThat(ReservationRules.canCancel(state, start.minusSeconds(1), start)).isTrue();
            assertThat(ReservationRules.canCancel(state, start, start)).isFalse();
            assertThat(ReservationRules.cancellationRejectionCode(state, start, start))
                    .isEqualTo("CANCELLATION_WINDOW_CLOSED");
        }
    }

    @Test
    void tooLongReservationHasReadableMessage() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 8, 0);
        LocalDateTime start = now.plusDays(1);

        assertThatThrownBy(() -> new ReservationRules().validateReservationWindow(start, start.plusDays(15), now))
                .satisfies(e -> assertThat(DomainErrorMessages.resolve(e.getMessage()))
                        .isEqualTo("Reservation duration cannot exceed 14 days."));
    }
}
