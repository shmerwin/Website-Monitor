package de.monitor.comparison;

/**
 * Compares only the visible text of a page (see {@link PageText}), so changes to markup,
 * attributes, scripts or styles alone are ignored.
 */
public class TextContentStrategy implements ComparisonStrategy {

    @Override
    public boolean hasChanged(String oldContent, String newContent) {
        return !PageText.lines(oldContent).equals(PageText.lines(newContent));
    }
}
