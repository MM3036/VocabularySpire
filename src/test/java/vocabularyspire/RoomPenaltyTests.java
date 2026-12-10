package vocabularyspire;

import java.nio.file.*;
import java.util.*;

public final class RoomPenaltyTests {
    private static int checks;
    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); checks++; }
    private static final class Fixture {
        final Storage storage; final Course book; final Overlay ui; final JourneyTests.Game game;
        final JourneyRunSave save; final JourneyController journey; final RoomStudyController rooms;
        Fixture(Path path, int chapters, int words) throws Exception {
            storage = new Storage(path.toFile()); book = JourneyTests.course(chapters, words); storage.installCourse(book);
            storage.healthRules.rewardHp = storage.healthRules.penaltyHp = 0; ui = new Overlay(storage, book);
            game = new JourneyTests.Game(); save = new JourneyRunSave(); journey = new JourneyController(ui, save, game, new Random(4), true); journey.tick();
            rooms = new RoomStudyController(ui, save, journey, game, new Random(8));
        }
        void begin(int target) { rooms.enter(); rooms.start(target); }
        String mode() throws Exception { java.lang.reflect.Field f = Overlay.class.getDeclaredField("mode"); f.setAccessible(true); return f.get(ui).toString(); }
    }
    public static void run() throws Exception {
        Path root = Files.createTempDirectory("room-penalties-");
        try {
            Fixture touch = new Fixture(root.resolve("touch"), 1, 20); touch.storage.roomBaseQuestions = 5; touch.rooms.enter(); OverlayTests.use(touch.ui);
            OverlayTests.clickLabel("开始 "); OverlayTests.click(960, 335); OverlayTests.click(740, 335);
            check(touch.rooms.review().answered() == 1 && touch.rooms.review().mistakes() == 1, "real reveal/miss touch flow uses the journaled room counter");
            for (int n = 1; n < 5; n++) { OverlayTests.click(960, 335); OverlayTests.click(1180, 335); }
            check(touch.mode().equals("MESSAGE") && touch.game.hp == 79, "touch result applies the rounded current-HP cost");
            OverlayTests.click(960, 275); check(touch.mode().equals("HIDDEN") && !touch.rooms.ownsFlow(), "touch result acknowledges the completed room journal");
            for (int target : new int[] {5, 10, 15}) for (int errors = 0; errors <= target; errors++) {
                Fixture f = new Fixture(root.resolve(target + "-" + errors), 1, 20); f.begin(target);
                for (int n = 0; n < target; n++) f.rooms.answer(n >= errors);
                check(f.rooms.review().mistakes() == errors && f.game.hp == 80 - (errors + 2) / 3, "rounded loss at " + errors + "/" + target);
                check("RESULT".equals(f.rooms.review().stage) && !f.storage.hasHomeAchievement(), "live result never grants death achievement");
                f.rooms.tick(); f.rooms.retry(); check(f.game.hp == 80 - (errors + 2) / 3, "repeat settlement cannot charge twice");
                f.rooms.closeResult(); f.rooms.enter(); check(!f.rooms.ownsFlow(), "re-entering same completed room cannot reroll its challenge");
            }
            Fixture dual = new Fixture(root.resolve("both"), 1, 1); String key = dual.book.chapters.get(0).wordKey(0);
            for (int n = 0; n < 3; n++) dual.ui.progress().answer(key, false); dual.storage.saveProgress(dual.ui.progress());
            dual.storage.healthRules.penaltyHp = 1; dual.journey.rulesChanged(); dual.game.hp = 40; dual.begin(5);
            for (int n = 0; n < 5; n++) dual.rooms.answer(false);
            check(dual.game.max == 65 && dual.game.hp == 38, "five new errors apply max-HP losses 1+2+3+4+5 plus two current HP");
            check(dual.ui.progress().get(key).forgotten == 8, "all ordinary room failures remain in word records");

            Fixture resume = new Fixture(root.resolve("resume"), 2, 10); resume.begin(10); JourneyRunSave.State nativeStart = resume.save.onSave();
            for (int n = 0; n < 3; n++) resume.rooms.answer(false); String nextKey = resume.rooms.review().current.key;
            JourneyRunSave loadedSave = new JourneyRunSave(); loadedSave.onLoad(nativeStart); JourneyTests.Game loadedGame = new JourneyTests.Game();
            Overlay loadedUi = new Overlay(resume.storage, resume.book); JourneyController loadedJourney = new JourneyController(loadedUi, loadedSave, loadedGame, new Random(), true); loadedJourney.tick();
            RoomStudyController loaded = new RoomStudyController(loadedUi, loadedSave, loadedJourney, loadedGame, new Random(99)); loaded.tick();
            check(loaded.review().answered() == 3 && loaded.review().mistakes() == 3 && nextKey.equals(loaded.review().current.key), "stale native save resumes exact question, count and mistakes");
            for (int n = 3; n < 10; n++) loaded.answer(true);
            check(loadedGame.hp == 79, "restored mistakes participate in the final rounded cost");
            JourneyRunSave.State nativeResult = loadedSave.onSave(); loadedGame.hp = 40;
            JourneyRunSave fresh = new JourneyRunSave(); fresh.onLoad(nativeResult); JourneyController freshJourney = new JourneyController(loadedUi, fresh, loadedGame, new Random(), true); freshJourney.tick();
            RoomStudyController freshRoom = new RoomStudyController(loadedUi, fresh, freshJourney, loadedGame, new Random()); freshRoom.tick();
            check(loadedGame.hp == 40, "current native save preserves later HP changes instead of replaying an old room cost");

            Fixture failed = new Fixture(root.resolve("hp-fail"), 1, 20); failed.begin(5); failed.game.failHp = true;
            for (int n = 0; n < 5; n++) failed.rooms.answer(false);
            check(failed.rooms.error() != null && failed.mode().equals("ROOM_ERROR") && failed.game.hp == 80, "failed HP application remains locked and retryable");
            OverlayTests.use(failed.ui); OverlayTests.back(); check(failed.mode().equals("ROOM_ERROR"), "Back cannot skip failed room settlement");
            failed.game.failHp = false; failed.rooms.retry(); failed.rooms.retry();
            check(failed.game.hp == 78 && failed.rooms.review().answered() == 5, "retry applies one absolute two-HP cost without regrading");

            Fixture disk = new Fixture(root.resolve("grade-disk"), 1, 20); disk.begin(5); String failingKey = disk.rooms.review().current.key;
            Path file = disk.storage.directory.toPath().resolve("progress.properties"); Files.createDirectory(file); Files.write(file.resolve("block"), new byte[] {1});
            disk.rooms.answer(false); check(disk.rooms.error() != null && disk.rooms.review().answered() == 1, "room journal precedes failed progress write");
            Files.delete(file.resolve("block")); Files.delete(file); disk.rooms.retry();
            check(disk.storage.loadProgress().get(failingKey).forgotten == 1 && disk.rooms.review().mistakes() == 1, "progress retry records one error and one failed answer");

            Fixture crash = new Fixture(root.resolve("grade-crash"), 1, 20); crash.begin(5);
            JourneyRunSave.State staleBeforeFailedGrade = crash.save.onSave(); String crashKey = crash.rooms.review().current.key;
            Path blockedProgress = crash.storage.directory.toPath().resolve("progress.properties");
            Files.createDirectory(blockedProgress); Files.write(blockedProgress.resolve("block"), new byte[] {1});
            crash.rooms.answer(false); Files.delete(blockedProgress.resolve("block")); Files.delete(blockedProgress);
            Storage recoveredStorage = new Storage(crash.storage.directory); Overlay recoveredUi = new Overlay(recoveredStorage, crash.book);
            JourneyRunSave recoveredSave = new JourneyRunSave(); recoveredSave.onLoad(staleBeforeFailedGrade);
            JourneyTests.Game recoveredGame = new JourneyTests.Game();
            JourneyController recoveredJourney = new JourneyController(recoveredUi, recoveredSave, recoveredGame, new Random(), true); recoveredJourney.tick();
            RoomStudyController recoveredRoom = new RoomStudyController(recoveredUi, recoveredSave, recoveredJourney, recoveredGame, new Random()); recoveredRoom.tick();
            check(recoveredStorage.loadProgress().get(crashKey).forgotten == 1 && recoveredRoom.review().mistakes() == 1
                    && recoveredRoom.review().answered() == 1, "reload replays the latest journal grade after a failed disk write");

            Fixture lethal = new Fixture(root.resolve("lethal"), 1, 20); lethal.game.hp = 1; lethal.begin(5);
            for (int n = 0; n < 5; n++) lethal.rooms.answer(n > 0);
            check(lethal.journey.terminal() && lethal.game.defeats == 1 && lethal.storage.hasHomeAchievement(), "lethal rounded room loss unlocks 回家吧孩子 and ends the run");
            lethal.storage.unlockAchievement(); Storage both = new Storage(lethal.storage.directory);
            check(both.hasHomeAchievement() && both.hasAchievement(), "new and old achievements coexist on disk");

            Fixture bless = new Fixture(root.resolve("blessing"), 5, 1); JourneyTests.master(bless.ui.progress(), bless.book, 5); bless.storage.saveProgress(bless.ui.progress()); bless.journey.tick();
            bless.game.hp = 1; bless.begin(5); JourneyRunSave.State beforeLethal = bless.save.onSave();
            for (int n = 0; n < 5; n++) bless.rooms.answer(n > 0);
            check(bless.journey.death() != null && bless.journey.death().active() && bless.storage.hasHomeAchievement() && !bless.journey.terminal(), "lethal room cost preserves the existing blessing review");
            while (!bless.journey.death().finished()) bless.journey.answerDeath(true); bless.journey.finishDeath();
            int revived = bless.game.hp; bless.rooms.tick();
            check(revived == 24 && bless.game.hp == revived && bless.game.defeats == 0, "successful revival is never overwritten by the old zero-HP result");
            JourneyRunSave recovery = new JourneyRunSave(); recovery.onLoad(beforeLethal); JourneyTests.Game reviveGame = new JourneyTests.Game();
            Overlay reviveUi = new Overlay(bless.storage, bless.book); JourneyController revival = new JourneyController(reviveUi, recovery, reviveGame, new Random(), true); revival.tick();
            new RoomStudyController(reviveUi, recovery, revival, reviveGame, new Random()).tick();
            check(reviveGame.hp == 24 && reviveGame.defeats == 0, "stale native snapshot restores later revival before considering room HP");
        } finally {
            try (java.util.stream.Stream<Path> paths = Files.walk(root)) { paths.sorted(Comparator.reverseOrder()).forEach(p -> { try { Files.delete(p); } catch (Exception e) { throw new RuntimeException(e); } }); }
        }
        System.out.println("PASS: " + checks + " rounded room HP / simultaneous max-HP penalty / death achievement / revival / atomic recovery checks");
    }
}
