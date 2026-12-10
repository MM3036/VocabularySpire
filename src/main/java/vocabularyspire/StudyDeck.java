package vocabularyspire;

import java.util.*;

/** Uses its own RNG, never the game's RNG. Random mode is a shuffled cycle. */
public final class StudyDeck {
    private final List<Word> words;
    private final List<Integer> shuffled = new ArrayList<Integer>();
    private final Random random;
    private int cursor, randomCursor;
    private int previousRandom = -1;

    public StudyDeck(List<Word> words, int cursor, Random random) {
        if (words.isEmpty()) throw new IllegalArgumentException("empty deck");
        this.words = new ArrayList<Word>(words);
        this.cursor = Math.floorMod(cursor, words.size());
        this.random = random;
    }

    public Word next(boolean sequential) {
        if (sequential) {
            Word word = words.get(cursor);
            cursor = (cursor + 1) % words.size();
            return word;
        }
        if (shuffled.isEmpty() || randomCursor == shuffled.size()) {
            shuffled.clear();
            for (int i = 0; i < words.size(); i++) shuffled.add(i);
            Collections.shuffle(shuffled, random);
            if (words.size() > 1 && shuffled.get(0) == previousRandom) Collections.swap(shuffled, 0, 1);
            randomCursor = 0;
        }
        previousRandom = shuffled.get(randomCursor++);
        return words.get(previousRandom);
    }

    public int cursor() { return cursor; }
    public void restoreCursor(int cursor) { this.cursor = Math.floorMod(cursor, words.size()); }
    public int size() { return words.size(); }
}
