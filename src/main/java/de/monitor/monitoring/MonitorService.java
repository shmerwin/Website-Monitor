package de.monitor.monitoring;

import de.monitor.subscription.Subscription;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Checks a subscribed page for changes and informs all registered {@link ChangeListener}s
 * when the page changed (the "subject" in the Observer pattern).
 */
public class MonitorService {

    private static final Logger log = LoggerFactory.getLogger(MonitorService.class);

    private final PageFetcher fetcher;
    private final Clock clock;
    // Copy-on-write so listeners can be added while a check is running on another thread.
    private final List<ChangeListener> listeners = new CopyOnWriteArrayList<>();

    public MonitorService(PageFetcher fetcher, Clock clock) {
        this.fetcher = fetcher;
        this.clock = clock;
    }

    public void addListener(ChangeListener listener) {
        listeners.add(listener);
    }

    public void removeListener(ChangeListener listener) {
        listeners.remove(listener);
    }

    /**
     * Fetches the page of the subscription and compares it with the previous content.
     *
     * <p>The first successful check only stores a baseline. If the page cannot be loaded, the
     * check is skipped and the previous content is kept, so an outage is not reported as a change.
     */
    public void check(Subscription subscription) {
        String url = subscription.getUrl();
        Instant now = clock.instant();
        subscription.setLastChecked(now);

        String currentContent;
        try {
            currentContent = fetcher.fetch(url);
        } catch (FetchException e) {
            log.warn("Skipping check of {}: {}", url, e.getMessage());
            return;
        }

        String previousContent = subscription.getPreviousContent();
        if (previousContent == null) {
            subscription.setPreviousContent(currentContent);
            log.info("Stored initial content of {}", url);
            return;
        }

        if (subscription.getStrategy().hasChanged(previousContent, currentContent)) {
            subscription.setPreviousContent(currentContent);
            ChangeEvent change = new ChangeEvent(url, now, "Change detected at " + now);
            log.info("Change detected on {}", url);
            notifyListeners(subscription, change);
        } else {
            log.debug("No change on {}", url);
        }
    }

    private void notifyListeners(Subscription subscription, ChangeEvent change) {
        for (ChangeListener listener : listeners) {
            listener.onChange(subscription, change);
        }
    }
}
