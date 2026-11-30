package de.monitor.notification;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Checks which notification channels get registered for which environment. */
class NotificationConfigurationTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(NotificationConfiguration.class);

    @Test
    void noChannelsWithoutConfiguration() {
        context.run(ctx -> {
            assertThat(ctx).doesNotHaveBean(EmailNotifier.class);
            assertThat(ctx).doesNotHaveBean(WebhookNotifier.class);
        });
    }

    @Test
    void blankValuesFromDockerComposeCountAsUnset() {
        context.withPropertyValues("monitor.notifications.email.to=", "monitor.notifications.webhook.url= ")
                .run(ctx -> {
                    assertThat(ctx).doesNotHaveBean(EmailNotifier.class);
                    assertThat(ctx).doesNotHaveBean(WebhookNotifier.class);
                });
    }

    @Test
    void webhookChannelWhenUrlIsSet() {
        context.withPropertyValues("monitor.notifications.webhook.url=https://hooks.example.com/abc",
                        "monitor.notifications.webhook.format=discord")
                .run(ctx -> {
                    assertThat(ctx).hasSingleBean(WebhookNotifier.class);
                    assertThat(ctx.getBean(NotificationProperties.class).webhook().format())
                            .isEqualTo(WebhookFormat.DISCORD);
                });
    }

    @Test
    void emailChannelWhenRecipientAndMailServerAreSet() {
        context.withPropertyValues("monitor.notifications.email.to=me@example.com")
                .withBean(JavaMailSender.class, () -> mock(JavaMailSender.class))
                .run(ctx -> assertThat(ctx).hasSingleBean(EmailNotifier.class));
    }

    @Test
    void failsFastWhenRecipientIsSetButNoMailServer() {
        context.withPropertyValues("monitor.notifications.email.to=me@example.com")
                .run(ctx -> assertThat(ctx).hasFailed()
                        .getFailure().rootCause().hasMessageContaining("SPRING_MAIL_HOST"));
    }
}
