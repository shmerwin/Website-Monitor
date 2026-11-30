package de.monitor.comparison;

/**
 * Decides whether a web page has changed between two fetches (Strategy pattern).
 *
 * <p>Each subscription can use a different strategy, e.g. compare the raw HTML, only the visible
 * text, or just the size of the response. New strategies can be added without touching the code
 * that runs the checks.
 */
public interface ComparisonStrategy {

    /**
     * @param oldContent content from the previous check, may be {@code null} if there is none yet
     * @param newContent content from the current check, may be {@code null}
     * @return {@code true} if the page should be considered changed
     */
    boolean hasChanged(String oldContent, String newContent);
}
