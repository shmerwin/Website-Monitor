package main.java.de.monitor.service;

import main.java.de.monitor.service.SubscriptionService.Subscription;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class SchedulerService {
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final SubscriptionService subService;
    private final MonitorService monitorService;

    public SchedulerService(SubscriptionService subService, MonitorService monitorService) {
        this.subService = subService;
        this.monitorService = monitorService;
    }

    public void start() {
        // Prüfe alle Subscriptions jede Sekunde (unabhängig von deren Frequency)
        scheduler.scheduleAtFixedRate(
                this::runChecks,
                0,
                1, // Intervall: 1 Sekunde
                TimeUnit.SECONDS
        );
    }

    public void shutdown() {
        scheduler.shutdown();
    }

    private void runChecks() {
        Instant now = Instant.now();
        for (Subscription sub : subService.listAll()) {
            Instant last = sub.getLastChecked();
            long requiredIntervalSec = sub.getFrequency().getSeconds(); // Holt das Intervall der Subscription


            if (last == null || Duration.between(last, now).getSeconds() >= requiredIntervalSec) {
                monitorService.check(sub); // Führe Prüfung durch
                sub.setLastChecked(now);  // Aktualisiere Zeitstempel


                System.out.println("[Scheduler] Prüfung für: " + sub.getUrl()
                        + " | Frequency: " + sub.getFrequency());
            }
        }
    }
}