package de.monitor.comparison;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ComparisonStrategyTest {

    @Nested
    class Html {
        private final ComparisonStrategy strategy = new HtmlContentStrategy();

        @Test
        void detectsMarkupOnlyChange() {
            assertThat(strategy.hasChanged("<p>Hi</p>", "<p class=\"x\">Hi</p>")).isTrue();
        }

        @Test
        void identicalContentIsUnchanged() {
            assertThat(strategy.hasChanged("<p>Hi</p>", "<p>Hi</p>")).isFalse();
        }
    }

    @Nested
    class Text {
        private final ComparisonStrategy strategy = new TextContentStrategy();

        @Test
        void ignoresMarkupOnlyChange() {
            assertThat(strategy.hasChanged("<p>Hi</p>", "<p class=\"x\">Hi</p>")).isFalse();
        }

        @Test
        void detectsTextChange() {
            assertThat(strategy.hasChanged("<p>Hi</p>", "<p>Bye</p>")).isTrue();
        }

        @Test
        void handlesMissingContent() {
            assertThat(strategy.hasChanged(null, "<p>Hi</p>")).isTrue();
            assertThat(strategy.hasChanged(null, null)).isFalse();
        }
    }

    @Nested
    class Size {
        private final ComparisonStrategy strategy = new ContentSizeStrategy();

        @Test
        void ignoresChangeWithSameLength() {
            assertThat(strategy.hasChanged("12:00", "12:01")).isFalse();
        }

        @Test
        void detectsChangedLength() {
            assertThat(strategy.hasChanged("short", "much longer")).isTrue();
        }
    }
}
