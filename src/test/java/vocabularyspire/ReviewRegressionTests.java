package vocabularyspire;

import java.util.*;

/** Reproductions from the 0.8.0 review, rather than implementation-shaped assertions. */
public final class ReviewRegressionTests {
    private static int checks;
    private static void check(boolean ok, String reason) { if (!ok) throw new AssertionError(reason); checks++; }
    private static void replay(int kind, String key, MasteryProgress.Record snapshot, MasteryProgress target) {
        ExamSession.Question q = new ExamSession.Question(); q.key = key; q.answer = 1; q.after = snapshot;
        if (kind == 0) { ExamSession exam = new ExamSession(); exam.questions.add(q); exam.replayGrades(target); }
        else if (kind == 1) { DeathReview exam = new DeathReview(); exam.questions.add(q); exam.replay(target); }
        else if (kind == 2) { LessonSession exam = new LessonSession(); exam.questions.add(q); exam.replay(target); }
        else { ProtectedRestReview review = new ProtectedRestReview(); ProtectedRestReview.Success s = new ProtectedRestReview.Success(); s.key = key; s.after = snapshot; review.successes.add(s); review.replaySuccesses(target); }
    }
    private static void checkpoints() {
        Course course = Course.single("一章", Collections.singletonList(new Word("word", "单词"))); String key = course.chapters.get(0).wordKey(0);
        // Lottery successes no longer carry grades; its error-only journal is
        // checked separately in ExamAccountingTests.
        for (int kind = 1; kind < 4; kind++) {
            MasteryProgress p = new MasteryProgress(); for (int n = 0; n < 3; n++) p.answer(key, true);
            MasteryProgress.Record old = p.get(key); p.answer(key, false); p.answer(key, true); p.answer(key, false);
            MasteryProgress.Record recent = p.get(key); replay(kind, key, old, p);
            check(p.get(key).forgotten == recent.forgotten && p.get(key).remembered == recent.remembered, "old checkpoint must not erase newer correct/error totals, route " + kind);
            check(p.get(key).streak == 0 && p.get(key).failureStreak == 1, "old checkpoint must not resurrect mastered streak or reset newer mistake chain, route " + kind);
            check(p.get(key).passed && p.get(key).passErrors == 0, "immutable first pass survives stale replay, route " + kind);

            MasteryProgress clean = new MasteryProgress(); replay(kind, key, old, clean);
            check(clean.get(key).streak == 3 && clean.get(key).remembered == 3, "newer checkpoint still recovers an unsaved grade, route " + kind);
            clean.resetStreaks(course); replay(kind, key, old, clean);
            check(clean.get(key).streak == 0 && clean.get(key).remembered == 3, "equal-counter replay cannot undo explicit relearning reset, route " + kind);

            MasteryProgress.Record conflicting = recent.copy(); conflicting.remembered = 1; conflicting.forgotten = 100;
            replay(kind, key, conflicting, p);
            check(p.get(key).remembered == recent.remembered && p.get(key).forgotten == recent.forgotten, "incomparable old histories cannot overwrite a newer counter, route " + kind);
        }
        MasteryProgress p = new MasteryProgress(); p.answer(key, false); MasteryProgress.Record saved = MasteryProgress.graded(p.get(key), false);
        p.restoreCheckpoint(key, saved); p.restoreCheckpoint(key, saved);
        check(p.get(key).forgotten == 2 && p.get(key).failureStreak == 2, "replayed newer miss counts exactly once");
        MasteryProgress.Record before = p.get(key); p.answer(key, true); p.restore(key, before);
        check(p.get(key).remembered == 0 && p.get(key).failureStreak == 2, "ordinary failed-save rollback remains exact");
    }
    private static void delimiters() throws Exception {
        List<Word> csv = WordLists.parse("\"look up\",\"查阅\t查找\"\n\"take off\",\"起飞\"\n");
        check(csv.size() == 2 && csv.get(0).english.equals("look up") && csv.get(0).meaning.equals("查阅\t查找"), "quoted tab in headerless CSV meaning is content, not delimiter");
        List<Word> english = WordLists.parse("\"a\tb\",\"中文\"\n");
        check(english.get(0).english.equals("a\tb"), "quoted tab in first CSV field is content");
        List<Word> tsv = WordLists.parse("\"one,two\"\t\"一，二\"\n");
        check(tsv.get(0).english.equals("one,two") && tsv.get(0).meaning.equals("一，二"), "quoted comma in TSV is content");
        List<Word> multiline = WordLists.parse("# comment with tab\tand comma,\n\n\"line\nword\",\"释义\t说明\"\n");
        check(multiline.get(0).english.equals("line\nword"), "comments and multiline quotes do not confuse delimiter detection");
        List<Word> normal = WordLists.parse("word\tmeaning\nnormal\t普通\n");
        check(normal.size() == 1 && normal.get(0).english.equals("normal"), "normal TSV header still works");
    }
    public static void run() throws Exception { checkpoints(); delimiters(); System.out.println("PASS: " + checks + " stale checkpoint / relearning / quoted delimiter regression checks"); }
    public static void main(String[] args) throws Exception { if (args.length == 0) run(); else if (args[0].equals("checkpoint")) checkpoints(); else delimiters(); }
}
