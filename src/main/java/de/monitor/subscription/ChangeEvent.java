package de.monitor.subscription;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

/**
 * One detected change of a subscribed page. Together these entries form the change history.
 */
@Entity
public class ChangeEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subscription_id")
    @OnDelete(action = OnDeleteAction.CASCADE) // the database deletes the history with its subscription
    private Subscription subscription;

    @Column(nullable = false)
    private Instant detectedAt;

    @Column(nullable = false)
    private String summary;

    /** Unified diff of the change (see {@code ChangeDiff}). */
    @Column(columnDefinition = "text")
    private String diff;

    /** Required by JPA. */
    protected ChangeEvent() {
    }

    public ChangeEvent(Subscription subscription, Instant detectedAt, String summary, String diff) {
        this.subscription = subscription;
        this.detectedAt = detectedAt;
        this.summary = summary;
        this.diff = diff;
    }

    public Long getId() {
        return id;
    }

    public Subscription getSubscription() {
        return subscription;
    }

    public Instant getDetectedAt() {
        return detectedAt;
    }

    public String getSummary() {
        return summary;
    }

    public String getDiff() {
        return diff;
    }
}
