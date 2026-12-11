package vocabularyspire;

import java.util.*;
import java.util.function.Predicate;

/** Separate, per-run relics; chapter identities survive part reordering and reimports. */
public final class RiverState {
    public boolean claimed, owned, realm;
    public int charges;
    public HashSet<String> credited = new HashSet<String>();
    public RiverReview review;
    public static RiverState of(JourneyRunSave.State state) {
        if (state.river == null) state.river = new RiverState();
        RiverState r = state.river;
        if (r.credited == null) r.credited = new HashSet<String>();
        r.charges = Math.max(-1, Math.min(3, r.charges));
        return r;
    }
    static Set<String> completed(Course course, MasteryProgress progress) {
        return completed(course, progress::mastered);
    }
    static Set<String> completed(Course course, Predicate<String> mastered) {
        Set<String> ids = new HashSet<String>();
        for (Chapter chapter : course.chapters) {
            int word = 0;
            while (word < chapter.words.size() && mastered.test(chapter.wordKey(word))) word++;
            if (word == chapter.words.size()) ids.add(chapter.id);
        }
        return ids;
    }
    boolean update(Set<String> completed) {
        if (!claimed) {
            if (completed.size() < 13) return false;
            claimed = owned = true; charges = 1; credited.addAll(completed); return true;
        }
        if (!owned) return false; // Destruction is final for this run, not an immediate re-grant loop.
        int before = credited.size(); credited.addAll(completed);
        int added = credited.size() - before;
        if (added == 0) return false;
        charges = Math.min(3, charges + added); return true;
    }
    void settle() {
        if (review == null || !review.finished() || !"QUESTIONS".equals(review.stage)) return;
        if (review.correct < review.questions.size() && --charges < 0) owned = false;
        review.stage = "RESULT";
    }
}
