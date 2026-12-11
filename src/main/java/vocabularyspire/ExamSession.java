package vocabularyspire;

import java.util.*;
import java.util.function.Predicate;

/** A fixed 20-question sample and one fixed lottery roll, persisted before play. */
public final class ExamSession {
    public static final class Question {
        public String key, english, meaning;
        public boolean wasMastered;
        public int answer = -1;
        public MasteryProgress.Record after;
    }
    public String battleKey, stage = "CARD", cardToken, cardId, cardName, stat;
    public int cardIndex = -1, index, correct, roll, delta, afterDamage, afterBlock, afterSuccesses, pityBonus;
    public StudyHealthRules healthRules;
    // Nullable so old checkpoints and explicit 0% remain distinguishable.
    public Integer initialFailurePercent;
    public boolean effectPrepared;
    public ArrayList<Question> questions = new ArrayList<Question>();

    public static int[] poolCounts(Course course, MasteryProgress progress) {
        int[] counts = new int[2];
        for (Chapter chapter : course.chapters) for (int i = 0; i < chapter.words.size(); i++)
            counts[progress.mastered(chapter.wordKey(i)) ? 1 : 0]++;
        return counts;
    }

    public static ExamSession create(String battle, Course course, MasteryProgress progress, Random random) {
        return create(battle, course, progress, random, ExamRules.DEFAULT_INITIAL_FAILURE_PERCENT);
    }

    public static ExamSession create(String battle, Course course, MasteryProgress progress, Random random, int initialFailurePercent) {
        return create(battle, course, progress::mastered, random, initialFailurePercent);
    }
    static ExamSession create(String battle, Course course, Predicate<String> mastered, Random random, int initialFailurePercent) {
        List<Question> known = new ArrayList<Question>(), unknown = new ArrayList<Question>();
        for (Chapter chapter : course.chapters) for (int i = 0; i < chapter.words.size(); i++) {
            Word word = chapter.words.get(i); Question q = new Question();
            q.key = chapter.wordKey(i); q.english = word.english; q.meaning = word.meaning;
            q.wasMastered = mastered.test(q.key);
            (q.wasMastered ? known : unknown).add(q);
        }
        if (known.isEmpty() && unknown.isEmpty()) throw new IllegalArgumentException("本局学习范围没有可用词条，考试机会保留");
        Collections.shuffle(known, random); Collections.shuffle(unknown, random);
        ExamSession exam = new ExamSession(); exam.battleKey = battle;
        exam.initialFailurePercent = ExamRules.clampInitial(initialFailurePercent);
        int a = Math.min(10, known.size()), b = Math.min(10, unknown.size());
        exam.questions.addAll(known.subList(0, a)); exam.questions.addAll(unknown.subList(0, b));
        ArrayList<Question> remaining = new ArrayList<Question>();
        remaining.addAll(known.subList(a, known.size())); remaining.addAll(unknown.subList(b, unknown.size()));
        Collections.shuffle(remaining, random);
        for (Question q : remaining) { if (exam.questions.size() == 20) break; exam.questions.add(q); }
        ArrayList<Question> all = new ArrayList<Question>(); all.addAll(known); all.addAll(unknown);
        while (exam.questions.size() < 20) {
            Question source = all.get(random.nextInt(all.size())), q = new Question();
            q.key = source.key; q.english = source.english; q.meaning = source.meaning; q.wasMastered = source.wasMastered;
            exam.questions.add(q); // Never share answer/grade fields between repeated occurrences.
        }
        Collections.shuffle(exam.questions, random); exam.roll = random.nextInt(100);
        return exam;
    }

    public int initialFailurePercent() {
        return initialFailurePercent == null ? ExamRules.DEFAULT_INITIAL_FAILURE_PERCENT : ExamRules.clampInitial(initialFailurePercent);
    }
    public int failurePercent() { return Math.max(0, ExamRules.failurePercent(correct, initialFailurePercent()) - pityBonus); }
    public int outcome() { return roll >= failurePercent() ? 1 : correct < 10 ? -1 : 0; }

    public boolean active() { return !stage.equals("DONE") && !stage.equals("CANCELLED"); }
    public boolean questionsDone() { return index == 20; }
    public Question current() { return questions.get(index); }
    public boolean hasRecordedFailures() { for (Question q : questions) if (q.answer == 0 && q.after != null) return true; return false; }

    public void answer(MasteryProgress progress, boolean remembered) {
        if (!stage.equals("QUESTIONS") || index >= 20) throw new IllegalStateException("当前不能答题");
        Question q = current();
        if (q.answer != -1) throw new IllegalStateException("这题已经作答");
        if (remembered) correct++;
        // Lottery successes affect only this exam's score, never learning credit.
        // Failed checks still reset mastery and contribute to ordinary error rules.
        q.answer = remembered ? 1 : 0;
        q.after = remembered ? null : progress.gradeRecord(progress.get(q.key), false);
        index++;
    }

    public void replayGrades(MasteryProgress progress) {
        // Also ignore successful-grade snapshots from an older in-flight exam.
        for (Question q : questions) if (q.answer == 0 && q.after != null) progress.restoreCheckpoint(q.key, q.after);
    }
}
