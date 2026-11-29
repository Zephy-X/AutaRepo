package cz.vsb.autarepo.autorepo.common.time;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class UserTimeTest {

    private static final UserTime PRAGUE = new UserTime(ZoneId.of("Europe/Prague"));

    @Test
    void pragueWinterIsOneHourAheadOfUtc() {
        LocalDateTime local = LocalDateTime.of(2026, 12, 1, 15, 0);
        LocalDateTime utc = LocalDateTime.of(2026, 12, 1, 14, 0);

        assertThat(PRAGUE.toUtc(local)).isEqualTo(utc);
        assertThat(PRAGUE.toLocal(utc)).isEqualTo(local);
    }

    @Test
    void pragueSummerIsTwoHoursAheadOfUtc() {
        assertThat(PRAGUE.toUtc(LocalDateTime.of(2026, 7, 1, 15, 0)))
                .isEqualTo(LocalDateTime.of(2026, 7, 1, 13, 0));
    }

    @Test
    void nonWholeHourZoneAndDateChange() {
        UserTime kolkata = new UserTime(ZoneId.of("Asia/Kolkata"));

        assertThat(kolkata.toUtc(LocalDateTime.of(2026, 12, 1, 3, 0)))
                .isEqualTo(LocalDateTime.of(2026, 11, 30, 21, 30));
    }

    @Test
    void springGapMovesForwardAndAutumnOverlapUsesFirstOccurrence() {
        // 2026-03-29 02:30 does not exist in Prague: read as 03:30 CEST.
        assertThat(PRAGUE.toUtc(LocalDateTime.of(2026, 3, 29, 2, 30)))
                .isEqualTo(LocalDateTime.of(2026, 3, 29, 1, 30));
        // 2026-10-25 02:30 happens twice: the first one is still CEST.
        assertThat(PRAGUE.toUtc(LocalDateTime.of(2026, 10, 25, 2, 30)))
                .isEqualTo(LocalDateTime.of(2026, 10, 25, 0, 30));
    }

    @Test
    void missingOrUnknownCookieFallsBackToPrague() {
        assertThat(UserTime.fromCookie(null).zone()).isEqualTo(UserTime.DEFAULT_ZONE);
        assertThat(UserTime.fromCookie(" ").zone()).isEqualTo(UserTime.DEFAULT_ZONE);
        assertThat(UserTime.fromCookie("Mars/Olympus").zone()).isEqualTo(UserTime.DEFAULT_ZONE);
        assertThat(UserTime.fromCookie("not a zone").zone()).isEqualTo(UserTime.DEFAULT_ZONE);
        assertThat(UserTime.fromCookie("Asia/Tokyo").zone()).isEqualTo(ZoneId.of("Asia/Tokyo"));
    }

    @Test
    void formatShowsLocalTimeAndDashForMissingValue() {
        assertThat(PRAGUE.format(LocalDateTime.of(2026, 12, 1, 14, 0))).isEqualTo("01.12.2026 15:00");
        assertThat(PRAGUE.format(null)).isEqualTo("-");
    }
}
