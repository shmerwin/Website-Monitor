package de.monitor.monitoring;

import de.monitor.comparison.ComparisonMode;
import de.monitor.subscription.ChangeEvent;
import de.monitor.subscription.ChangeEventRepository;
import de.monitor.subscription.Subscription;
import de.monitor.subscription.SubscriptionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Runs the monitor against the real (H2) database with a mocked HTTP fetcher.
 */
@SpringBootTest
class MonitorServiceTest {

    @TestConfiguration
    static class RecordingListenerConfig {
        @Bean
        RecordingListener recordingListener() {
            return new RecordingListener();
        }
    }

    static class RecordingListener implements ChangeListener {
        final List<ChangeEvent> received = new ArrayList<>();

        @Override
        public void onChange(Subscription subscription, ChangeEvent change) {
            received.add(change);
        }
    }

    @MockitoBean
    PageFetcher fetcher;

    @Autowired
    MonitorService monitor;
    @Autowired
    SubscriptionRepository subscriptions;
    @Autowired
    ChangeEventRepository changeEvents;
    @Autowired
    RecordingListener listener;

    private long subscriptionId;

    @BeforeEach
    void setUp() {
        listener.received.clear();
        subscriptionId = subscriptions.save(new Subscription("Example", "https://example.com", 60,
                ComparisonMode.HTML, Instant.now())).getId();
    }

    @AfterEach
    void tearDown() {
        subscriptions.deleteAll();
    }

    @Test
    void firstCheckOnlyStoresBaseline() {
        when(fetcher.fetch(anyString())).thenReturn("v1");

        assertThat(monitor.check(subscriptionId)).isEmpty();

        Subscription stored = subscriptions.findById(subscriptionId).orElseThrow();
        assertThat(stored.getLastContent()).isEqualTo("v1");
        assertThat(stored.getLastCheckedAt()).isNotNull();
        assertThat(stored.getLastChangedAt()).isNull();
        assertThat(listener.received).isEmpty();
    }

    @Test
    void storesChangeAndNotifiesListeners() {
        when(fetcher.fetch(anyString())).thenReturn("v1", "v1", "v2");

        monitor.check(subscriptionId);
        monitor.check(subscriptionId);
        assertThat(monitor.check(subscriptionId)).isPresent();

        assertThat(changeEvents.findBySubscriptionIdOrderByDetectedAtDesc(subscriptionId)).hasSize(1);
        assertThat(listener.received).hasSize(1);
        Subscription stored = subscriptions.findById(subscriptionId).orElseThrow();
        assertThat(stored.getLastContent()).isEqualTo("v2");
        assertThat(stored.getLastChangedAt()).isNotNull();
    }

    @Test
    void failedFetchIsRecordedButNotReportedAsChange() {
        when(fetcher.fetch(anyString()))
                .thenReturn("v1")
                .thenThrow(new FetchException("Unexpected HTTP status 503"))
                .thenReturn("v1");

        monitor.check(subscriptionId);
        monitor.check(subscriptionId);
        assertThat(subscriptions.findById(subscriptionId).orElseThrow().getLastError()).contains("503");

        monitor.check(subscriptionId);

        Subscription stored = subscriptions.findById(subscriptionId).orElseThrow();
        assertThat(stored.getLastError()).isNull();
        assertThat(stored.getLastContent()).isEqualTo("v1");
        assertThat(listener.received).isEmpty();
    }
}
