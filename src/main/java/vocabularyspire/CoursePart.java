package vocabularyspire;

import java.util.*;

/** One imported file/archive, with stable identities independent of its list position. */
public final class CoursePart {
    public final String id, name, fingerprint;
    public final boolean scoped;
    public final List<Chapter> chapters;
    public final int totalWords;

    CoursePart(String id, String name, String fingerprint, boolean scoped, List<Chapter> chapters) {
        if (id == null || !id.matches("[0-9a-f]{64}") || fingerprint == null || !fingerprint.matches("[0-9a-f]{64}"))
            throw new IllegalArgumentException("词表标识无效");
        if (chapters.isEmpty()) throw new IllegalArgumentException("词表部分不能为空");
        this.id = id; this.name = cleanName(name); this.fingerprint = fingerprint; this.scoped = scoped;
        this.chapters = Collections.unmodifiableList(new ArrayList<Chapter>(chapters));
        int count = 0; for (Chapter chapter : chapters) count += chapter.words.size(); totalWords = count;
    }
    static String cleanName(String name) {
        String result = name == null ? "" : name.replaceAll("[\\p{Cntrl}]+", " ").trim();
        if (result.isEmpty()) result = "导入词表";
        return result.codePointCount(0, result.length()) > 120 ? result.substring(0, result.offsetByCodePoints(0, 120)) : result;
    }
    static String fingerprint(List<Chapter> chapters) {
        ArrayList<String> chapterKeys = new ArrayList<String>();
        for (Chapter chapter : chapters) {
            ArrayList<String> words = new ArrayList<String>();
            for (Word word : chapter.words) words.add(Chapter.hash(word.english.trim().toLowerCase(Locale.ROOT) + "\u0000" + word.meaning.trim()));
            Collections.sort(words);
            StringBuilder key = new StringBuilder(chapter.sourceId);
            for (String word : words) key.append(':').append(word);
            chapterKeys.add(Chapter.hash(key.toString()));
        }
        Collections.sort(chapterKeys);
        return Chapter.hash(String.join(":", chapterKeys));
    }
}
