package vocabularyspire;

public final class ChapterMilestones {
    public static final int[] STAGES = {3, 4, 6, 9};
    public static boolean completed(Course course, MasteryProgress progress, int chapters) {
        if (chapters < 1 || course.chapters.size() < chapters) return false;
        for (int i = 0; i < chapters; i++) {
            Chapter chapter = course.chapters.get(i);
            if (progress.masteredCount(chapter) != chapter.words.size()) return false;
        }
        return true;
    }
    private ChapterMilestones() {}
}
