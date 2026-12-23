package vocabularyspire;

import java.util.*;

/** Part of the same durable run transaction as learning rewards. No static run state. */
public final class NotebookState {
    public static final int MAX_CHARGES = 5;
    public static final int GOLD_REWARD = 20;
    public int charges, normalWins;
    public int goldReward;
    public boolean acquired, arrangementRolled, arranged, encountered;
    public String eventRoom;
    public long grantRevision;
    public HashSet<String> credited = new HashSet<String>();
    // Keep the full last review for forced replacement and legacy-save recovery.
    // Null keeps the original book; an empty forced list means a blank book.
    public ArrayList<ExamSession.Question> failedWords;
    public boolean ranked;

    void updateFailures(ActReview review) {
        ranked = false;
        failedWords = new ArrayList<ExamSession.Question>();
        HashSet<String> used = new HashSet<String>();
        for (ExamSession.Question q : review.questions) if (q.answer == 0 && used.add(q.key))
            failedWords.add(q);
    }

    static NotebookState of(JourneyRunSave.State state) {
        if (state.notebook == null) state.notebook = new NotebookState();
        NotebookState book = state.notebook;
        if (book.credited == null) book.credited = new HashSet<String>();
        book.charges = Math.max(0, Math.min(MAX_CHARGES, book.charges));
        book.normalWins = Math.max(0, Math.min(1, book.normalWins));
        return book;
    }
    boolean group(String token, boolean held) {
        if (!credited.add("group:" + token)) return false;
        if (held) charges = Math.min(MAX_CHARGES, charges + 1);
        return true;
    }
    /** 0=ordinary victory, 1=elite/boss victory. Overflow never banks beyond five. */
    boolean victory(String token, int kind, boolean held) {
        if (!credited.add("battle:" + token)) return false;
        if (!held) return true;
        if (kind > 0) charges = Math.min(MAX_CHARGES, charges + 1);
        else if (++normalWins == 2) { normalWins = 0; charges = Math.min(MAX_CHARGES, charges + 1); }
        return true;
    }
    boolean spend() { if (charges <= 0) return false; charges--; return true; }
}
