package de.monitor.notification;

import de.monitor.monitoring.ChangeListener;
import de.monitor.subscription.ChangeEvent;
import de.monitor.subscription.Subscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Sends a plain-text e-mail with the diff when a page changes. Registered by
 * {@link NotificationConfiguration} only if a recipient is configured.
 */
public class EmailNotifier implements ChangeListener {

    private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'")
            .withZone(ZoneOffset.UTC);

    private final JavaMailSender mailSender;
    private final NotificationProperties properties;

    public EmailNotifier(JavaMailSender mailSender, NotificationProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public void onChange(Subscription subscription, ChangeEvent change) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.email().from());
        message.setTo(properties.email().to());
        message.setSubject("Website Monitor: \"" + subscription.getName() + "\" changed");
        message.setText(body(subscription, change));
        mailSender.send(message);
        log.info("Sent e-mail notification for '{}'", subscription.getName());
    }

    private String body(Subscription subscription, ChangeEvent change) {
        StringBuilder text = new StringBuilder()
                .append(subscription.getName()).append(" changed: ").append(change.getSummary()).append("\n\n")
                .append("Page:     ").append(subscription.getUrl()).append('\n')
                .append("Detected: ").append(TIME.format(change.getDetectedAt())).append('\n')
                .append("Details:  ").append(properties.detailsUrl(subscription.getId())).append('\n');
        if (change.getDiff() != null && !change.getDiff().isEmpty()) {
            text.append("\nWhat changed (- removed, + added):\n\n").append(change.getDiff()).append('\n');
        }
        return text.toString();
    }
}
