package main.java.de.monitor.service;

import main.java.de.monitor.pattern.Observer;
import main.java.de.monitor.model.Update;
import main.java.de.monitor.service.SubscriptionService.Subscription;
import main.java.de.monitor.model.ChannelType;
import main.java.de.monitor.model.User;

public class NotificationService implements Observer {

    @Override
    public void onUpdate(Subscription sub, Update update) {
        User user = sub.getUser();
        ChannelType channel = sub.getChannel();
        String message = String.format(
                "Notifying %s via %s about %s: %s", // grob in monitorservice für jeden observer
                user.getName(),
                channel,
                update.getUrl(),
                update.getDetails()
        );

        System.out.println(message);
    }
}
