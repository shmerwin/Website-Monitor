package de.monitor.notification;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class EmailNotifierTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final NotificationProperties properties = new NotificationProperties("http://monitor.local",
            new NotificationProperties.Email("me@example.com", "monitor@example.com"),
            new NotificationProperties.Webhook(null, WebhookFormat.GENERIC));

    @Test
    void sendsMailWithSummaryLinkAndDiff() {
        new EmailNotifier(mailSender, properties)
                .onChange(WebhookNotifierTest.subscription(), WebhookNotifierTest.change("-old\n+new"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage mail = captor.getValue();
        assertThat(mail.getTo()).containsExactly("me@example.com");
        assertThat(mail.getFrom()).isEqualTo("monitor@example.com");
        assertThat(mail.getSubject()).isEqualTo("Website Monitor: \"Exam results\" changed");
        assertThat(mail.getText())
                .contains("1 line added, 1 removed")
                .contains("https://example.com/exams")
                .contains("2026-03-01 09:30 UTC")
                .contains("http://monitor.local/subscriptions/7")
                .contains("-old\n+new");
    }
}
