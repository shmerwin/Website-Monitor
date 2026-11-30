package de.monitor.web;

import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Splits a stored unified diff into lines with a CSS class each, so the template can color added
 * and removed lines. Used in templates as {@code ${@diffView.lines(change.diff)}}.
 */
@Component
public class DiffView {

    public record Line(String text, String cssClass) {
    }

    public List<Line> lines(String unifiedDiff) {
        if (unifiedDiff == null || unifiedDiff.isEmpty()) {
            return List.of();
        }
        return unifiedDiff.lines().map(DiffView::toLine).toList();
    }

    private static Line toLine(String line) {
        if (line.startsWith("@@")) {
            return new Line(line, "hunk");
        }
        if (line.startsWith("+")) {
            return new Line(line, "added");
        }
        if (line.startsWith("-")) {
            return new Line(line, "removed");
        }
        return new Line(line, "context");
    }
}
