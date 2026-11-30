package de.monitor.monitoring;

import de.monitor.comparison.ChangeDiff;
import de.monitor.subscription.ChangeEvent;
import de.monitor.subscription.ChangeEventRepository;
import de.monitor.subscription.Subscription;
import de.monitor.subscription.SubscriptionNotFoundException;
import de.monitor.subscription.SubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Checks a subscribed page for changes, stores detected changes and informs all
 * {@link ChangeListener}s (the "subject" in the Observer pattern).
 */
@Service
public class MonitorService {

    private static final Logger log = LoggerFactory.getLogger(MonitorService.class);

    private final SubscriptionRepository subscriptions;
    private final ChangeEventRepository changeEvents;
    private final PageFetcher fetcher;
    private final List<ChangeListener> listeners;
    private final TransactionTemplate transaction;
    private final Clock clock;

    /** Spring injects every {@link ChangeListener} bean into {@code listeners}. */
    public MonitorService(SubscriptionRepository subscriptions, ChangeEventRepository changeEvents,
                          PageFetcher fetcher, List<ChangeListener> listeners,
                          TransactionTemplate transaction, Clock clock) {
        this.subscriptions = subscriptions;
        this.changeEvents = changeEvents;
        this.fetcher = fetcher;
        this.listeners = List.copyOf(listeners);
        this.transaction = transaction;
        this.clock = clock;
    }

    /**
     * Fetches the page of a subscription and compares it with the stored content.
     *
     * <p>The first successful check only stores a baseline. If the page cannot be loaded, the error
     * is recorded and the stored content is kept, so an outage is not reported as a change.
     *
     * <p>The HTTP request deliberately runs outside a database transaction: a slow website should
     * not hold a database connection. Only the final writes happen in one short transaction.
     *
     * @return the detected change, or empty if nothing changed or the check failed
     */
    public Optional<ChangeEvent> check(long subscriptionId) {
        Subscription subscription = subscriptions.findById(subscriptionId)
                .orElseThrow(() -> new SubscriptionNotFoundException(subscriptionId));
        Instant now = clock.instant();

        String content;
        try {
            content = fetcher.fetch(subscription.getUrl());
        } catch (FetchException e) {
            log.warn("Check of {} failed: {}", subscription.getUrl(), e.getMessage());
            subscription.recordFailedCheck(e.getMessage(), now);
            subscriptions.save(subscription);
            return Optional.empty();
        }

        String previous = subscription.getLastContent();
        ChangeEvent change = null;
        if (previous == null) {
            log.info("Stored initial content of {}", subscription.getUrl());
            subscription.recordBaseline(content, now);
        } else if (subscription.getComparisonMode().strategy().hasChanged(previous, content)) {
            ChangeDiff diff = ChangeDiff.between(previous, content);
            change = new ChangeEvent(subscription, now, diff.summary(), diff.unifiedDiff());
            subscription.recordChange(content, now);
        } else {
            subscription.recordUnchangedCheck(now);
        }

        Optional<ChangeEvent> detected = Optional.ofNullable(change);
        transaction.executeWithoutResult(status -> {
            subscriptions.save(subscription);
            detected.ifPresent(changeEvents::save);
        });

        detected.ifPresent(event -> {
            log.info("Change detected on {}", subscription.getUrl());
            notifyListeners(subscription, event);
        });
        return detected;
    }

    private void notifyListeners(Subscription subscription, ChangeEvent change) {
        for (ChangeListener listener : listeners) {
            try {
                listener.onChange(subscription, change);
            } catch (RuntimeException e) {
                // One failing channel (e.g. mail server down) must not stop the others.
                log.error("Listener {} failed for {}", listener.getClass().getSimpleName(), subscription.getUrl(), e);
            }
        }
    }
}
