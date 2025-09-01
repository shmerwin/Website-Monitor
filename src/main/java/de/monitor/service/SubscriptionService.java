package main.java.de.monitor.service;

import main.java.de.monitor.model.User;
import main.java.de.monitor.model.Frequency;
import main.java.de.monitor.model.ChannelType;
import main.java.de.monitor.strategy.ComparisonStrategy;

import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.net.MalformedURLException;
import java.net.URL;

public class SubscriptionService {

    public static class Subscription {
        private final UUID id;
        private final User user;
        private String url;
        private Frequency frequency;
        private ChannelType channel;
        private final ComparisonStrategy strategy;
        private String previousContent;
        private Instant lastChecked;

        public Subscription(User user,
                            String url,
                            Frequency frequency,
                            ChannelType channel,
                            ComparisonStrategy strategy) {
            this.id = UUID.randomUUID();
            this.user = user;
            this.url = url;
            this.frequency = frequency;
            this.channel = channel;
            this.strategy = strategy;
            this.previousContent = null;
            this.lastChecked = null;
        }

        public UUID getId() {
            return id;
        }
        public User getUser() {
            return user;
        }
        public String getUrl() {
            return url;
        }
        public void setUrl(String url) {
            this.url = url;
        }
        public Frequency getFrequency() {
            return frequency;
        }
        public void setFrequency(Frequency frequency) {
            this.frequency = frequency;
        }
        public ChannelType getChannel() {
            return channel;
        }
        public void setChannel(ChannelType channel) {
            this.channel = channel;
        }
        public ComparisonStrategy getStrategy() {
            return strategy;
        }
        public String getPreviousContent() {
            return previousContent;
        }
        public void setPreviousContent(String previousContent) {
            this.previousContent = previousContent;
        }
        public Instant getLastChecked() {
            return lastChecked;
        }
        public void setLastChecked(Instant lastChecked) {
            this.lastChecked = lastChecked;
        }
    }

    private final Map<UUID, Subscription> subscriptions = new HashMap<>();

    public Subscription create(User user,
                               String url,
                               Frequency freq,
                               ChannelType channel,
                               ComparisonStrategy strategy) {
        Subscription sub = new Subscription(user, url, freq, channel, strategy);
        subscriptions.put(sub.getId(), sub);
        return sub;
    }

    public void delete(UUID subscriptionId) {
        subscriptions.remove(subscriptionId);
    }

    public void modify(UUID subscriptionId, Frequency freq, ChannelType channel) {
        Subscription sub = subscriptions.get(subscriptionId);
        if (sub != null) {
            sub.setFrequency(freq);
            sub.setChannel(channel);
        }
    }

    public Collection<Subscription> listAll() {
        return Collections.unmodifiableCollection(subscriptions.values());
    }
}
