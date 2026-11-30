package de.monitor.monitoring;

import de.monitor.subscription.Subscription;
import de.monitor.subscription.SubscriptionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Runs the checks in the background. Every second it looks for subscriptions whose
 * {@link de.monitor.subscription.Frequency} interval has passed since their last check.
 */
public class SchedulerService {

    private static final Logger log = LoggerFactory.getLogger(SchedulerService.class);

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final SubscriptionService subscriptionService;
    private final MonitorService monitorService;

    public SchedulerService(SubscriptionService subscriptionService, MonitorService monitorService) {
        this.subscriptionService = subscriptionService;
        this.monitorService = monitorService;
    }

    public void start() {
        scheduler.scheduleAtFixedRate(this::runDueChecks, 0, 1, TimeUnit.SECONDS);
    }

    public void shutdown() {
        scheduler.shutdown();
    }

    private void runDueChecks() {
        Instant now = Instant.now();
        for (Subscription subscription : subscriptionService.listAll()) {
            if (isDue(subscription, now)) {
                log.debug("Checking {} (frequency {})", subscription.getUrl(), subscription.getFrequency());
                try {
                    monitorService.check(subscription);
                } catch (RuntimeException e) {
                    // An uncaught exception would silently cancel the scheduled task for good.
                    log.error("Check of {} failed", subscription.getUrl(), e);
                }
            }
        }
    }

    private static boolean isDue(Subscription subscription, Instant now) {
        Instant lastChecked = subscription.getLastChecked();
        Duration interval = Duration.ofSeconds(subscription.getFrequency().getSeconds());
        return lastChecked == null || !lastChecked.plus(interval).isAfter(now);
    }
}
