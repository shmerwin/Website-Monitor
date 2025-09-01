package main.java.de.monitor.service;

import main.java.de.monitor.pattern.Subject;
import main.java.de.monitor.pattern.Observer;
import main.java.de.monitor.model.Update;
import main.java.de.monitor.service.SubscriptionService.Subscription;
import main.java.de.monitor.strategy.ComparisonStrategy;

import java.net.URL;
import java.net.URLConnection;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class MonitorService implements Subject {

    private final List<Observer> observers = new ArrayList<>(); // je nachdem wie viele observer wir haben

    @Override
    public void registerObserver(Observer o) {
        observers.add(o);
    }

    @Override
    public void removeObserver(Observer o) {
        observers.remove(o);
    }

    @Override
    public void notifyObservers(Subscription sub, Object event) {

        Update upd = (Update) event;
        for (Observer o : observers) {
            o.onUpdate(sub, upd); // für jeden observer wird onUpdate geschaltet also fall es eins gibt
        }
    }


    public void check(Subscription sub) {
        String url = sub.getUrl();
        String currentHtml = fetchHtml(url);


        if (sub.getPreviousContent() == null) {
            sub.setPreviousContent(currentHtml);
            System.out.println("Initialized content for " + url);
            return;
        }


        ComparisonStrategy strategy = sub.getStrategy();
        boolean changed = strategy.hasChanged(sub.getPreviousContent(), currentHtml);

        if (changed) {

            sub.setPreviousContent(currentHtml);


            Update upd = new Update(
                    url,
                    Instant.now(),
                    "Change detected at " + Instant.now()
            );
            notifyObservers(sub, upd);
        } else {
            System.out.println("No update for " + url);
        }
    }

    private String fetchHtml(String urlString) {
        String content = "";
        try {
            URLConnection connection = new URL(urlString).openConnection();
            Scanner scanner = new Scanner(connection.getInputStream(), "UTF-8");
            scanner.useDelimiter("\\Z");
            if (scanner.hasNext()) {
                content = scanner.next();
            }
            scanner.close();
        } catch (Exception ex) {
            System.err.println("Fehler beim Laden der Website: " + ex.getMessage());
        }
        return content;
    }
}
