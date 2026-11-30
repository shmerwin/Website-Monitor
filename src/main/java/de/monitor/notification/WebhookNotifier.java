package de.monitor.notification;

import de.monitor.monitoring.ChangeListener;
import de.monitor.subscription.ChangeEvent;
import de.monitor.subscription.Subscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Posts a JSON message to a webhook when a page changes, either in Discord's format or as a
 * generic JSON object. Registered by {@link NotificationConfiguration} only if a URL is configured.
 *
 * <p>The webhook URL is never logged, because for Discord it acts as a secret.
 */
public class WebhookNotifier implements ChangeListener {

    private static final Logger log = LoggerFactory.getLogger(WebhookNotifier.class);
    /** Discord rejects messages longer than 2000 characters. */
    static final int DISCORD_MAX_LENGTH = 2000;

    private final RestClient restClient;
    private final NotificationProperties properties;

    public WebhookNotifier(RestClient restClient, NotificationProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    @Override
    public void onChange(Subscription subscription, ChangeEvent change) {
        Object payload = switch (properties.webhook().format()) {
            case DISCORD -> discordPayload(subscription, change);
            case GENERIC -> genericPayload(subscription, change);
        };
        restClient.post()
                .uri(properties.webhook().url())
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .toBodilessEntity(); // throws on 4xx/5xx; MonitorService logs it
        log.info("Sent {} webhook notification for '{}'", properties.webhook().format(), subscription.getName());
    }

    /** Payload of the generic format. */
    record GenericPayload(String event, long subscriptionId, String name, String url, Instant detectedAt,
                          String summary, String diff, String detailsUrl) {
    }

    private GenericPayload genericPayload(Subscription subscription, ChangeEvent change) {
        return new GenericPayload("page.changed", subscription.getId(), subscription.getName(),
                subscription.getUrl(), change.getDetectedAt(), change.getSummary(), change.getDiff(),
                properties.detailsUrl(subscription.getId()));
    }

    private Map<String, Object> discordPayload(Subscription subscription, ChangeEvent change) {
        String header = "**" + subscription.getName() + "** changed: " + change.getSummary() + "\n"
                + "<" + subscription.getUrl() + ">\n";
        String footer = "Details: <" + properties.detailsUrl(subscription.getId()) + ">";
        String content = header + diffBlock(change.getDiff(), DISCORD_MAX_LENGTH - header.length() - footer.length()) + footer;
        return Map.of(
                "username", "Website Monitor",
                "content", content,
                // Page content ends up in the message; never let it ping @everyone or roles.
                "allowed_mentions", Map.of("parse", List.of()));
    }

    /** Diff as Markdown code block with syntax highlighting, cut to {@code maxLength} characters. */
    private static String diffBlock(String diff, int maxLength) {
        if (diff == null || diff.isEmpty()) {
            return "";
        }
        String open = "```diff\n";
        String close = "\n```\n";
        String body = diff.replace("```", "'''"); // a code fence inside the page would end the block
        int room = maxLength - open.length() - close.length();
        if (room <= 20) {
            return "";
        }
        if (body.length() > room) {
            body = body.substring(0, room - 4) + "\n...";
        }
        return open + body + close;
    }
}
