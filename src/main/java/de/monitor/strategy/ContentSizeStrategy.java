package main.java.de.monitor.strategy;

public class ContentSizeStrategy implements ComparisonStrategy {

    @Override
    public boolean hasChanged(String oldContent, String newContent) {
        return oldContent.length() != newContent.length(); // wenn != dann true also dass sich was verändert hat
    }
}
