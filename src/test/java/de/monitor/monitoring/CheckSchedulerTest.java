package de.monitor.monitoring;

import de.monitor.subscription.SubscriptionNotFoundException;
import de.monitor.subscription.SubscriptionRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CheckSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

    private final SubscriptionRepository subscriptions = mock(SubscriptionRepository.class);
    private final MonitorService monitor = mock(MonitorService.class);
    private final CheckScheduler scheduler =
            new CheckScheduler(subscriptions, monitor, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void checksAllDueSubscriptions() {
        when(subscriptions.findIdsDueAt(NOW)).thenReturn(List.of(1L, 2L));

        scheduler.runDueChecks();

        verify(monitor).check(1L);
        verify(monitor).check(2L);
    }

    @Test
    void oneFailingCheckDoesNotStopTheOthers() {
        when(subscriptions.findIdsDueAt(NOW)).thenReturn(List.of(1L, 2L));
        when(monitor.check(1L)).thenThrow(new SubscriptionNotFoundException(1L));

        scheduler.runDueChecks();

        verify(monitor).check(2L);
    }
}
