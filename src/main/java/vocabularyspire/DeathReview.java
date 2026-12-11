package vocabularyspire;

import java.util.*;
import java.util.function.Predicate;

/** The mastered pool is frozen at death; misses do not remove questions mid-check. */
public final class DeathReview {
    public StudyHealthRules healthRules;
    public static final int MAX_QUESTIONS = 100;
    public static final String TITLE = "恩？刘晓燕";
    public static final String FAILURE_DIALOGUE = "回家吧孩子，我就没指望你能考过";
    public static final String SUCCESS_DIALOGUE = "哈巴得啦嘛嘿";
    public static final String REVIVE_OPTION = "三气归来...我还不能死我要再战";
    public static final String DEPART_OPTION = "若是刚炼成的春秋蝉有效，来生还是要做邪魔！";
    public String dialogue() { return revivalPercent > 0 ? SUCCESS_DIALOGUE : FAILURE_DIALOGUE; }
    public String battleKey, stage = "QUESTIONS";
    public int index, correct, revivalPercent;
    public long resultRevision;
    public boolean declined;
    public ArrayList<ExamSession.Question> questions = new ArrayList<ExamSession.Question>();
    public static DeathReview create(String battle, Course course, MasteryProgress progress, Random random) {
        return create(battle, course, progress::mastered, random);
    }
    static DeathReview create(String battle, Course course, Predicate<String> mastered, Random random) {
        DeathReview review = new DeathReview(); review.battleKey = battle;
        for (Chapter chapter : course.chapters) for (int i = 0; i < chapter.words.size(); i++) {
            String key = chapter.wordKey(i);
            if (!mastered.test(key)) continue;
            Word word = chapter.words.get(i); ExamSession.Question q = new ExamSession.Question();
            q.key = key; q.english = word.english; q.meaning = word.meaning; q.wasMastered = true;
            review.questions.add(q);
        }
        Collections.shuffle(review.questions, random);
        if (review.questions.size() > MAX_QUESTIONS) review.questions.subList(MAX_QUESTIONS, review.questions.size()).clear();
        return review;
    }
    /** Keep completed results intact; limit only an unfinished older-version check. */
    public boolean limitUnfinished() {
        if (!"QUESTIONS".equals(stage) || questions.size() <= MAX_QUESTIONS) return false;
        questions.subList(MAX_QUESTIONS, questions.size()).clear(); index = Math.min(index, MAX_QUESTIONS);
        correct = 0;
        for (int i = 0; i < index; i++) if (questions.get(i).answer == 1) correct++;
        if (finished()) { revivalPercent = revivalPercent(correct, questions.size()); stage = "RESULT"; }
        return true;
    }
    public boolean active() { return !"DONE".equals(stage); }
    public boolean finished() { return index == questions.size(); }
    public ExamSession.Question current() { return questions.get(index); }
    public void answer(MasteryProgress progress, boolean yes) {
        if (!"QUESTIONS".equals(stage) || finished()) throw new IllegalStateException("当前不能答题");
        ExamSession.Question q = current(); MasteryProgress.Record record = progress.gradeRecord(progress.get(q.key), yes);
        if (yes) correct++;
        q.answer = yes ? 1 : 0; q.after = record; index++;
    }
    public void replay(MasteryProgress progress) {
        for (ExamSession.Question q : questions) if (q.answer != -1 && q.after != null) progress.restoreCheckpoint(q.key, q.after);
    }
    public static int revivalPercent(int correct, int total) {
        if (total <= 0 || correct < 0 || correct > total) return 0;
        if (correct == total) return 30;
        if ((long) correct * 100 >= (long) total * 90) return 20;
        if ((long) correct * 100 >= (long) total * 80) return 10;
        return 0;
    }
    public static int revivalHp(int maxHp, int percent) { return maxHp <= 0 || percent <= 0 ? 0 : Math.max(1, (int) ((long) maxHp * percent / 100)); }
}
