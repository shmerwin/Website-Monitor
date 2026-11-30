package de.monitor.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Notification settings, bound from {@code monitor.notifications.*}.
 *
 * <p>Meant to be set through environment variables (Spring maps e.g.
 * {@code MONITOR_NOTIFICATIONS_WEBHOOK_URL} to {@code monitor.notifications.webhook.url}), so no
 * addresses, webhook URLs or passwords ever end up in the repository. A channel is only active
 * when its target is set.
 *
 * @param appUrl  public URL of this app, used for "details" links in notifications
 * @param email   e-mail channel; the SMTP server itself is configured via {@code spring.mail.*}
 * @param webhook webhook channel (Discord or any HTTP endpoint accepting JSON)
 */
@ConfigurationProperties("monitor.notifications")
public record NotificationProperties(
        @DefaultValue("http://localhost:8080") String appUrl,
        @DefaultValue Email email,
        @DefaultValue Webhook webhook) {

    /**
     * @param to   recipient address; e-mail notifications are off when empty
     * @param from sender address
     */
    public record Email(String to, @DefaultValue("website-monitor@localhost") String from) {
    }

    /**
     * @param url    webhook URL; webhook notifications are off when empty. Treat it like a password:
     *               anyone who knows a Discord webhook URL can post to the channel.
     * @param format payload format
     */
    public record Webhook(String url, @DefaultValue("GENERIC") WebhookFormat format) {
    }

    /** Link to the detail page of a subscription in the web UI. */
    String detailsUrl(long subscriptionId) {
        String base = appUrl.endsWith("/") ? appUrl.substring(0, appUrl.length() - 1) : appUrl;
        return base + "/subscriptions/" + subscriptionId;
    }
}
