package vocabularyspire;

import java.util.*;

/** One frozen question per pressured word; these answers never grade the learning book. */
public final class ActReview {
    public int act, index, correct;
    public boolean resultPending;
    public EnemyPressure.Snapshot resultPressure;
    public int failed() { return index - correct; }
    public ArrayList<ExamSession.Question> questions = new ArrayList<ExamSession.Question>();
    public boolean finished() { return index >= questions.size(); }
    public ExamSession.Question current() { return questions.get(index); }
    static ActReview create(int act, Course course, Map<String,Integer> pressure) {
        ActReview review = new ActReview(); review.act = act;
        for (Chapter chapter : course.chapters) for (int i = 0; i < chapter.words.size(); i++) {
            String key = chapter.wordKey(i); Integer errors = pressure.get(key);
            if (errors == null || errors < 2) continue;
            Word word = chapter.words.get(i); ExamSession.Question q = new ExamSession.Question();
            q.key = key; q.english = word.english; q.meaning = word.meaning; review.questions.add(q);
        }
        return review;
    }
    void answer(Map<String,Integer> pressure, boolean yes) {
        if (finished()) return;
        ExamSession.Question q = current(); q.answer = yes ? 1 : 0;
        if (yes) { correct++; pressure.remove(q.key); }
        index++;
    }
}
