package de.monitor.subscription;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

/**
 * Use cases around subscriptions: create, read, update, delete and read the change history.
 */
@Service
@Transactional(readOnly = true)
public class SubscriptionService {

    private final SubscriptionRepository subscriptions;
    private final ChangeEventRepository changeEvents;
    private final Clock clock;

    public SubscriptionService(SubscriptionRepository subscriptions, ChangeEventRepository changeEvents, Clock clock) {
        this.subscriptions = subscriptions;
        this.changeEvents = changeEvents;
        this.clock = clock;
    }

    public List<Subscription> findAll() {
        return subscriptions.findAll(Sort.by("name", "id"));
    }

    public Subscription get(long id) {
        return subscriptions.findById(id).orElseThrow(() -> new SubscriptionNotFoundException(id));
    }

    @Transactional
    public Subscription create(SubscriptionSettings settings) {
        Subscription subscription = new Subscription(settings.name(), settings.url(),
                settings.checkIntervalMinutes(), settings.comparisonMode(), clock.instant());
        return subscriptions.save(subscription);
    }

    @Transactional
    public Subscription update(long id, SubscriptionSettings settings) {
        Subscription subscription = get(id);
        subscription.updateSettings(settings.name(), settings.url(),
                settings.checkIntervalMinutes(), settings.comparisonMode(), clock.instant());
        return subscription; // managed entity: changes are flushed when the transaction commits
    }

    @Transactional
    public void delete(long id) {
        subscriptions.delete(get(id));
    }

    /** Change history of a subscription, newest first. */
    public List<ChangeEvent> history(long id) {
        get(id); // fail with 404 semantics instead of returning an empty list for unknown ids
        return changeEvents.findBySubscriptionIdOrderByDetectedAtDesc(id);
    }
}
