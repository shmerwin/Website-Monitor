package main.java.de.monitor.pattern;

import main.java.de.monitor.service.SubscriptionService.Subscription;

public interface Subject {
    void registerObserver(Observer o);
    void removeObserver(Observer o);
    void notifyObservers(Subscription sub, Object event);
}
