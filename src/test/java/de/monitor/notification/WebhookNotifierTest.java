package de.monitor.notification;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import de.monitor.comparison.ComparisonMode;
import de.monitor.subscription.ChangeEvent;
import de.monitor.subscription.Subscription;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientResponseException;

import java.time.Instant;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.noContent;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Sends real HTTP requests to a local WireMock server standing in for Discord / a webhook receiver. */
class WebhookNotifierTest {

    @RegisterExtension
    static WireMockExtension receiver = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private static final Instant DETECTED_AT = Instant.parse("2026-03-01T09:30:00Z");

    @Test
    void sendsGenericJson() {
        receiver.stubFor(post("/hook").willReturn(noContent()));

        notifier(WebhookFormat.GENERIC).onChange(subscription(), change("-old\n+new"));

        receiver.verify(postRequestedFor(urlEqualTo("/hook"))
                .withHeader("Content-Type", equalTo("application/json"))
                .withRequestBody(equalToJson("""
                        {
                          "event": "page.changed",
                          "subscriptionId": 7,
                          "name": "Exam results",
                          "url": "https://example.com/exams",
                          "detectedAt": "2026-03-01T09:30:00Z",
                          "summary": "1 line added, 1 removed",
                          "diff": "-old\\n+new",
                          "detailsUrl": "http://monitor.local/subscriptions/7"
                        }
                        """)));
    }

    @Test
    void sendsDiscordMessageWithDiffAndWithoutMentions() {
        receiver.stubFor(post("/hook").willReturn(noContent()));

        notifier(WebhookFormat.DISCORD).onChange(subscription(), change("-old\n+new @everyone"));

        receiver.verify(postRequestedFor(urlEqualTo("/hook"))
                .withRequestBody(matchingJsonPath("$.username", equalTo("Website Monitor")))
                .withRequestBody(matchingJsonPath("$.content",
                        equalTo("**Exam results** changed: 1 line added, 1 removed\n"
                                + "<https://example.com/exams>\n"
                                + "```diff\n-old\n+new @everyone\n```\n"
                                + "Details: <http://monitor.local/subscriptions/7>")))
                .withRequestBody(equalToJson("{\"allowed_mentions\": {\"parse\": []}}", true, true)));
    }

    @Test
    void keepsDiscordMessagesWithinTheLengthLimit() {
        receiver.stubFor(post("/hook").willReturn(noContent()));

        notifier(WebhookFormat.DISCORD).onChange(subscription(), change("+x\n".repeat(5_000)));

        String content = receiver.getAllServeEvents().getFirst().getRequest().getBodyAsString();
        String message = com.jayway.jsonpath.JsonPath.read(content, "$.content");
        assertThat(message.length()).isLessThanOrEqualTo(WebhookNotifier.DISCORD_MAX_LENGTH);
        assertThat(message).contains("\n...\n```").endsWith("Details: <http://monitor.local/subscriptions/7>");
    }

    @Test
    void failsOnErrorResponseSoTheMonitorCanLogIt() {
        receiver.stubFor(post("/hook").willReturn(aResponse().withStatus(404)));

        assertThatThrownBy(() -> notifier(WebhookFormat.GENERIC).onChange(subscription(), change("+x")))
                .isInstanceOf(RestClientResponseException.class);
    }

    private WebhookNotifier notifier(WebhookFormat format) {
        NotificationProperties properties = new NotificationProperties("http://monitor.local/",
                new NotificationProperties.Email(null, "monitor@localhost"),
                new NotificationProperties.Webhook(receiver.url("/hook"), format));
        return new WebhookNotifier(NotificationConfiguration.webhookRestClient(), properties);
    }

    static Subscription subscription() {
        Subscription subscription = new Subscription("Exam results", "https://example.com/exams", 30,
                ComparisonMode.TEXT, DETECTED_AT);
        ReflectionTestUtils.setField(subscription, "id", 7L); // normally assigned by the database
        return subscription;
    }

    static ChangeEvent change(String diff) {
        return new ChangeEvent(subscription(), DETECTED_AT, "1 line added, 1 removed", diff);
    }
}
