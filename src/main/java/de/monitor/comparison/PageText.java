package de.monitor.comparison;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.TextNode;

import java.util.List;

/**
 * Extracts the visible text of an HTML page as a list of lines, which is what users care about
 * when they ask "what changed?".
 *
 * <p>Uses jsoup instead of a regular expression, so the content of {@code <script>} and
 * {@code <style>} (e.g. per-request tokens) is ignored and block elements end up on separate
 * lines even when the HTML itself is minified into one line.
 */
public final class PageText {

    private static final String IGNORED = "script, style, noscript, template, svg";
    private static final String BLOCKS = "p, div, section, article, header, footer, nav, aside, main, "
            + "h1, h2, h3, h4, h5, h6, li, dt, dd, tr, td, th, pre, blockquote, figcaption, form, table";

    private PageText() {
    }

    public static List<String> lines(String html) {
        if (html == null || html.isBlank()) {
            return List.of();
        }
        Document document = Jsoup.parse(html);
        document.select(IGNORED).remove();
        document.select("br").forEach(br -> br.replaceWith(new TextNode("\n")));
        for (Element block : document.select(BLOCKS)) {
            block.prependChild(new TextNode("\n"));
            block.appendChild(new TextNode("\n"));
        }
        return document.body().wholeText().lines()
                .map(line -> line.replaceAll("\\s+", " ").strip())
                .filter(line -> !line.isEmpty())
                .toList();
    }
}
