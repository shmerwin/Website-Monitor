package main.java.de.monitor.model;

import java.time.Instant;

public class Update {
    private final String url;
    private final Instant timestamp;
    private final String details;

    public Update(String url, Instant timestamp, String details) {
        this.url = url;
        this.timestamp = timestamp;
        this.details = details;
    }

    public String getUrl() {
        return url;
    }
    public Instant getTimestamp() {
        return timestamp;
    }
    public String getDetails() {
        return details;
    }
}
