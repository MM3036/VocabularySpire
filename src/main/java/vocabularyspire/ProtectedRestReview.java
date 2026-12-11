package vocabularyspire;

import java.util.*;

/** A fifteen-question review. Only successful grades are stored; misses merely advance. */
public final class ProtectedRestReview {
    public StudyHealthRules healthRules;
    public static final int TARGET = 15;
    public static final class Prompt { public String key, english, meaning; }
    public static final class Success { public String key; public MasteryProgress.Record after; }
    public String roomKey, stage = "PROMPT", lastKey;
    public int answered, correct;
    public Prompt current;
    public ArrayList<String> bag = new ArrayList<String>();
    public ArrayList<Success> successes = new ArrayList<Success>();
    public boolean active() { return !"DONE".equals(stage); }
    public void start(Course course, MasteryProgress progress, Random random) {
        if (!"PROMPT".equals(stage) || finishIfEmpty(course)) return;
        stage = "QUESTIONS"; next(course, progress, random);
    }
    public void answer(Course course, MasteryProgress progress, boolean remembered, Random random) {
        if (!"QUESTIONS".equals(stage) || answered >= TARGET || current == null) throw new IllegalStateException("当前不能复习");
        if (finishIfEmpty(course)) return;
        MasteryProgress updated = MasteryProgress.from(progress.properties());
        updated.reviewMode(progress.reviewMode());
        if (remembered) {
            updated.answer(current.key, true);
            Success success = new Success(); success.key = current.key; success.after = updated.get(current.key);
            successes.add(success); correct++;
        }
        answered++; lastKey = current.key; current = null;
        if (answered == TARGET) stage = "RESULT"; else next(course, updated, random);
    }
    void finish() {
        stage = "DONE";
        current = null;
        bag.clear();
    }
    private boolean finishIfEmpty(Course course) {
        if (course.totalWords != 0) return false;
        finish();
        return true;
    }
    private void next(Course course, MasteryProgress progress, Random random) {
        LinkedHashMap<String, Word> eligible = new LinkedHashMap<String, Word>();
        for (Chapter chapter : course.chapters) {
            for (int w = 0; w < chapter.words.size(); w++) if (!progress.mastered(chapter.wordKey(w))) eligible.put(chapter.wordKey(w), chapter.words.get(w));
            if (!eligible.isEmpty()) break;
        }
        if (eligible.isEmpty()) for (Chapter chapter : course.chapters) for (int w = 0; w < chapter.words.size(); w++) eligible.put(chapter.wordKey(w), chapter.words.get(w));
        bag.retainAll(eligible.keySet());
        if (bag.isEmpty()) {
            bag.addAll(eligible.keySet()); Collections.shuffle(bag, random);
            if (bag.size() > 1 && bag.get(0).equals(lastKey)) Collections.swap(bag, 0, 1);
        }
        String key = bag.remove(0); Word word = eligible.get(key);
        current = new Prompt(); current.key = key; current.english = word.english; current.meaning = word.meaning;
    }
    public void replaySuccesses(MasteryProgress progress) { for (Success success : successes) progress.restoreCheckpoint(success.key, success.after); }
}
