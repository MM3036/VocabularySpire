package vocabularyspire;

import java.nio.file.*;
import java.util.*;

/** Lottery checks must not quietly become a second source of learning rewards. */
public final class ExamAccountingTests {
    private static int checks;
    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); checks++; }
    public static void run() throws Exception {
        Path root = Files.createTempDirectory("lottery-accounting-");
        try {
            Course book = JourneyTests.course(2, 10); Storage storage = new Storage(root.toFile()); storage.installCourse(book);
            MasteryProgress progress = new MasteryProgress(); JourneyTests.master(progress, book, 1);
            for (int w = 0; w < 10; w++)
                for (int n = 0; n < 2; n++) progress.answer(book.chapters.get(1).wordKey(w), true);
            storage.saveProgress(progress); Overlay ui = new Overlay(storage, book); Properties before = ui.progress().properties();
            JourneyTests.Game health = new JourneyTests.Game(); JourneyRunSave journeySave = new JourneyRunSave();
            JourneyController journey = new JourneyController(ui, journeySave, health, new Random(2), true); journey.tick();
            ExamTests.Game game = new ExamTests.Game(); game.cards.add(ExamTests.card("Strike", 6, -1));
            ExamRunSave save = new ExamRunSave(); ExamController exam = new ExamController(ui, save, game, new Random(4));
            check(!exam.begin(game.battle) && exam.ownsFlow(), "mixed ten-known/ten-unmastered exam begins"); exam.selectCard(0); exam.selectStat("DAMAGE");
            exam.answer(true); ExamRunSave.State nativeAfterOne = save.onSave();
            // A correct-only exam never needs the learning file, even on recovery.
            Path file = root.resolve("progress.properties"), backup = root.resolve("saved-progress"); Files.move(file, backup); Files.createDirectory(file); Files.write(file.resolve("block"), new byte[] {1});
            ExamRunSave recovered = new ExamRunSave(); recovered.onLoad(nativeAfterOne);
            ExamController loaded = new ExamController(ui, recovered, game, new Random(99)); loaded.tick();
            check(loaded.error() == null && loaded.exam().index == 1, "correct-only checkpoint resumes without touching the learning file");
            for (int n = 1; n < 20; n++) loaded.answer(true);
            check(loaded.exam().correct == 20 && "RESULT".equals(loaded.exam().stage) && loaded.error() == null, "all twenty correct answers still settle the lottery");
            check(ui.progress().properties().equals(before), "known and unmastered successes leave every learning field unchanged");
            check(health.max == 80 && journey.rewardTotal() == 0 && journey.rewardPendingWords() == 0, "correct lottery answers grant no max HP or qualifying-word credit");
            journey.tick(); check(health.learningRelicStage() == 1 && !ChapterMilestones.completed(book, ui.progress(), 2), "correct checks at 2/3 cannot finish a chapter or evolve a relic");
            Files.delete(file.resolve("block")); Files.delete(file); Files.move(backup, file);

            String key = book.chapters.get(1).wordKey(0);
            ExamSession legacy = new ExamSession(); ExamSession.Question old = new ExamSession.Question(); old.key = key; old.answer = 1;
            old.after = MasteryProgress.graded(ui.progress().get(key), true); legacy.questions.add(old); legacy.replayGrades(ui.progress());
            check(ui.progress().get(key).streak == 2 && !ui.progress().get(key).passed, "old successful exam snapshots cannot backfill a third check on upgrade");
            ExamSession miss = new ExamSession(); miss.stage = "QUESTIONS"; ExamSession.Question q = new ExamSession.Question(); q.key = key; miss.questions.add(q);
            miss.answer(ui.progress(), false); miss.replayGrades(ui.progress()); miss.replayGrades(ui.progress());
            check(ui.progress().get(key).streak == 0 && ui.progress().get(key).forgotten == 1 && ui.progress().get(key).remembered == 2, "lottery failure resets streak and adds exactly one error");
            MasteryProgress unsaved = new MasteryProgress(); unsaved.restore(key, beforeRecord(2)); miss.replayGrades(unsaved);
            check(unsaved.get(key).forgotten == 1 && unsaved.get(key).streak == 0, "unsaved failed grade recovers from its checkpoint");
            ui.progress().answer(key, true); MasteryProgress.Record recent = ui.progress().get(key); miss.replayGrades(ui.progress());
            check(ui.progress().get(key).remembered == recent.remembered && ui.progress().get(key).streak == 1, "stale failed exam cannot erase later study");
        } finally {
            try (java.util.stream.Stream<Path> paths = Files.walk(root)) { paths.sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.delete(p); } catch (Exception e) { throw new RuntimeException(e); } }); }
        }
        System.out.println("PASS: " + checks + " lottery error-only accounting / no mastery rewards / legacy and disk recovery checks");
    }
    private static MasteryProgress.Record beforeRecord(int streak) { MasteryProgress.Record r = new MasteryProgress.Record(); r.streak = r.remembered = streak; return r; }
}
