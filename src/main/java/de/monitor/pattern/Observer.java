package main.java.de.monitor.pattern;

import main.java.de.monitor.service.SubscriptionService.Subscription;
import main.java.de.monitor.model.Update;

public interface Observer {
    void onUpdate(Subscription sub, Update update);
}
