package de.monitor.service;

import de.monitor.pattern.Observer;
import de.monitor.model.Update;
import de.monitor.service.SubscriptionService.Subscription;
import de.monitor.model.ChannelType;
import de.monitor.model.User;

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
