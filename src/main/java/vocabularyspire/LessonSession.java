package vocabularyspire;
import java.util.*;

/** Fixed, unrestricted vocabulary sample; the two ten-question rounds share one final score. */
public final class LessonSession {
    public StudyHealthRules healthRules;
    public String roomKey, branch, stage = "QUESTIONS";
    public int index, correct, firstCorrect, afterMax, afterHp, hpLoss;
    public boolean grantDone, prepared;
    public long grantRevision, effectRevision;
    public ArrayList<ExamSession.Question> questions = new ArrayList<ExamSession.Question>();
    public static LessonSession create(String room, String branch, Course course, Random random) {
        LessonSession result = new LessonSession(); result.roomKey = room; result.branch = branch;
        if (LessonRelic.GUIDE.equals(branch)) { result.stage = "GIFT"; return result; }
        ArrayList<ExamSession.Question> pool = new ArrayList<ExamSession.Question>();
        for (Chapter chapter : course.chapters) for (int w = 0; w < chapter.words.size(); w++) {
            Word word = chapter.words.get(w); ExamSession.Question q = new ExamSession.Question();
            q.key = chapter.wordKey(w); q.english = word.english; q.meaning = word.meaning; pool.add(q);
        }
        String last = null;
        while (result.questions.size() < 20) {
            Collections.shuffle(pool, random);
            if (pool.size() > 1 && pool.get(0).key.equals(last)) Collections.swap(pool, 0, 1);
            for (ExamSession.Question template : pool) {
                ExamSession.Question q = new ExamSession.Question(); q.key = template.key; q.english = template.english; q.meaning = template.meaning;
                result.questions.add(q); last = q.key; if (result.questions.size() == 20) break;
            }
        }
        return result;
    }
    public boolean active() { return !"DONE".equals(stage) && !"ABORTED".equals(stage); }
    public ExamSession.Question current() { return questions.get(index); }
    public void answer(MasteryProgress progress, boolean yes) {
        if (!"QUESTIONS".equals(stage) || index >= 20) throw new IllegalStateException("当前不能答题");
        ExamSession.Question q = current(); MasteryProgress.Record record = progress.gradeRecord(progress.get(q.key), yes);
        if (yes) correct++;
        q.answer = yes ? 1 : 0; q.after = record; index++;
        if (index == 10) { firstCorrect = correct; stage = "BREAK"; }
    }
    public void replay(MasteryProgress progress) { for (ExamSession.Question q : questions) if (q.after != null) progress.restoreCheckpoint(q.key, q.after); }
    public static int outcome(int correct) { if (correct < 0 || correct > 20) throw new IllegalArgumentException("共20词"); return correct < 10 ? -1 : correct > 10 ? 1 : 0; }
    public void prepare(int maxHp, int hp, boolean healOnGain) {
        int outcome = outcome(correct); afterMax = outcome > 0 ? (int) Math.min(Integer.MAX_VALUE, (long) maxHp + 7) : maxHp;
        hpLoss = outcome < 0 ? hp / 10 : 0;
        afterHp = outcome > 0 && healOnGain ? (int) Math.min(afterMax, (long) hp + 7) : hp - hpLoss;
        prepared = true; stage = "RESULT";
    }
    public String resultText() {
        if (LessonRelic.GUIDE.equals(branch)) return "获得“提分秘籍”。";
        int outcome = outcome(correct);
        return "记住 " + correct + "/20\n" + (outcome < 0 ? "生命 -" + hpLoss : outcome > 0 ? "最大生命 +7" : "不奖不罚");
    }
}
