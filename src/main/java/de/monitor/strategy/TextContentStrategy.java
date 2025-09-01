package main.java.de.monitor.strategy;

public class TextContentStrategy implements ComparisonStrategy {

    @Override
    public boolean hasChanged(String oldContent, String newContent) {

        if (oldContent == null) {
            return false;
        }
        String oldText = stripTags(oldContent);
        String newText = stripTags(newContent);
        return !oldText.equals(newText);
    }

    private String stripTags(String s) {
        if (s == null) {
            return "";
        }
        return s.replaceAll("<[^>]*>", "");
    }
}
