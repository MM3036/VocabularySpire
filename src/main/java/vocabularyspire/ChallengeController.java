package vocabularyspire;

import java.util.*;

/** Opening selection plus optional, success-only rest reviews, using the shared run journal. */
final class ChallengeController {
    private final Overlay ui;
    private final JourneyRunSave run;
    private final ChallengeGame game;
    private final Random random;
    private Object boundPlayer, lastRestEffect, pigPlayer;
    private String appliedChoice, error;
    private JourneyRunSave.State pending;
    private boolean activeHere, syncGrades, giftApplied, wristApplied, pigHealthApplied;
    private long pigLoadGeneration = -1;

    ChallengeController(Overlay ui, JourneyRunSave run, ChallengeGame game, Random random) {
        this.ui = ui; this.run = run; this.game = game; this.random = random; ui.challenge = this;
    }
    private JourneyRunSave.State state() { return pending == null ? run.state() : pending; }
    ProtectedRestReview review() { return state().restReview; }
    boolean opening() {
        return run.gameMode() != GameMode.VANILLA && state().challengeEnabled && state().challengeChoice == null;
    }
    boolean ownsFlow() { return error != null || opening() || activeHere && review() != null && review().active(); }
    String error() { return error; }
    void reset() { boundPlayer = lastRestEffect = pigPlayer = null; appliedChoice = error = null; pending = null; activeHere = syncGrades = giftApplied = wristApplied = pigHealthApplied = false; pigLoadGeneration = -1; ui.closeChallenge(); }
    private void commit(JourneyRunSave.State next) throws Exception { pending = next; run.commit(next); pending = null; }

    void tick() {
        if (error != null || ui.learningEnded()) return;
        try {
            Object player = game.player(); if (player == null) return;
            if (boundPlayer != player) {
                boundPlayer = player; appliedChoice = null; giftApplied = wristApplied = false;
                activeHere = review() != null && review().active() && review().roomKey.equals(game.roomKey());
                syncGrades = activeHere && !review().successes.isEmpty();
            }
            if (ChallengeRelic.valid(state().challengeChoice) && !state().challengeChoice.equals(appliedChoice)) {
                game.applyChoice(state().challengeChoice); appliedChoice = state().challengeChoice;
            }
            ensurePigHealth();
            ensureScrollGift();
            ensureWristBlade();
            if (syncGrades) settleGrades();
            if (activeHere && review() != null && finishEmptyReview()) return;
            if (ownsFlow()) ui.openChallenge();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void choose(String choice) {
        if (!opening() || error != null || !ChallengeRelic.valid(choice)) return;
        try {
            if (game.player() == null) return;
            if (boundPlayer != game.player()) { boundPlayer = game.player(); giftApplied = wristApplied = false; }
            JourneyRunSave.State next = run.copy(); next.challengeChoice = choice; commit(next);
            game.applyChoice(choice); appliedChoice = choice; ensurePigHealth(); ensureScrollGift(); ensureWristBlade(); ui.closeChallenge();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void rested(Object effect) {
        if (ui.learningEnded()) return;
        try {
            if (game.player() == null || !game.hasGuide() || effect == lastRestEffect || ui.course().totalWords == 0) return;
            lastRestEffect = effect; String key = game.roomKey();
            if (state().restReviewRooms.contains(key)) return;
            JourneyRunSave.State next = run.copy(); next.restReviewRooms.add(key);
            next.restReview = new ProtectedRestReview(); next.restReview.roomKey = key;
            commit(next); activeHere = true; ui.openChallenge();
        } catch (Exception | LinkageError e) { activeHere = true; fail(e); }
    }
    void startReview() {
        if (error != null || review() == null || !"PROMPT".equals(review().stage)) return;
        try {
            if (finishEmptyReview()) return;
            JourneyRunSave.State next = run.copy(); next.restReview.healthRules = ui.storage.healthRules.copy(); next.restReview.start(ui.course(), ui.progress(), random); commit(next);
            ui.challengeChanged();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void declineReview() { finishReview("PROMPT"); }
    void closeResult() { finishReview("RESULT"); }
    private boolean finishEmptyReview() {
        if (ui.course().totalWords != 0) return false;
        String stage = review().stage;
        if (!"PROMPT".equals(stage) && !"QUESTIONS".equals(stage)) return false;
        finishReview(stage);
        return true;
    }
    private void finishReview(String expected) {
        if (error != null || review() == null || !expected.equals(review().stage)) return;
        try {
            JourneyRunSave.State next = run.copy(); next.restReview.finish(); commit(next);
            activeHere = false; ui.closeChallenge();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void answer(boolean remembered) {
        if (error != null || review() == null || !"QUESTIONS".equals(review().stage)) return;
        try {
            if (finishEmptyReview()) return;
            JourneyRunSave.State next = run.copy(); if (!remembered) StudyExport.recordReportMiss(next, next.restReview.current.key);
            next.restReview.answer(ui.course(), ui.progress(), remembered, random);
            if ("RESULT".equals(next.restReview.stage)) ui.creditNotebook(next, "rest:" + next.restReview.roomKey);
            syncGrades = remembered; commit(next);
            if (syncGrades) settleGrades();
            ui.challengeChanged();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    private void settleGrades() throws Exception {
        review().replaySuccesses(ui.progress()); ui.storage.saveProgress(ui.progress()); syncGrades = false;
        if (ui.afterGrade()) ui.refreshLearning();
    }
    private void ensurePigHealth() throws Exception {
        if (!ChallengeRelic.PIG.equals(state().challengeChoice)) return;
        if (pigLoadGeneration != run.loadGeneration() || pigPlayer != game.player()) {
            pigLoadGeneration = run.loadGeneration(); pigPlayer = game.player(); pigHealthApplied = false;
        }
        if (state().pigHealthRevision == 0) {
            JourneyRunSave.State next = run.copy();
            JourneyRunSave.HealthChange health = new JourneyRunSave.HealthChange();
            health.battleKey = game.battleKey();
            health.maxAfter = (int) Math.min(Integer.MAX_VALUE, (long) game.maxHp() + 10);
            health.revision = next.revision + 1;
            next.health = health; next.pigHealthRevision = health.revision; commit(next);
        }
        if (pigHealthApplied) return;
        JourneyRunSave.HealthChange health = state().health;
        // A newer health transaction already includes this bonus. Never replay an
        // old absolute cap over a later penalty/reward, nor over a current native save.
        if (state().pigHealthRevision > run.nativeRevision() && health != null
                && health.revision == state().pigHealthRevision && health.battleKey.equals(game.battleKey())) {
            // An absolute journal checkpoint may be stale within this run. Apply
            // the bonus only when the current native cap has not reached it;
            // a later reward must never be lowered by controller recovery.
            if (game.maxHp() < health.maxAfter) game.maxHp(health.maxAfter);
            if (ui.journey != null) ui.journey.healthApplied(health.revision);
        }
        pigHealthApplied = true;
    }
    private void ensureScrollGift() throws Exception {
        if (!ChallengeRelic.SCROLL.equals(state().challengeChoice)) return;
        if (state().scrollGiftDone && state().scrollGiftStage == 0) {
            JourneyRunSave.State next = run.copy(); next.scrollGiftStage = 3;
            next.bladeRevision = next.preparedRevision = next.upgradeRevision = next.scrollGiftRevision; commit(next);
        }
        if (state().scrollGiftToken == null) {
            JourneyRunSave.State next = run.copy(); next.scrollGiftToken = UUID.randomUUID().toString(); commit(next);
        }
        if (!giftApplied) {
            if (state().bladeRevision > run.nativeRevision() && state().scrollGiftStage >= 1) game.giveScrollCards(state().scrollGiftToken, 1);
            if (state().preparedRevision > run.nativeRevision() && state().scrollGiftStage >= 2) game.giveScrollCards(state().scrollGiftToken, 2);
            if (state().upgradeRevision > run.nativeRevision() && state().scrollGiftStage >= 3) game.giveScrollCards(state().scrollGiftToken, 3);
            giftApplied = true;
        }
        int target = state().extraReviews >= 10 ? 3 : state().extraReviews >= 5 ? 2 : 1;
        while (state().scrollGiftStage < target) {
            int stage = state().scrollGiftStage + 1;
            game.giveScrollCards(state().scrollGiftToken, stage);
            JourneyRunSave.State next = run.copy(); next.scrollGiftStage = stage; next.scrollGiftDone = true;
            next.scrollStageRevision = next.revision + 1; next.scrollGiftRevision = next.scrollStageRevision;
            if (stage == 1) next.bladeRevision = next.scrollStageRevision;
            if (stage == 2) next.preparedRevision = next.scrollStageRevision;
            if (stage == 3) next.upgradeRevision = next.scrollStageRevision;
            commit(next);
        }
    }
    void postBattle(Object room) {
        try {
            if (game.player() == null) return;
            if (!state().firstBossDefeated && game.firstBossVictory(room)) {
                JourneyRunSave.State next = run.copy(); next.firstBossDefeated = true; commit(next);
            }
            ensureWristBlade();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    private void ensureWristBlade() throws Exception {
        // The bonus belongs to this run; never overwrite the user's global base.
        // Old hanging runs may already hold the native relic without the new latch.
        if (state().wristBasePending || !state().wristBladeDone && game.hasWristBlade()) {
            JourneyRunSave.State next = run.copy(); next.wristBasePending = false;
            if (!next.wristBladeDone) { next.wristBladeDone = true; next.wristBladeRevision = next.revision + 1; }
            commit(next);
        }
        if (wristApplied) return;
        if (state().wristBladeDone && run.nativeRevision() >= state().wristBladeRevision) { wristApplied = true; return; }
        if (!state().wristBladeDone && (state().extraReviews < 15 || !game.firstBossPassed() || !game.hasScroll())) return;
        if (state().wristBladeRevision == 0) {
            JourneyRunSave.State next = run.copy(); next.wristBladeRevision = next.revision + 1; commit(next);
        }
        game.giveWristBlade();
        if (!state().wristBladeDone) {
            JourneyRunSave.State next = run.copy(); next.wristBladeDone = true; next.wristBladeRevision = next.revision + 1; next.wristBasePending = false; commit(next);
            wristApplied = true; ensureWristBlade(); return;
        }
        wristApplied = true; ui.notice = "抢分卷：获得原版Boss遗物“袖剑”";
    }
    void retry() {
        try {
            if (pending != null) { JourneyRunSave.State next = pending; pending = null; commit(next); }
            error = null;
            if (ChallengeRelic.valid(state().challengeChoice) && !state().challengeChoice.equals(appliedChoice)) {
                game.applyChoice(state().challengeChoice); appliedChoice = state().challengeChoice;
            }
            ensurePigHealth();
            ensureScrollGift();
            ensureWristBlade();
            if (review() != null) activeHere = review().active() && review().roomKey.equals(game.roomKey());
            if (syncGrades) settleGrades();
            if (ownsFlow()) { ui.openChallenge(); ui.challengeChanged(); } else ui.closeChallenge();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void uiFailure(Throwable e) { fail(e); }
    private void fail(Throwable e) {
        VocabularySpire.log("challenge", e); error = "挑战进度暂未保存，请检查可用空间后重试。\n" + e.getClass().getSimpleName(); ui.openChallenge();
    }
}
