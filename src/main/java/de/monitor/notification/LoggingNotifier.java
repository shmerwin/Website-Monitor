package de.monitor.notification;

import de.monitor.monitoring.ChangeEvent;
import de.monitor.monitoring.ChangeListener;
import de.monitor.subscription.Subscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Simplest notification channel: writes detected changes to the application log.
 */
public class LoggingNotifier implements ChangeListener {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotifier.class);

    @Override
    public void onChange(Subscription subscription, ChangeEvent change) {
        log.info("Notifying {} via {} about {}: {}",
                subscription.getUser().getName(),
                subscription.getChannel(),
                change.url(),
                change.details());
    }
}
