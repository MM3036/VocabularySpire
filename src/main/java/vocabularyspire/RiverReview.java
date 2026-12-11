package vocabularyspire;

import java.util.*;
import java.util.function.Predicate;

/** Frozen mastered-only pool; every answer is journaled before the global record is changed. */
public final class RiverReview {
    public String battleKey, stage = "QUESTIONS";
    public int index, correct;
    public ArrayList<ExamSession.Question> questions = new ArrayList<ExamSession.Question>();
    static RiverReview create(String battle, Course course, MasteryProgress progress, Random random) {
        return create(battle, course, progress::mastered, random);
    }
    static RiverReview create(String battle, Course course, Predicate<String> mastered, Random random) {
        RiverReview r = new RiverReview(); r.battleKey = battle;
        Set<String> seen = new HashSet<String>();
        for (Chapter c : course.chapters) for (int i = 0; i < c.words.size(); i++) {
            String key = c.wordKey(i); if (!mastered.test(key) || !seen.add(key)) continue;
            Word word = c.words.get(i); ExamSession.Question q = new ExamSession.Question();
            q.key = key; q.english = word.english; q.meaning = word.meaning; q.wasMastered = true; r.questions.add(q);
        }
        Collections.shuffle(r.questions, random);
        if (r.questions.size() > 10) r.questions.subList(10, r.questions.size()).clear();
        if (r.questions.isEmpty()) r.stage = "DONE";
        return r;
    }
    public boolean finished() { return index >= questions.size(); }
    public boolean active() { return !"DONE".equals(stage); }
    public ExamSession.Question current() { return questions.get(index); }
    void answer(MasteryProgress progress, JourneyRunSave.State next, boolean yes) {
        if (!"QUESTIONS".equals(stage) || finished()) throw new IllegalStateException("当前不能抽查");
        ExamSession.Question q = current(); MasteryProgress.Record before = progress.get(q.key);
        q.after = progress.gradeRecord(before.copy(), yes); q.answer = yes ? 1 : 0;
        if (yes) correct++; index++;
        // Durable exemption: do NOT rebase unrelated, possibly newer ordinary grades.
        JourneyRunSave.ProgressObservation observed = next.observation(q.key);
        observed.failures = q.after.forgotten; observed.remembered = q.after.remembered;
        observed.failureStreak = q.after.failureStreak; observed.masteryStreak = q.after.streak; observed.passed = true;
        next.observation(q.key, observed);
        if (next.isolatedStudy) {
            int streak = next.streak(q.key);
            next.streak(q.key, yes ? Math.min(MasteryProgress.TARGET, Math.max(0, streak) + 1)
                : streak == -Integer.MAX_VALUE ? streak : Math.min(0, streak) - 1);
        }
        if (!yes) {
            int prior = next.runFailures.containsKey(q.key) ? next.runFailures.get(q.key) : 0;
            next.runFailures.put(q.key, prior == Integer.MAX_VALUE ? prior : prior + 1);
            int pressure = next.pressure.containsKey(q.key) ? next.pressure.get(q.key) : 0;
            next.pressure.put(q.key, pressure == Integer.MAX_VALUE ? pressure : pressure + 1);
        }
    }
    void replay(MasteryProgress progress) {
        for (ExamSession.Question q : questions) if (q.answer != -1 && q.after != null) progress.restoreCheckpoint(q.key, q.after);
    }
}
