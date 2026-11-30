package de.monitor.monitoring;

import de.monitor.subscription.Subscription;

/**
 * Gets notified when a monitored page changes (the "observer" in the Observer pattern;
 * {@link MonitorService} is the subject).
 *
 * <p>Notification channels such as e-mail or webhooks implement this interface, so the
 * monitoring code does not need to know how users are notified.
 */
@FunctionalInterface
public interface ChangeListener {

    void onChange(Subscription subscription, ChangeEvent change);
}
