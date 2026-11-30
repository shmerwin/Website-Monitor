package de.monitor.subscription;

import de.monitor.comparison.ComparisonStrategy;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Creates, modifies and lists subscriptions. Subscriptions are only kept in memory for now.
 */
public class SubscriptionService {

    // Concurrent map because the scheduler reads subscriptions from another thread.
    private final Map<UUID, Subscription> subscriptions = new ConcurrentHashMap<>();

    public Subscription create(User user, String url, Frequency frequency, ChannelType channel,
                               ComparisonStrategy strategy) {
        Subscription subscription = new Subscription(user, url, frequency, channel, strategy);
        subscriptions.put(subscription.getId(), subscription);
        return subscription;
    }

    public void delete(UUID subscriptionId) {
        subscriptions.remove(subscriptionId);
    }

    public void modify(UUID subscriptionId, Frequency frequency, ChannelType channel) {
        Subscription subscription = subscriptions.get(subscriptionId);
        if (subscription != null) {
            subscription.setFrequency(frequency);
            subscription.setChannel(channel);
        }
    }

    /** Returns a snapshot of all subscriptions. */
    public Collection<Subscription> listAll() {
        return List.copyOf(subscriptions.values());
    }
}
