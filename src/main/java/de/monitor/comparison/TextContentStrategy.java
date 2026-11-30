package de.monitor.comparison;

/**
 * Compares only the text of a page: HTML tags are removed before comparing, so changes to
 * markup or attributes alone are ignored.
 */
public class TextContentStrategy implements ComparisonStrategy {

    private static final String HTML_TAG = "<[^>]*>";

    @Override
    public boolean hasChanged(String oldContent, String newContent) {
        return !stripTags(oldContent).equals(stripTags(newContent));
    }

    private static String stripTags(String html) {
        if (html == null) {
            return "";
        }
        return html.replaceAll(HTML_TAG, "");
    }
}
