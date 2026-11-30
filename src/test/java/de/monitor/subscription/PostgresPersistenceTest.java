package de.monitor.subscription;

import de.monitor.comparison.ComparisonMode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs the Flyway migrations and the JPA mapping against a real PostgreSQL in Docker, to make
 * sure the schema does not only work with H2. Skipped automatically when Docker is not available
 * (it always runs in CI).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
class PostgresPersistenceTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    SubscriptionRepository subscriptions;
    @Autowired
    ChangeEventRepository changeEvents;
    @Autowired
    TestEntityManager entityManager;

    @Test
    void storesSubscriptionWithHistory() {
        Subscription subscription = new Subscription("Example", "https://example.com", 15,
                ComparisonMode.HTML, Instant.now());
        String largePage = "<p>x</p>".repeat(50_000);
        subscription.recordBaseline(largePage, Instant.now());
        subscriptions.save(subscription);
        changeEvents.save(new ChangeEvent(subscription, Instant.now(), "change", null));
        entityManager.flush();
        entityManager.clear();

        Subscription loaded = subscriptions.findById(subscription.getId()).orElseThrow();
        assertThat(loaded.getLastContent()).isEqualTo(largePage);
        assertThat(changeEvents.findBySubscriptionIdOrderByDetectedAtDesc(loaded.getId())).hasSize(1);

        subscriptions.delete(loaded);
        entityManager.flush();
        assertThat(changeEvents.count()).isZero();
    }
}
