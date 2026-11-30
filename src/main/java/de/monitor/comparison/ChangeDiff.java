package de.monitor.comparison;

import com.github.difflib.DiffUtils;
import com.github.difflib.UnifiedDiffUtils;
import com.github.difflib.patch.AbstractDelta;
import com.github.difflib.patch.Patch;

import java.util.List;

/**
 * Line-based diff between two versions of a page, in the familiar unified diff format
 * ({@code -} removed line, {@code +} added line, {@code @@} position).
 *
 * <p>The diff is computed on the visible text first. If the text is identical (e.g. only an
 * attribute changed and the subscription uses HTML mode), it falls back to the raw HTML lines.
 *
 * @param summary     short human-readable description, e.g. "3 lines added, 1 removed"
 * @param unifiedDiff the diff itself, possibly truncated for very large changes
 */
public record ChangeDiff(String summary, String unifiedDiff) {

    private static final int CONTEXT_LINES = 2;
    /** Keeps the history readable and the database small even if a whole page is replaced. */
    static final int MAX_DIFF_LENGTH = 20_000;

    public static ChangeDiff between(String oldHtml, String newHtml) {
        List<String> oldLines = PageText.lines(oldHtml);
        List<String> newLines = PageText.lines(newHtml);
        boolean textChanged = !oldLines.equals(newLines);
        if (!textChanged) {
            oldLines = rawLines(oldHtml);
            newLines = rawLines(newHtml);
        }

        Patch<String> patch = DiffUtils.diff(oldLines, newLines);
        int added = 0;
        int removed = 0;
        for (AbstractDelta<String> delta : patch.getDeltas()) {
            added += delta.getTarget().size();
            removed += delta.getSource().size();
        }

        String summary;
        if (textChanged) {
            summary = describe(added, removed);
        } else if (!patch.getDeltas().isEmpty()) {
            summary = "Only the HTML changed (" + describe(added, removed) + ")";
        } else {
            summary = "Only whitespace changed";
        }
        return new ChangeDiff(summary, format(oldLines, patch));
    }

    private static String format(List<String> oldLines, Patch<String> patch) {
        List<String> unified = UnifiedDiffUtils.generateUnifiedDiff("before", "after", oldLines, patch, CONTEXT_LINES);
        // The first two lines are the "--- before" / "+++ after" file headers, which add nothing here.
        String diff = String.join("\n", unified.subList(Math.min(2, unified.size()), unified.size()));
        if (diff.length() > MAX_DIFF_LENGTH) {
            int cut = diff.lastIndexOf('\n', MAX_DIFF_LENGTH);
            diff = diff.substring(0, cut > 0 ? cut : MAX_DIFF_LENGTH) + "\n... (diff truncated)";
        }
        return diff;
    }

    private static List<String> rawLines(String html) {
        return html == null ? List.of() : html.lines().toList();
    }

    private static String describe(int added, int removed) {
        return plural(added, "line") + " added, " + removed + " removed";
    }

    private static String plural(int count, String word) {
        return count + " " + word + (count == 1 ? "" : "s");
    }
}
