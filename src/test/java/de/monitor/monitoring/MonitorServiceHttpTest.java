package de.monitor.monitoring;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import de.monitor.comparison.ComparisonMode;
import de.monitor.subscription.ChangeEvent;
import de.monitor.subscription.Subscription;
import de.monitor.subscription.SubscriptionRepository;
import de.monitor.subscription.SubscriptionService;
import de.monitor.subscription.SubscriptionSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.client.WireMock.serviceUnavailable;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end check with real HTTP: the monitored "website" is a local WireMock server whose
 * content is changed between two checks.
 */
@SpringBootTest
class MonitorServiceHttpTest {

    @RegisterExtension
    static WireMockExtension website = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @Autowired
    MonitorService monitor;
    @Autowired
    SubscriptionService subscriptionService;
    @Autowired
    SubscriptionRepository subscriptions;

    @AfterEach
    void cleanUp() {
        subscriptions.deleteAll();
    }

    @Test
    void detectsTextChangeAndStoresDiff() {
        long id = watch(ComparisonMode.TEXT);
        website.stubFor(get("/exams").willReturn(ok(page("Results will be published soon."))));
        monitor.check(id);

        website.stubFor(get("/exams").willReturn(ok(page("Results are online."))));
        assertThat(monitor.check(id)).isPresent();

        List<ChangeEvent> history = subscriptionService.history(id);
        assertThat(history).singleElement().satisfies(change -> {
            assertThat(change.getSummary()).isEqualTo("1 line added, 1 removed");
            assertThat(change.getDiff())
                    .contains("-Results will be published soon.")
                    .contains("+Results are online.");
        });
    }

    @Test
    void ignoresChangingScriptTokensInTextMode() {
        long id = watch(ComparisonMode.TEXT);
        website.stubFor(get("/exams").willReturn(ok(page("Same text") + "<script>csrf='a1'</script>")));
        monitor.check(id);

        website.stubFor(get("/exams").willReturn(ok(page("Same text") + "<script>csrf='b2'</script>")));

        assertThat(monitor.check(id)).isEmpty();
    }

    @Test
    void serverErrorIsRecordedWithoutLosingTheBaseline() {
        long id = watch(ComparisonMode.HTML);
        website.stubFor(get("/exams").willReturn(ok(page("v1"))));
        monitor.check(id);

        website.stubFor(get("/exams").willReturn(serviceUnavailable()));
        monitor.check(id);

        Subscription stored = subscriptionService.get(id);
        assertThat(stored.getLastError()).contains("503");
        assertThat(stored.getLastContent()).isEqualTo(page("v1"));
    }

    private long watch(ComparisonMode mode) {
        return subscriptionService.create(
                new SubscriptionSettings("Exams", website.url("/exams"), 60, mode)).getId();
    }

    private static String page(String text) {
        return "<html><body><h1>Exam office</h1><p>" + text + "</p></body></html>";
    }
}
