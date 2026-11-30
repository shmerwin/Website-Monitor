package de.monitor.comparison;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PageTextTest {

    @Test
    void putsBlockElementsOnSeparateLinesEvenInMinifiedHtml() {
        String html = "<html><body><h1>News</h1><p>First   item</p><ul><li>A</li><li>B</li></ul></body></html>";

        assertThat(PageText.lines(html)).containsExactly("News", "First item", "A", "B");
    }

    @Test
    void keepsInlineElementsOnTheSameLine() {
        assertThat(PageText.lines("<p>Read the <a href=\"/x\">full article</a> now</p>"))
                .containsExactly("Read the full article now");
    }

    @Test
    void ignoresScriptsAndStyles() {
        String html = "<p>Hello</p><script>var token = 'abc123';</script><style>p { color: red }</style>";

        assertThat(PageText.lines(html)).containsExactly("Hello");
    }

    @Test
    void handlesEmptyInput() {
        assertThat(PageText.lines(null)).isEmpty();
        assertThat(PageText.lines("  ")).isEmpty();
    }
}
