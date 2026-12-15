package vocabularyspire;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

public final class Chapter {
    public final String id, name, sourceId;
    public final List<Word> words;
    private final List<String> keys;
    private final Set<String> wordKeys;

    public Chapter(String id, String name, List<Word> words) {
        this(id, name, words, id);
    }

    public Chapter(String id, String name, List<Word> words, String sourceId) {
        if (words == null || words.isEmpty()) throw new IllegalArgumentException("章节不能为空");
        this.id = id; this.sourceId = sourceId;
        this.name = name;
        this.words = Collections.unmodifiableList(new ArrayList<Word>(words));
        List<String> identities = new ArrayList<String>();
        for (Word word : words) identities.add(id + "." + hash(word.english.trim().toLowerCase(Locale.ROOT) + "\u0000" + word.meaning.trim()));
        keys = Collections.unmodifiableList(identities);
        wordKeys = new HashSet<>(identities);
    }

    public String wordKey(int index) {
        return keys.get(index);
    }

    boolean containsWord(String key) {
        return wordKeys.contains(key);
    }

    public static String hash(String text) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            char[] out = new char[bytes.length * 2];
            char[] hex = "0123456789abcdef".toCharArray();
            for (int i = 0; i < bytes.length; i++) { out[i * 2] = hex[(bytes[i] >>> 4) & 15]; out[i * 2 + 1] = hex[bytes[i] & 15]; }
            return new String(out);
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
