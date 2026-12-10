package vocabularyspire;

import java.util.*;

/** A shuffled review cycle keeps room challenges usable after the whole book is mastered. */
public final class CompletedCourseReview {
    private final ArrayDeque<MasterySession.Review> bag = new ArrayDeque<MasterySession.Review>();
    private final Random random;
    private String previous;

    public CompletedCourseReview(Random random) { this.random = random; }
    public MasterySession.Review next(Course course) {
        if (bag.isEmpty()) {
            List<MasterySession.Review> reviews = new ArrayList<MasterySession.Review>();
            for (int c = 0; c < course.chapters.size(); c++) {
                Chapter chapter = course.chapters.get(c);
                for (int w = 0; w < chapter.words.size(); w++) reviews.add(new MasterySession.Review(chapter, c, w));
            }
            Collections.shuffle(reviews, random);
            if (reviews.size() > 1 && reviews.get(0).key.equals(previous)) Collections.swap(reviews, 0, 1);
            bag.addAll(reviews);
        }
        MasterySession.Review result = bag.removeFirst(); previous = result.key; return result;
    }
    public void clear() { bag.clear(); previous = null; }
}
