package de.monitor.web;

import de.monitor.subscription.ChangeEvent;

import java.time.Instant;

/** JSON representation of one entry in the change history. */
public record ChangeEventResponse(long id, Instant detectedAt, String summary, String diff) {

    public static ChangeEventResponse from(ChangeEvent change) {
        return new ChangeEventResponse(change.getId(), change.getDetectedAt(), change.getSummary(), change.getDiff());
    }
}
