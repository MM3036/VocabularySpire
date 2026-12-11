package vocabularyspire;

import java.util.function.Predicate;

public final class ChapterMilestones {
    public static final int[] STAGES = {3, 4, 6, 9};
    public static boolean completed(Course course, MasteryProgress progress, int chapters) {
        return completed(course, progress::mastered, chapters);
    }
    static boolean completed(Course course, Predicate<String> mastered, int chapters) {
        if (chapters < 1 || course.chapters.size() < chapters) return false;
        for (int i = 0; i < chapters; i++) {
            Chapter chapter = course.chapters.get(i);
            for (int w = 0; w < chapter.words.size(); w++) if (!mastered.test(chapter.wordKey(w))) return false;
        }
        return true;
    }
    private ChapterMilestones() {}
}
