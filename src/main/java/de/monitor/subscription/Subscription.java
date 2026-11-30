package de.monitor.subscription;

import de.monitor.comparison.ComparisonStrategy;

import java.time.Instant;
import java.util.UUID;

/**
 * A user's request to watch one URL: how often to check it, how to compare versions and how to
 * notify the user. Also remembers the last fetched content so the next check can compare.
 */
public class Subscription {

    private final UUID id;
    private final User user;
    private String url;
    private Frequency frequency;
    private ChannelType channel;
    private final ComparisonStrategy strategy;
    private String previousContent;
    private Instant lastChecked;

    public Subscription(User user, String url, Frequency frequency, ChannelType channel,
                        ComparisonStrategy strategy) {
        this.id = UUID.randomUUID();
        this.user = user;
        this.url = url;
        this.frequency = frequency;
        this.channel = channel;
        this.strategy = strategy;
    }

    public UUID getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Frequency getFrequency() {
        return frequency;
    }

    public void setFrequency(Frequency frequency) {
        this.frequency = frequency;
    }

    public ChannelType getChannel() {
        return channel;
    }

    public void setChannel(ChannelType channel) {
        this.channel = channel;
    }

    public ComparisonStrategy getStrategy() {
        return strategy;
    }

    /** Content of the last successful check, or {@code null} before the first check. */
    public String getPreviousContent() {
        return previousContent;
    }

    public void setPreviousContent(String previousContent) {
        this.previousContent = previousContent;
    }

    /** Time of the last check attempt, or {@code null} if the page was never checked. */
    public Instant getLastChecked() {
        return lastChecked;
    }

    public void setLastChecked(Instant lastChecked) {
        this.lastChecked = lastChecked;
    }
}
