package de.monitor.subscription;

/** Thrown when a subscription with the requested id does not exist. */
public class SubscriptionNotFoundException extends RuntimeException {

    public SubscriptionNotFoundException(long id) {
        super("Subscription " + id + " not found");
    }
}
