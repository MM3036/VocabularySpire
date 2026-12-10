package vocabularyspire;

/** First form upgrade requires completing the whole first imported chapter. */
public final class FirstChapterGoal {
    public static int required(Course course) { return course.chapters.isEmpty() ? 0 : course.chapters.get(0).words.size(); }

    public static int mastered(Course course, MasteryProgress progress) {
        if (course.chapters.isEmpty()) return 0;
        Chapter first = course.chapters.get(0);
        int done = 0;
        for (int i = 0; i < first.words.size(); i++)
            if (progress.mastered(first.wordKey(i))) done++;
        return done;
    }

    public static boolean complete(Course course, MasteryProgress progress) {
        return !course.chapters.isEmpty() && mastered(course, progress) == required(course);
    }
    private FirstChapterGoal() {}
}
