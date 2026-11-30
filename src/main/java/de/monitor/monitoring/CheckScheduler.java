package de.monitor.monitoring;

import de.monitor.subscription.SubscriptionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;

/**
 * Periodically runs the checks that are due.
 *
 * <p>Instead of one timer per subscription, a single job wakes up every
 * {@code monitor.scheduler.poll-interval} (default 30 s) and asks the database which subscriptions
 * are due ({@code next_check_at <= now}). This survives restarts, picks up new or edited
 * subscriptions automatically and needs no in-memory bookkeeping.
 *
 * <p>Can be switched off with {@code monitor.scheduler.enabled=false} (the tests do that).
 */
@Component
@ConditionalOnBooleanProperty(name = "monitor.scheduler.enabled", matchIfMissing = true)
class CheckScheduler {

    private static final Logger log = LoggerFactory.getLogger(CheckScheduler.class);

    private final SubscriptionRepository subscriptions;
    private final MonitorService monitorService;
    private final Clock clock;

    CheckScheduler(SubscriptionRepository subscriptions, MonitorService monitorService, Clock clock) {
        this.subscriptions = subscriptions;
        this.monitorService = monitorService;
        this.clock = clock;
    }

    @Scheduled(initialDelayString = "${monitor.scheduler.initial-delay:PT5S}",
            fixedDelayString = "${monitor.scheduler.poll-interval:PT30S}")
    void runDueChecks() {
        List<Long> dueIds = subscriptions.findIdsDueAt(clock.instant());
        if (!dueIds.isEmpty()) {
            log.debug("{} subscription(s) due for a check", dueIds.size());
        }
        for (Long id : dueIds) {
            try {
                monitorService.check(id);
            } catch (RuntimeException e) {
                // e.g. the subscription was deleted or edited in the meantime; the others still run
                log.error("Scheduled check of subscription {} failed", id, e);
            }
        }
    }
}
