package de.monitor.subscription;

import de.monitor.comparison.ComparisonMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

import java.time.Instant;

/**
 * A monitored web page: which URL to watch, how often and how to compare versions. Also stores
 * the content of the last check so the next check has something to compare against.
 */
@Entity
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Optimistic locking: prevents a running check from overwriting a concurrent edit. */
    @Version
    private long version;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(nullable = false)
    private int checkIntervalMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ComparisonMode comparisonMode;

    @Column(columnDefinition = "text")
    private String lastContent;

    private Instant lastCheckedAt;

    private Instant lastChangedAt;

    @Column(length = 500)
    private String lastError;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /** Required by JPA. */
    protected Subscription() {
    }

    public Subscription(String name, String url, int checkIntervalMinutes, ComparisonMode comparisonMode,
                        Instant createdAt) {
        this.name = name;
        this.url = url;
        this.checkIntervalMinutes = checkIntervalMinutes;
        this.comparisonMode = comparisonMode;
        this.createdAt = createdAt;
    }

    /**
     * Changes the settings. If the URL or comparison mode changes, the stored content is no longer
     * a valid baseline, so it is discarded and the next check starts fresh.
     */
    public void updateSettings(String name, String url, int checkIntervalMinutes, ComparisonMode comparisonMode) {
        if (!url.equals(this.url) || comparisonMode != this.comparisonMode) {
            this.lastContent = null;
        }
        this.name = name;
        this.url = url;
        this.checkIntervalMinutes = checkIntervalMinutes;
        this.comparisonMode = comparisonMode;
    }

    /** Records the first successful check: the content becomes the baseline for later comparisons. */
    public void recordBaseline(String content, Instant checkedAt) {
        this.lastContent = content;
        this.lastCheckedAt = checkedAt;
        this.lastError = null;
    }

    /** Records a check that found a change: the new content becomes the baseline. */
    public void recordChange(String content, Instant checkedAt) {
        recordBaseline(content, checkedAt);
        this.lastChangedAt = checkedAt;
    }

    /**
     * Records a check without change. The old baseline is kept on purpose, so lenient strategies
     * (e.g. SIZE) compare against the last version that counted as a change instead of drifting.
     */
    public void recordUnchangedCheck(Instant checkedAt) {
        this.lastCheckedAt = checkedAt;
        this.lastError = null;
    }

    /** Records a failed check; the stored content stays the baseline for the next attempt. */
    public void recordFailedCheck(String error, Instant checkedAt) {
        this.lastCheckedAt = checkedAt;
        this.lastError = error.length() > 500 ? error.substring(0, 500) : error;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public int getCheckIntervalMinutes() {
        return checkIntervalMinutes;
    }

    public ComparisonMode getComparisonMode() {
        return comparisonMode;
    }

    /** Content of the last successful check, or {@code null} before the first one. */
    public String getLastContent() {
        return lastContent;
    }

    public Instant getLastCheckedAt() {
        return lastCheckedAt;
    }

    public Instant getLastChangedAt() {
        return lastChangedAt;
    }

    /** Error of the last check, or {@code null} if it succeeded. */
    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
