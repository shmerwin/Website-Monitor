package de.monitor.monitoring;

import de.monitor.comparison.HtmlContentStrategy;
import de.monitor.subscription.ChannelType;
import de.monitor.subscription.Frequency;
import de.monitor.subscription.Subscription;
import de.monitor.subscription.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MonitorServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T12:00:00Z");

    /** Responses returned by the fake fetcher, in order; an empty string simulates a failed request. */
    private final Deque<String> responses = new ArrayDeque<>();
    private final List<ChangeEvent> received = new ArrayList<>();
    private MonitorService monitor;
    private Subscription subscription;

    @BeforeEach
    void setUp() {
        PageFetcher fetcher = url -> {
            String body = responses.removeFirst();
            if (body.isEmpty()) {
                throw new FetchException("simulated outage");
            }
            return body;
        };
        monitor = new MonitorService(fetcher, Clock.fixed(NOW, ZoneOffset.UTC));
        monitor.addListener((sub, change) -> received.add(change));
        subscription = new Subscription(new User("Ada", "ada@example.com", null),
                "https://example.com", Frequency.HOURLY, ChannelType.EMAIL, new HtmlContentStrategy());
    }

    @Test
    void firstCheckOnlyStoresBaseline() {
        responses.add("v1");

        monitor.check(subscription);

        assertThat(subscription.getPreviousContent()).isEqualTo("v1");
        assertThat(subscription.getLastChecked()).isEqualTo(NOW);
        assertThat(received).isEmpty();
    }

    @Test
    void notifiesListenersWhenContentChanges() {
        responses.addAll(List.of("v1", "v1", "v2"));

        monitor.check(subscription);
        monitor.check(subscription);
        monitor.check(subscription);

        assertThat(received).singleElement()
                .satisfies(change -> {
                    assertThat(change.url()).isEqualTo("https://example.com");
                    assertThat(change.detectedAt()).isEqualTo(NOW);
                });
        assertThat(subscription.getPreviousContent()).isEqualTo("v2");
    }

    @Test
    void failedFetchIsNotReportedAsChange() {
        // Empty string = simulated outage (see fetcher in setUp)
        responses.addAll(List.of("v1", "", "v1"));

        monitor.check(subscription);
        monitor.check(subscription);
        monitor.check(subscription);

        assertThat(received).isEmpty();
        assertThat(subscription.getPreviousContent()).isEqualTo("v1");
    }
}
