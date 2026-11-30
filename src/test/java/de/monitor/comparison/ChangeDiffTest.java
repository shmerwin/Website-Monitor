package de.monitor.comparison;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ChangeDiffTest {

    @Test
    void showsChangedTextLines() {
        ChangeDiff diff = ChangeDiff.between(
                "<h1>Exams</h1><p>Results: not yet available</p><p>Contact: office</p>",
                "<h1>Exams</h1><p>Results: online now</p><p>Contact: office</p>");

        assertThat(diff.summary()).isEqualTo("1 line added, 1 removed");
        assertThat(diff.unifiedDiff())
                .contains("-Results: not yet available")
                .contains("+Results: online now")
                .contains(" Exams") // unchanged context line
                .doesNotContain("--- before");
    }

    @Test
    void countsAddedLines() {
        ChangeDiff diff = ChangeDiff.between("<li>A</li>", "<li>A</li><li>B</li><li>C</li>");

        assertThat(diff.summary()).isEqualTo("2 lines added, 0 removed");
    }

    @Test
    void fallsBackToHtmlWhenOnlyMarkupChanged() {
        ChangeDiff diff = ChangeDiff.between("<p class=\"old\">Same</p>", "<p class=\"new\">Same</p>");

        assertThat(diff.summary()).startsWith("Only the HTML changed");
        assertThat(diff.unifiedDiff()).contains("+<p class=\"new\">Same</p>");
    }

    @Test
    void truncatesHugeDiffs() {
        String before = "<p>old</p>".repeat(1);
        StringBuilder after = new StringBuilder();
        for (int i = 0; i < 5_000; i++) {
            after.append("<p>new line number ").append(i).append("</p>");
        }

        ChangeDiff diff = ChangeDiff.between(before, after.toString());

        assertThat(diff.unifiedDiff().length()).isLessThan(ChangeDiff.MAX_DIFF_LENGTH + 100);
        assertThat(diff.unifiedDiff()).endsWith("(diff truncated)");
    }
}
