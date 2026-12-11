package vocabularyspire;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

final class WordbookExport {
    final String name;
    final StudyExport.Snapshot snapshot;
    final File file;
    final String downloadName;

    private WordbookExport(String name, StudyExport.Snapshot snapshot, File file, String downloadName) {
        this.name = name;
        this.snapshot = snapshot;
        this.file = file;
        this.downloadName = downloadName;
    }

    static List<WordbookExport> write(File storage, Course catalog, Set<String> selected) throws IOException {
        Path root = storage.toPath().resolve("wordbooks");
        Files.createDirectories(root);
        Path batch = Files.createTempDirectory(root, "books-");
        List<WordbookExport> files = new ArrayList<>();
        try {
            for (CoursePart book : catalog.parts) {
                if (!selected.contains(book.id)) continue;
                StudyExport.Snapshot snapshot = snapshot(book);
                String number = Integer.toString(files.size() + 1);
                File file = batch.resolve(number + "-" + portableName(book.name, 24) + "." + snapshot.extension()).toFile();
                files.add(new WordbookExport(book.name, snapshot, file, "VocabularySpire-book-" + number + "." + snapshot.extension()));
                snapshot.saveAs(file, false);
            }
            if (files.isEmpty()) throw new IOException("请选择要导出的词表");
            return files;
        } catch (IOException | RuntimeException failure) {
            for (WordbookExport export : files) {
                try { Files.deleteIfExists(export.file.toPath()); }
                catch (IOException | SecurityException cleanup) { failure.addSuppressed(cleanup); }
            }
            try { Files.deleteIfExists(batch); }
            catch (IOException | SecurityException cleanup) { failure.addSuppressed(cleanup); }
            throw failure;
        }
    }

    private static StudyExport.Snapshot snapshot(CoursePart book) throws IOException {
        if (book.chapters.size() == 1) {
            List<Word> words = book.chapters.get(0).words;
            StudyExport.Snapshot csv = StudyExport.wordbookSnapshot(words);
            if (csv.byteCount() <= WordLists.MAX_BYTES) return csv;
            byte[] tsv = WordLists.serialize(words).getBytes(StandardCharsets.UTF_8);
            return new StudyExport.Snapshot(tsv, words.size(), "tsv");
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            for (int i = 0; i < book.chapters.size(); i++) {
                Chapter chapter = book.chapters.get(i);
                zip.putNextEntry(new ZipEntry((i + 1) + "-" + portableName(chapter.name, 100) + ".tsv"));
                zip.write(WordLists.serialize(chapter.words).getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return new StudyExport.Snapshot(bytes.toByteArray(), book.totalWords, "zip");
    }

    private static String portableName(String name, int limit) {
        String safe = name.replaceAll("[<>:\"/\\\\|?*\\p{Cntrl}]", "_").trim();
        return safe.substring(0, safe.offsetByCodePoints(0, Math.min(limit, safe.codePointCount(0, safe.length()))));
    }
}
