package de.monitor.pattern;

import de.monitor.service.SubscriptionService.Subscription;

public interface Subject {
    void registerObserver(Observer o);
    void removeObserver(Observer o);
    void notifyObservers(Subscription sub, Object event);
}
