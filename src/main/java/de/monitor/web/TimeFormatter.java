package de.monitor.web;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Formats timestamps for the web UI. Used in templates as {@code ${@timeFormatter.relative(...)}}.
 */
@Component
public class TimeFormatter {

    private static final DateTimeFormatter ABSOLUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Clock clock;

    public TimeFormatter(Clock clock) {
        this.clock = clock;
    }

    /** E.g. {@code 2026-01-31 14:05} in the server's time zone, or "never". */
    public String absolute(Instant instant) {
        return instant == null ? "never" : ABSOLUTE.format(instant.atZone(ZoneId.systemDefault()));
    }

    /** E.g. "just now", "5 min ago", "3 h ago", "2 days ago", or "never". */
    public String relative(Instant instant) {
        if (instant == null) {
            return "never";
        }
        Duration age = Duration.between(instant, clock.instant());
        if (age.toMinutes() < 1) {
            return "just now";
        }
        if (age.toHours() < 1) {
            return age.toMinutes() + " min ago";
        }
        if (age.toDays() < 1) {
            return age.toHours() + " h ago";
        }
        return age.toDays() + (age.toDays() == 1 ? " day ago" : " days ago");
    }

    /** E.g. "every 15 min", "every 2 h", "every day". */
    public String interval(int minutes) {
        if (minutes % (24 * 60) == 0) {
            int days = minutes / (24 * 60);
            return days == 1 ? "every day" : "every " + days + " days";
        }
        if (minutes % 60 == 0) {
            return "every " + (minutes / 60) + " h";
        }
        return "every " + minutes + " min";
    }
}
