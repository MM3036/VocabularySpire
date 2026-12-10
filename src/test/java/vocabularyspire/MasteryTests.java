package vocabularyspire;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

public final class MasteryTests {
    private static int checks;
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }
    private static Chapter chapter(String name, String text) throws IOException {
        return new Chapter(Chapter.hash(name), name, WordLists.parse(text));
    }
    private static void grade(MasterySession session, boolean remembered) {
        MasterySession.Review r = session.select();
        session.progress.answer(r.key, remembered); session.answerSaved();
    }
    private static void writeZip(Path file, String[][] entries) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
            for (String[] entry : entries) {
                zip.putNextEntry(new ZipEntry(entry[0])); zip.write(entry[1].getBytes(StandardCharsets.UTF_8)); zip.closeEntry();
            }
        }
    }
    private static void remove(Path dir) throws IOException {
        try (java.util.stream.Stream<Path> paths = Files.walk(dir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> { try { Files.delete(path); } catch (IOException e) { throw new RuntimeException(e); } });
        }
    }
    public static void run() throws Exception {
        Chapter a = chapter("01", "a,甲\nb,乙\nc,丙\n"), b = chapter("02", "d,丁\ne,戊\n");
        Course course = new Course(Arrays.asList(a, b));
        MasteryProgress p = new MasteryProgress();
        String key = a.wordKey(0), other = a.wordKey(1);
        p.answer(key, true); p.answer(key, true); p.answer(other, true);
        check(p.get(key).streak == 2, "another word does not break this word's streak");
        p.answer(key, false);
        check(p.get(key).streak == 0 && p.get(other).streak == 1, "forgotten resets only this word");
        p.answer(key, true); p.answer(key, true);
        check(!p.mastered(key), "two consecutive remembers are insufficient");
        p.answer(key, true);
        check(p.mastered(key) && p.get(key).remembered == 5 && p.get(key).forgotten == 1, "three consecutive remembers master word and retain totals");
        MasteryProgress restored = MasteryProgress.from(p.properties());
        check(restored.get(key).streak == 3 && restored.get(key).remembered == 5, "record serialization preserves streak and totals");
        MasterySession partial = new MasterySession(course, p, new Random(8));
        for (int i = 0; i < 20; i++) {
            MasterySession.Review r = partial.select();
            check(!r.key.equals(key) && r.chapterIndex == 0, "mastered word skipped; later chapters remain locked");
            grade(partial, false);
        }
        MasteryProgress fresh = new MasteryProgress();
        MasterySession all = new MasterySession(course, fresh, new Random(9));
        for (int round = 0; round < 3; round++) {
            Set<String> visited = new HashSet<String>();
            for (int i = 0; i < 3; i++) {
                MasterySession.Review r = all.select();
                check(r.chapterIndex == 0 && visited.add(r.key), "random round visits each unmastered word once");
                check(r == all.select(), "unanswered review remains stable");
                grade(all, true);
            }
            check(round == 2 ? all.chapterIndex() == 1 : all.chapterIndex() == 0, "advance only when the entire chapter reaches three");
        }
        check(fresh.masteredCount(a) == 3 && fresh.masteredCount(b) == 0, "chapter completion does not grade later words");
        for (int i = 0; i < 6; i++) { check(all.select().chapterIndex == 1, "second chapter begins after first"); grade(all, true); }
        check(all.finished() && all.select() == null, "finished book stops without looping");
        MasterySession resumed = new MasterySession(course, MasteryProgress.from(fresh.properties()), new Random(4));
        check(resumed.finished(), "restart retains fully completed book");
        fresh.resetStreaks(course);
        check(fresh.get(a.wordKey(0)).streak == 0 && fresh.get(a.wordKey(0)).remembered == 3, "relearn resets streaks while retaining history");
        Chapter repeated = chapter("03", "a,甲\n");
        check(!a.wordKey(0).equals(repeated.wordKey(0)), "same word in separate chapters has a separate record");
        for (int seed = 0; seed < 30; seed++) {
            MasterySession random = new MasterySession(Course.single("one", a.words), new MasteryProgress(), new Random(seed));
            String last = null;
            for (int i = 0; i < 30; i++) {
                MasterySession.Review r = random.select();
                check(last == null || !last.equals(r.key), "random cycle boundary avoids immediate repeat");
                last = r.key; grade(random, false);
            }
        }
        Path dir = Files.createTempDirectory("vocabularyspire-chapters-");
        try {
            Path folder = Files.createDirectory(dir.resolve("chapters"));
            Files.write(folder.resolve("10_十.csv"), "c,丙\n".getBytes(StandardCharsets.UTF_8));
            Files.write(folder.resolve("2_二.csv"), "b,乙\n".getBytes(StandardCharsets.UTF_8));
            Files.write(folder.resolve("01_一.csv"), "a,甲\n".getBytes(StandardCharsets.UTF_8));
            Files.write(folder.resolve("README.txt"), "not a vocabulary chapter".getBytes(StandardCharsets.UTF_8));
            Course imported = CourseIO.read(folder.toFile());
            check(imported.chapters.size() == 3 && imported.chapters.get(1).name.equals("2_二") && imported.chapters.get(2).name.equals("10_十"), "natural chapter order and ignore readme");
            Path archive = dir.resolve("book.zip");
            writeZip(archive, new String[][] {{"包/10_十.csv", "c,丙\n"}, {"包/01_一.csv", "a,甲\n"}, {"包/2_二.csv", "b,乙\n"}, {"__MACOSX/junk.csv", "bad"}});
            Course zipped = CourseIO.read(archive.toFile());
            check(zipped.chapters.get(0).wordKey(0).equals(imported.chapters.get(0).wordKey(0)), "folder and wrapped ZIP share stable identities");
            Storage storage = new Storage(dir.resolve("saved").toFile()); storage.installCourse(zipped);
            MasteryProgress saved = new MasteryProgress();
            String first = zipped.chapters.get(0).wordKey(0);
            for (int i = 0; i < 3; i++) saved.answer(first, true);
            String second = zipped.chapters.get(1).wordKey(0); saved.answer(second, true); saved.answer(second, false); saved.answer(second, true);
            storage.saveProgress(saved);
            Path progressFile = dir.resolve("saved/progress.properties"); long fullSaveSize = Files.size(progressFile);
            String third = zipped.chapters.get(2).wordKey(0); saved.answer(third, true); storage.saveProgress(saved);
            long appendedSize = Files.size(progressFile);
            check(appendedSize > fullSaveSize && appendedSize - fullSaveSize < 256,
                    "single-word answer appends a durable Properties override instead of rewriting the entire book");
            saved.answer(third, false); storage.saveProgress(saved);
            Properties legacyReader = new Properties(); try (InputStream in = Files.newInputStream(progressFile)) { legacyReader.load(in); }
            check(MasteryProgress.from(legacyReader).get(third).forgotten == 1,
                    "ordinary Java Properties readers see the latest appended word record");
            Storage reload = new Storage(dir.resolve("saved").toFile());
            MasterySession afterRestart = new MasterySession(reload.loadCourse(), reload.loadProgress(), new Random(2));
            check(afterRestart.chapterIndex() == 1 && afterRestart.select().key.equals(second), "restart resumes correct chapter and skips completed chapter");
            check(afterRestart.progress.get(second).streak == 1 && afterRestart.progress.get(second).forgotten == 1, "restart preserves partial streak and misses");
            check(afterRestart.progress.get(third).remembered == 1 && afterRestart.progress.get(third).forgotten == 1,
                    "reloading applies the last value for a repeatedly answered word");
            storage.installCourse(CourseIO.read(archive.toFile()));
            check(storage.loadProgress().get(first).streak == 3, "reimport does not erase mastery records");
            saved.clearSelected(new Course(Collections.singletonList(zipped.chapters.get(2))), "reset-token"); storage.saveProgress(saved);
            check(!storage.loadProgress().properties().containsKey(third), "multi-record reset compacts overrides and removes cleared records");
            byte[] before = Files.readAllBytes(dir.resolve("saved/course.vsc"));
            writeZip(dir.resolve("bad.zip"), new String[][] {{"01.csv", "a,甲\n"}, {"02.csv", "broken"}});
            try { storage.installCourse(CourseIO.read(dir.resolve("bad.zip").toFile())); throw new AssertionError("invalid chapter accepted"); }
            catch (IOException expected) { checks++; }
            check(Arrays.equals(before, Files.readAllBytes(dir.resolve("saved/course.vsc"))), "failed import preserves entire original course");
            writeZip(dir.resolve("path.zip"), new String[][] {{"../outside.csv", "a,甲\n"}});
            try { CourseIO.read(dir.resolve("path.zip").toFile()); throw new AssertionError("bad path accepted"); }
            catch (IOException expected) { checks++; }
            check(!Files.exists(dir.getParent().resolve("outside.csv")), "zip is read without extracting arbitrary paths");
            writeZip(dir.resolve("same.zip"), new String[][] {{"01.csv", "a,甲\n"}, {"01.CSV", "b,乙\n"}});
            try { CourseIO.read(dir.resolve("same.zip").toFile()); throw new AssertionError("duplicate chapter accepted"); }
            catch (IOException expected) { checks++; }
            Files.write(folder.resolve("single.csv"), "单词,中文释义\nmethod,方法\n".getBytes(StandardCharsets.UTF_8));
            Course single = CourseIO.read(folder.resolve("single.csv").toFile());
            check(single.totalWords == 1 && single.chapters.size() == 1, "single CSV chapter and Chinese header");
            check(CourseIO.natural("2.csv", "10.csv") < 0 && CourseIO.natural("000000000000000002.csv", "100000000000000000.csv") < 0, "numeric order without overflow");
        } finally { remove(dir); }
        System.out.println("PASS: " + checks + " mastery / chapter import / persistence checks");
    }
}
