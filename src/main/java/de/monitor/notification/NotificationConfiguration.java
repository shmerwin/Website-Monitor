package de.monitor.notification;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/**
 * Registers the notification channels that are configured. Each registered channel is a
 * {@link de.monitor.monitoring.ChangeListener} and therefore automatically called by the monitor.
 *
 * <p>The conditions check for a non-blank value (not just presence), because Docker Compose
 * passes unset variables as empty strings.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(NotificationProperties.class)
class NotificationConfiguration {

    @Bean
    @ConditionalOnExpression("!'${monitor.notifications.email.to:}'.isBlank()")
    EmailNotifier emailNotifier(ObjectProvider<JavaMailSender> mailSender, NotificationProperties properties) {
        JavaMailSender sender = mailSender.getIfAvailable(() -> {
            throw new IllegalStateException("monitor.notifications.email.to is set, but no mail server is "
                    + "configured. Set SPRING_MAIL_HOST (and SPRING_MAIL_USERNAME / SPRING_MAIL_PASSWORD if needed).");
        });
        return new EmailNotifier(sender, properties);
    }

    @Bean
    @ConditionalOnExpression("!'${monitor.notifications.webhook.url:}'.isBlank()")
    WebhookNotifier webhookNotifier(NotificationProperties properties) {
        return new WebhookNotifier(webhookRestClient(), properties);
    }

    /**
     * HTTP client for webhooks with timeouts, so a hanging receiver cannot block the checks.
     * Forces HTTP/1.1: for plain {@code http://} receivers the JDK client would otherwise attempt
     * an HTTP/2 upgrade, which several servers do not handle for requests with a body.
     */
    static RestClient webhookRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder().requestFactory(requestFactory).build();
    }
}
