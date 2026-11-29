package cz.vsb.autarepo.autorepo.common.time;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Boundary conversion between the viewer's wall-clock time and the UTC values the application stores and compares.
 * Only the viewer's zone comes from the browser; "now" always comes from the server clock.
 */
public record UserTime(ZoneId zone) {

    /** Cookie written by layout/base.html with the browser's IANA zone name. */
    public static final String COOKIE = "tz";
    /** Used when the cookie is missing or unknown (first visit, no JavaScript, non-browser client). */
    public static final ZoneId DEFAULT_ZONE = ZoneId.of("Europe/Prague");

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public static UserTime fromCookie(String zoneName) {
        if (zoneName == null || zoneName.isBlank()) {
            return new UserTime(DEFAULT_ZONE);
        }
        try {
            return new UserTime(ZoneId.of(zoneName));
        } catch (DateTimeException e) {
            return new UserTime(DEFAULT_ZONE);
        }
    }

    /**
     * A wall-clock time skipped by a spring clock change moves forward by the gap;
     * one repeated by an autumn change resolves to its first occurrence.
     */
    public LocalDateTime toUtc(LocalDateTime local) {
        return local.atZone(zone).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    public LocalDateTime toLocal(LocalDateTime utc) {
        return utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(zone).toLocalDateTime();
    }

    public String format(LocalDateTime utc) {
        return utc == null ? "-" : DISPLAY.format(toLocal(utc));
    }
}
