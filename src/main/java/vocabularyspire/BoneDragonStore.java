package vocabularyspire;

import com.google.gson.Gson;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Persistent collection with one independent qualification counter per run. */
final class BoneDragonStore {
    private static final Gson JSON = new Gson();
    private final File file;
    private Data data;

    BoneDragonStore(File directory) throws IOException {
        file = new File(directory, "bone-dragon.json");
        try {
            data = file.isFile() ? JSON.fromJson(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8), Data.class) : new Data();
            if (data == null || data.entries == null || data.observedRuns == null) throw new IOException("小骨龙存档无效");
        } catch (RuntimeException error) {
            throw new IOException("小骨龙存档无法读取", error);
        }
    }

    static String identity(Word word) {
        return word.english.trim().toLowerCase(Locale.ROOT) + '\u0000' + word.meaning.trim();
    }

    static Word decode(String value) {
        int separator = value.indexOf('\u0000');
        return new Word(value.substring(0, separator), value.substring(separator + 1));
    }

    void observe(JourneyRunSave.State state) throws IOException {
        if (state.missedWords == null || state.missedWords.isEmpty()) return;
        Map<String, Integer> observed = data.observedRuns.getOrDefault(state.runId, new HashMap<>());
        Map<String, Integer> totals = new HashMap<>();
        Map<String, Word> words = new HashMap<>();
        for (Map.Entry<String, String> miss : state.missedWords.entrySet()) {
            Word word = decode(miss.getValue());
            String id = identity(word);
            words.put(id, word);
            totals.put(id, add(totals.getOrDefault(id, 0), state.misses(miss.getKey())));
        }
        Data next = null;
        for (Map.Entry<String, Integer> total : totals.entrySet()) {
            String id = total.getKey();
            int count = total.getValue();
            if (count < 5 || count <= observed.getOrDefault(id, 0)) continue;
            int previous = observed.getOrDefault(id, 0);
            if (next == null) next = SaveCopies.copy(data);
            Entry entry = next.entries.get(id);
            if (entry == null) {
                Word word = words.get(id);
                entry = new Entry(); entry.english = word.english; entry.meaning = word.meaning;
                next.entries.put(id, entry);
            }
            entry.errors = add(entry.errors, previous >= 5 && entry.errors > 0 ? count - previous : count);
            next.observedRuns.computeIfAbsent(state.runId, ignored -> new HashMap<>()).put(id, count);
        }
        if (next != null) save(next);
    }

    List<Entry> entries() {
        List<Entry> entries = new ArrayList<>(data.entries.values());
        entries.sort(Comparator.comparingInt((Entry entry) -> entry.errors).reversed().thenComparing(entry -> entry.english));
        return entries;
    }

    void remove(Entry entry) throws IOException {
        Data next = SaveCopies.copy(data);
        next.entries.remove(identity(entry.word()));
        save(next);
    }

    private void save(Data next) throws IOException {
        Storage.atomic(file, JSON.toJson(next).getBytes(StandardCharsets.UTF_8));
        data = next;
    }

    private static int add(int a, int b) { return (int)Math.min(Integer.MAX_VALUE, (long)a + b); }

    static final class Entry {
        String english, meaning;
        int errors;
        Word word() { return new Word(english, meaning); }
    }

    private static final class Data {
        HashMap<String, Entry> entries = new HashMap<>();
        HashMap<String, HashMap<String, Integer>> observedRuns = new HashMap<>();
    }
}
