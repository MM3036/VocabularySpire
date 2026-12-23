package vocabularyspire;

import java.nio.file.Files;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public final class NewRun028 {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void grade(Overlay ui, JourneyController journey, String key, boolean correct) throws Exception {
        MasteryProgress.Record before = ui.progress().get(key);
        ui.progress().answer(key, correct);
        ui.storage.saveProgress(ui.progress());
        check(journey.afterGrade(key, before, ui.progress().get(key)), "grade settled");
    }

    private static void rapid() throws Exception {
        Course course = JourneyTests.course(17, 1);
        Storage storage = new Storage(Files.createTempDirectory("vocab028-rapid-").toFile());
        storage.installCourse(course);
        storage.reviewMode = storage.reviewGuideSeen = true;
        Overlay ui = new Overlay(storage, course, null, true);
        JourneyRunSave run = new JourneyRunSave();
        JourneyTests.Game game = new JourneyTests.Game();
        ApprovalRunSave approval = new ApprovalRunSave();
        JourneyController journey = new JourneyController(ui, run, game, new Random(4), true, approval);
        RoomStudyController rooms = new RoomStudyController(ui, run, journey, game, new Random(8));
        Set<String> selected = new HashSet<>();
        for (Chapter chapter : course.chapters) selected.add(chapter.id);
        String first = course.chapters.get(0).wordKey(0);
        try {
            journey.reset();
            ui.newRun();
            journey.selectScope(selected);
            journey.tick();
            rooms.enter();
            rooms.addFive();
            rooms.start(1);
            for (int i = 0; i < 6; i++) {
                rooms.answer(true);
                if (i == 2) check(game.learningRelicStage() == 3 && !journey.interceptDeath(), "three perfect chapters do not unlock revival");
                if (i == 3) check(game.learningRelicStage() == 4, "the fourth perfect chapter unlocks revival");
            }
            check(rooms.error() == null && rooms.extraReviews() == 1, "the optional five count after completion");
            rooms.closeResult();
            game.battle = "1:6:JawWorm";
            rooms.enter();
            rooms.start(7);
            for (int i = 0; i < 7; i++) rooms.answer(true);
            rooms.closeResult();
            check(game.learningRelicStage() == 9 && RiverState.completed(ui.course(), ui::runMastered).size() == 13,
                "current answers reach the highest study relic and all river chapters");
            JourneyRunSave.State completed = run.copy();
            RiverState.of(completed).update(RiverState.completed(ui.course(), ui::runMastered));
            completed.wristBladeDone = completed.firstBossDefeated = completed.blessingUsed = true;
            completed.scrollGiftStage = 3;
            run.commit(completed);
            for (int i = 0; i < 4; i++) grade(ui, journey, first, false);
            String previous = run.state().runId;
            check(run.state().pressure.get(first) == 4 && run.state().rewardedMaxHp > 0 && approval.earned(), "first run has real effects");

            journey.reset();
            rooms.reset();
            approval.reset();
            game.player = new Object();
            game.relics.clear();
            game.hp = game.max = 80;
            game.battle = "1:5:JawWorm";
            ui.newRun();
            check(storage.loadRunSelection(course).equals(selected), "new run restores the previous selection");
            journey.selectScope(selected);
            journey.tick();
            check(!run.state().runId.equals(previous) && ui.progress().get(first).forgotten == 4
                && ui.progress().get(first).reviewSeen, "the next run gets a new identity and preserves cumulative progress");
            check(run.state().pressure.isEmpty() && run.state().runFailures.isEmpty() && run.state().rewardedMaxHp == 0
                && rooms.extraReviews() == 0 && !run.state().wristBladeDone && run.state().scrollGiftStage == 0
                && !run.state().firstBossDefeated && !run.state().blessingUsed && !RiverState.of(run.state()).claimed,
                "new run resets pressure, health, additional rounds, gifts, river and revival");
            check(game.learningRelicStage() == 0 && !approval.earned() && !journey.interceptDeath()
                && RiverState.completed(ui.course(), ui::runMastered).isEmpty(), "old mastered chapters grant no effects");
            check(ui.studyRemaining() == 4 && ((MasterySession)Regression022.field(ui,"session")).chapterIndex() == 13, "rapid sweep continues at the first unchecked chapter");

            storage.healthRules.consecutive = true;
            journey.rulesChanged();
            check(journey.nextLoss(first) == 0, "the old streak has no health penalty");
            rooms.enter();
            rooms.start(4);
            rooms.answer(false);
            for (int i = 0; i < 3; i++) rooms.answer(true);
            rooms.closeResult();
            String missed = run.state().runFailures.keySet().iterator().next();
            check(run.state().pressure.get(missed) == 1 && journey.localErrors(missed, true) == 1 && game.max >= 80,
                "only current misses count toward pressure or penalty");
            check(!journey.interceptDeath(), "a miss in the first four stops the rapid revival unlock");
            JourneyRunSave.State saved = run.onSave();
            run.onLoad(saved);
            rooms.reset();
            journey.tick();
            check(run.state().runFailures.get(missed) == 1 && run.state().rapidChecks.size() == 4 && journey.localErrors(missed, true) == 1,
                "loading the same run preserves current pressure and completed checks without charging twice");
            check(ui.studyRemaining() == 0, "historically checked and newly checked words are both skipped");
        } finally {
            ui.pronunciation.close();
        }
    }

    private static void ordinary() throws Exception {
        Course course = JourneyTests.course(1, 2);
        Storage storage = new Storage(Files.createTempDirectory("vocab028-normal-").toFile());
        storage.installCourse(course);
        Chapter chapter = course.chapters.get(0);
        String partial = chapter.wordKey(0), known = chapter.wordKey(1);
        MasteryProgress learning = storage.loadProgress();
        for (int i = 0; i < 6; i++) learning.answer(known, false);
        for (int i = 0; i < 3; i++) learning.answer(known, true);
        learning.answer(partial, true);
        learning.answer(partial, true);
        storage.saveProgress(learning);
        Overlay ui = new Overlay(storage, course, null, true);
        JourneyRunSave run = new JourneyRunSave();
        JourneyTests.Game game = new JourneyTests.Game();
        JourneyController journey = new JourneyController(ui, run, game, new Random(4), true);
        RoomStudyController rooms = new RoomStudyController(ui, run, journey, game, new Random(8));
        try {
            ui.newRun();
            Set<String> selected = new HashSet<>();
            selected.add(chapter.id);
            journey.selectScope(selected);
            check(!ui.runMastered(known) && ui.progress().mastered(known), "history stays visible independently of game effects");
            check(!run.state().completed(known, ui.progress()), "a historically completed word is still due for this run");
            check(journey.nextLoss(known) == 0, "cumulative error pricing also starts at zero");
            rooms.enter();
            rooms.start(2);
            check(rooms.review().current.key.equals(partial), "ordinary review starts from unfinished learning");
            rooms.answer(true);
            check(ui.runMastered(partial) && run.state().rewardedMaxHp == 1, "one correct answer continues an existing two-answer learning streak");
            check(rooms.review().current.key.equals(known), "the older mastered word still needs verification");
            rooms.answer(true);
            check(ui.runMastered(known) && run.state().rewardedMaxHp == 2, "old failures and rewards do not affect this run's reward");
            for (int i = 0; i < 3; i++) grade(ui, journey, known, false);
            check(game.max == 82 && journey.nextLoss(known) == 1, "the next miss crosses the local cumulative threshold");
            grade(ui, journey, known, false);
            check(game.max == 81 && journey.localErrors(known, false) == 4 && ui.progress().get(known).forgotten == 10,
                "cumulative learning history and local errors both update independently");
        } finally {
            ui.pronunciation.close();
        }
    }

    public static void main(String[] args) throws Exception {
        Regression022.init();
        rapid();
        ordinary();
        System.out.println("PASS NEW RUN 028: rapid revival, chapter and relic reset, additional rounds, interrupted run, historical learning, health and errors");
    }
}
