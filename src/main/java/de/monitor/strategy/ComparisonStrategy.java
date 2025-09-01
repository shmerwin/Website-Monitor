package main.java.de.monitor.strategy;

public interface ComparisonStrategy {

    boolean hasChanged(String oldContent, String newContent); // Grundmethode
}
