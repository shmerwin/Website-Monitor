package de.monitor.pattern;

import de.monitor.service.SubscriptionService.Subscription;
import de.monitor.model.Update;

public interface Observer {
    void onUpdate(Subscription sub, Update update);
}
