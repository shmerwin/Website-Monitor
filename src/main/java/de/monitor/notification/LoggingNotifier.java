package de.monitor.notification;

import de.monitor.monitoring.ChangeListener;
import de.monitor.subscription.ChangeEvent;
import de.monitor.subscription.Subscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Simplest notification channel: writes detected changes to the application log.
 */
@Component
public class LoggingNotifier implements ChangeListener {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotifier.class);

    @Override
    public void onChange(Subscription subscription, ChangeEvent change) {
        log.info("Change on '{}' ({}) at {}: {}",
                subscription.getName(), subscription.getUrl(), change.getDetectedAt(), change.getSummary());
    }
}
