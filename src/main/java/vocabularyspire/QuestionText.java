package vocabularyspire;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.utils.Align;
import java.util.*;

/** Measured answer pagination at the chosen reading size, never a fit-to-tiny-font fallback.
 * Leaves font scale/color untouched and preserves every UTF-16 code point in page order. */
final class QuestionText {
    private QuestionText() {}
    static List<String> pages(BitmapFont font, String text, float width, float height) {
        if (text.isEmpty()) return Collections.singletonList("");
        List<String> pages = new ArrayList<String>();
        GlyphLayout layout = new GlyphLayout();
        int start = 0, remaining = text.codePointCount(0, text.length());
        while (remaining > 0) {
            int fitting = 0, trial = 1;
            while (fits(font, layout, text, start, trial, width, height)) {
                fitting = trial;
                if (trial == remaining) break;
                trial = (int)Math.min((long)remaining, 2L * trial);
            }
            if (fitting < trial) {
                int low = fitting + 1, high = trial - 1;
                while (low <= high) {
                    int middle = low + (high-low)/2;
                    if (fits(font, layout, text, start, middle, width, height)) { fitting = middle; low = middle + 1; }
                    else high = middle - 1;
                }
            }
            // Even a missing/oversized glyph must not stall pagination.
            fitting = Math.max(1, fitting);
            int end = text.offsetByCodePoints(start, fitting);
            if (fitting < remaining) {
                int earliest = text.offsetByCodePoints(start, Math.max(1, fitting * 2 / 3));
                for (int boundary = end; boundary >= earliest;) {
                    int cp = text.codePointBefore(boundary);
                    if (Character.isWhitespace(cp) || "，。；、！？,.;:!?".indexOf(cp) >= 0) { end = boundary; break; }
                    boundary -= Character.charCount(cp);
                }
            }
            String page = text.substring(start, end);
            pages.add(page); remaining -= page.codePointCount(0, page.length()); start = end;
        }
        return Collections.unmodifiableList(pages);
    }
    private static boolean fits(BitmapFont font, GlyphLayout layout, String text, int start, int count, float width, float height) {
        int end = text.offsetByCodePoints(start, count);
        layout.setText(font, text.substring(start, end), Color.WHITE, width, Align.center, true);
        return layout.width <= width + .1f && layout.height <= height + .1f;
    }
}
