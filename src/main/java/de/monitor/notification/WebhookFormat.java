package de.monitor.notification;

/** Payload formats the {@link WebhookNotifier} can send. */
public enum WebhookFormat {

    /** Discord's "execute webhook" format: one chat message with the diff as code block. */
    DISCORD,

    /** Plain JSON object with all fields, for your own scripts, n8n, Zapier, Home Assistant, ... */
    GENERIC
}
