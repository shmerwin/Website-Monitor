package de.monitor.comparison;

/**
 * The comparison strategies a subscription can choose from. Stored by name in the database, so
 * the strategy objects themselves never need to be persisted.
 */
public enum ComparisonMode {

    /** Any change in the raw HTML. */
    HTML(new HtmlContentStrategy()),
    /** Only changes to the visible text. */
    TEXT(new TextContentStrategy()),
    /** Only changes to the content length. */
    SIZE(new ContentSizeStrategy());

    private final ComparisonStrategy strategy;

    ComparisonMode(ComparisonStrategy strategy) {
        this.strategy = strategy;
    }

    public ComparisonStrategy strategy() {
        return strategy;
    }
}
