package de.monitor.comparison;

/**
 * Cheapest and most lenient strategy: the page counts as changed only if the length of its
 * content changed. Useful for pages with dynamic values (timestamps, counters) of fixed width.
 */
public class ContentSizeStrategy implements ComparisonStrategy {

    @Override
    public boolean hasChanged(String oldContent, String newContent) {
        return length(oldContent) != length(newContent);
    }

    private static int length(String content) {
        return content == null ? 0 : content.length();
    }
}
