package de.monitor.subscription;

import de.monitor.comparison.ComparisonMode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the Flyway migrations against H2 and checks the mapping. {@code replace = NONE} keeps the
 * configured H2 URL (PostgreSQL mode) instead of a plain embedded database.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class SubscriptionRepositoryTest {

    @Autowired
    SubscriptionRepository subscriptions;
    @Autowired
    ChangeEventRepository changeEvents;
    @Autowired
    TestEntityManager entityManager;

    @Test
    void storesLargePageContent() {
        Subscription subscription = newSubscription();
        String largePage = "<p>x</p>".repeat(50_000); // 400 KB, far beyond VARCHAR limits
        subscription.recordBaseline(largePage, Instant.now());
        subscriptions.save(subscription);
        entityManager.flush();
        entityManager.clear();

        assertThat(subscriptions.findById(subscription.getId()).orElseThrow().getLastContent()).isEqualTo(largePage);
    }

    @Test
    void returnsHistoryNewestFirst() {
        Subscription subscription = subscriptions.save(newSubscription());
        Instant t0 = Instant.parse("2026-01-01T10:00:00Z");
        changeEvents.save(new ChangeEvent(subscription, t0, "first", null));
        changeEvents.save(new ChangeEvent(subscription, t0.plusSeconds(60), "second", null));

        assertThat(changeEvents.findBySubscriptionIdOrderByDetectedAtDesc(subscription.getId()))
                .extracting(ChangeEvent::getSummary)
                .containsExactly("second", "first");
    }

    @Test
    void deletingSubscriptionDeletesItsHistory() {
        Subscription subscription = subscriptions.save(newSubscription());
        changeEvents.save(new ChangeEvent(subscription, Instant.now(), "change", null));
        entityManager.flush();
        entityManager.clear();

        subscriptions.deleteById(subscription.getId());
        entityManager.flush();

        assertThat(changeEvents.count()).isZero();
    }

    @Test
    void findsOnlyDueSubscriptions() {
        Instant now = Instant.parse("2026-01-01T12:00:00Z");
        Subscription due = new Subscription("due", "https://example.com/a", 15, ComparisonMode.TEXT, now);
        Subscription notDue = new Subscription("not due", "https://example.com/b", 15, ComparisonMode.TEXT, now);
        notDue.recordBaseline("content", now); // next check in 15 minutes
        subscriptions.save(due);
        subscriptions.save(notDue);

        assertThat(subscriptions.findIdsDueAt(now)).containsExactly(due.getId());
        assertThat(subscriptions.findIdsDueAt(now.plusSeconds(15 * 60))).hasSize(2);
    }

    private static Subscription newSubscription() {
        return new Subscription("Example", "https://example.com", 15, ComparisonMode.TEXT, Instant.now());
    }
}
