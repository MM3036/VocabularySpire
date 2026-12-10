package vocabularyspire;

import java.util.*;

/** Membership is independent of mastery. Act-review failures precede automatic filler. */
final class NotebookCatalog {
    static final int LIMIT = 16;
    static final class Entry {
        final String key; final Word word; final int errors;
        Entry(String key, Word word, int errors) { this.key = key; this.word = word; this.errors = errors; }
    }
    static List<Entry> fill(Course course, MasteryProgress progress, Set<String> hidden,
                            Random random, List<Entry> previous) {
        LinkedHashMap<String, Entry> eligible = new LinkedHashMap<String, Entry>();
        ArrayList<Entry> wrong = new ArrayList<Entry>(), rest = new ArrayList<Entry>();
        for (Chapter chapter : course.chapters) for (int w = 0; w < chapter.words.size(); w++) {
            String key = chapter.wordKey(w);
            if (!hidden.contains(key) && !eligible.containsKey(key))
                eligible.put(key, new Entry(key, chapter.words.get(w), progress.get(key).forgotten));
        }
        for (Entry entry : eligible.values()) if (entry.errors > 0) wrong.add(entry);
        // Stable ties preserve course/part order; no lexical "10 before 2" count sorting.
        Collections.sort(wrong, (a,b) -> Integer.compare(b.errors, a.errors));
        ArrayList<Entry> result = new ArrayList<Entry>(); HashSet<String> used = new HashSet<String>();
        for (Entry entry : wrong) { result.add(entry); used.add(entry.key); if (result.size() == LIMIT) return result; }
        // Keep already displayed random filler stable when just one word is hidden.
        if (previous != null) for (Entry old : previous) {
            Entry entry = eligible.get(old.key);
            if (entry != null && entry.errors == 0 && used.add(entry.key)) result.add(entry);
            if (result.size() == LIMIT) return result;
        }
        for (Entry entry : eligible.values()) if (!used.contains(entry.key)) rest.add(entry);
        Collections.shuffle(rest, random);
        for (Entry entry : rest) { result.add(entry); if (result.size() == LIMIT) break; }
        return result;
    }
    static int hiddenCount(Course course, Set<String> hidden) {
        HashSet<String> active = new HashSet<String>();
        for (Chapter chapter : course.chapters) for (int i = 0; i < chapter.words.size(); i++) active.add(chapter.wordKey(i));
        int count = 0;
        for (String key : hidden) if (active.contains(key)) count++;
        return count;
    }
    static List<Entry> failed(List<ExamSession.Question> questions, MasteryProgress progress) {
        ArrayList<Entry> result = new ArrayList<Entry>();
        // A new review can force previously hidden mistakes back into this result.
        for (ExamSession.Question q : questions) {
            result.add(new Entry(q.key, new Word(q.english, q.meaning), progress.get(q.key).forgotten));
            if (result.size() == LIMIT) break;
        }
        return result;
    }

    /**
     * Keep failed cross-act words first, then fill the remaining notebook rows
     * from the current ranked catalog when the failed list has fewer than 16.
     * Forced failures intentionally bypass hidden visibility; only automatic
     * filler obeys the durable hidden set.
     */
    static List<Entry> failed(List<ExamSession.Question> questions, Course course, MasteryProgress progress,
                              Set<String> hidden, Random random) {
        ArrayList<Entry> result = new ArrayList<Entry>(failed(questions, progress));
        HashSet<String> used = new HashSet<String>();
        for (Entry entry : result) used.add(entry.key);
        if (result.size() == LIMIT) return result;
        for (Entry entry : fill(course, progress, hidden, random, null)) {
            if (used.add(entry.key)) {
                result.add(entry);
                if (result.size() == LIMIT) break;
            }
        }
        return result;
    }
    private NotebookCatalog() {}
}
