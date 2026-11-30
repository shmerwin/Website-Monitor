package de.monitor.comparison;

import java.util.Objects;

/**
 * Strictest strategy: any difference in the raw HTML counts as a change, including markup,
 * attributes and whitespace.
 */
public class HtmlContentStrategy implements ComparisonStrategy {

    @Override
    public boolean hasChanged(String oldContent, String newContent) {
        return !Objects.equals(oldContent, newContent);
    }
}
