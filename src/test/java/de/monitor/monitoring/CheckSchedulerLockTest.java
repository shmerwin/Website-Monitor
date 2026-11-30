package de.monitor.monitoring;

import de.monitor.comparison.ComparisonMode;
import de.monitor.subscription.Subscription;
import de.monitor.subscription.SubscriptionRepository;
import net.javacrumbs.shedlock.core.LockConfiguration;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.core.SimpleLock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Simulates a second instance holding the scheduler lock: this instance must then skip the run.
 * The scheduler bean is enabled, but its first run is far in the future, so only the test calls it.
 */
@SpringBootTest(properties = {"monitor.scheduler.enabled=true", "monitor.scheduler.initial-delay=PT1H"})
class CheckSchedulerLockTest {

    @Autowired
    CheckScheduler scheduler;
    @Autowired
    LockProvider lockProvider;
    @Autowired
    SubscriptionRepository subscriptions;
    @MockitoBean
    MonitorService monitor;

    @AfterEach
    void cleanUp() {
        subscriptions.deleteAll();
    }

    @Test
    void skipsRunWhileAnotherInstanceHoldsTheLock() {
        long id = subscriptions.save(new Subscription("Example", "https://example.com", 5,
                ComparisonMode.TEXT, Instant.now())).getId();

        SimpleLock otherInstance = lockProvider.lock(new LockConfiguration(Instant.now(), "runDueChecks",
                Duration.ofMinutes(1), Duration.ZERO)).orElseThrow();
        scheduler.runDueChecks();
        verify(monitor, never()).check(anyLong());

        otherInstance.unlock();
        scheduler.runDueChecks();
        verify(monitor).check(id);
    }
}
