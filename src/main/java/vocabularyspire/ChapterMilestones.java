package vocabularyspire;

import java.util.function.Predicate;

public final class ChapterMilestones {
    public static final int[] STAGES = {3, 4, 6, 9};
    public static boolean completed(Course course, MasteryProgress progress, int chapters) {
        return completed(course, progress::mastered, chapters);
    }
    static boolean completed(Course course, Predicate<String> mastered, int chapters) {
        return chapters > 0 && completedCount(course, mastered, chapters) >= chapters;
    }

    static int completedCount(Course course, Predicate<String> mastered, int limit) {
        int complete = 0;
        for (Chapter chapter : course.chapters) {
            boolean allMastered = true;
            for (int i = 0; i < chapter.words.size(); i++) {
                if (!mastered.test(chapter.wordKey(i))) {
                    allMastered = false;
                    break;
                }
            }
            if (allMastered && ++complete == limit) break;
        }
        return complete;
    }
    private ChapterMilestones() {}
}
