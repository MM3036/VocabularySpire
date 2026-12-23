package vocabularyspire;

import com.megacrit.cardcrawl.cards.AbstractCard;
import java.util.*;

/** Independent relic slots, journal-first charges, and a mandatory pre-action battle gate. */
final class RiverRealmController {
    private final Overlay ui;
    private final JourneyRunSave run;
    private final RiverRealmGame game;
    private final Random random;
    private JourneyRunSave.State pending;
    private Object boundPlayer, battleRoom, appliedRoom;
    private long generation = -1, checkedVersion = -1;
    private Course checkedCourse;
    private String error, appliedBattle;
    private boolean realmOpen, battleHere, battleRequested;
    private List<AbstractCard> realmCards = Collections.emptyList();
    RiverRealmController(Overlay ui, JourneyRunSave run, RiverRealmGame game, Random random) {
        this.ui = ui; this.run = run; this.game = game; this.random = random; ui.riverRealm = this;
    }
    private JourneyRunSave.State state() { return pending == null ? run.state() : pending; }
    RiverState river() { return RiverState.of(state()); }
    RiverReview review() { return river().review; }
    String error() { return error; }
    boolean inRealm() { return realmOpen; }
    int completedGroups() { return RiverState.completed(ui.course(), ui::runMastered).size(); }
    boolean ownsFlow() { return error != null || realmOpen || battleHere && review() != null && review().active(); }
    void reset() {
        pending = null; boundPlayer = battleRoom = appliedRoom = null; appliedBattle = error = null;
        generation = checkedVersion = -1; checkedCourse = null; realmOpen = battleHere = battleRequested = false;
        realmCards = Collections.emptyList(); ui.closeRiverRealm();
    }
    private void commit(JourneyRunSave.State next) throws Exception { pending = next; run.commit(next); pending = null; }
    void tick() {
        if (error != null || ui.learningEnded()) return;
        try {
            if (game.player() == null) return;
            if (boundPlayer != game.player() || generation != run.loadGeneration()) {
                boundPlayer = game.player(); generation = run.loadGeneration(); checkedVersion = -1; checkedCourse = null;
                appliedBattle = null; appliedRoom = null; battleHere = false; realmOpen = false;
            }
            syncGroups(); inventory();
            if (game.finalCampfire() && needsRealmSettlement()) {
                settleRealmChoice();
                return;
            }
            RiverReview review = review();
            if (review != null && review.active() && review.battleKey.equals(game.battleKey())) {
                battleHere = true; ui.openRiverCheck();
            }
            if (realmOpen) { awardRealm(); ui.openRealm(); }
        } catch (Exception | LinkageError e) { fail(e); }
    }
    private void syncGroups() throws Exception {
        long masteryRevision = state().masteryRevision(ui.progress());
        if (checkedCourse == ui.course() && checkedVersion == masteryRevision) return;
        JourneyRunSave.State next = run.copy(); RiverState r = RiverState.of(next);
        if (r.update(RiverState.completed(ui.course(), ui::runMastered))) {
            commit(next);
            ui.notice = "获得“逆流河”，初始1充能";
        }
        checkedCourse = ui.course(); checkedVersion = masteryRevision;
    }
    private void inventory() throws Exception {
        if (river().claimed) game.river(river().owned,river().charges);
        if (river().realm) game.realm();
    }
    void beginBattle(Object room) {
        if (ui.learningEnded()) return;
        battleRoom = room; battleRequested = true;
        try {
            if (game.player() == null || error != null) return;
            if (ui.journey != null) ui.journey.prepareRoom();
            tick(); if (error != null) return;
            battleRoom = room;
            if (!river().owned && (review() == null || !review().battleKey.equals(game.battleKey()))) { battleRequested = false; return; }
            if (review() == null || !review().battleKey.equals(game.battleKey())) {
                JourneyRunSave.State next = run.copy(); RiverState r = RiverState.of(next);
                r.review = RiverReview.create(game.battleKey(), ui.course(), ui::runMastered, random); commit(next);
            }
            battleHere = true;
            if (review().active()) ui.openRiverCheck(); else applyDexterity();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void answer(boolean yes) {
        if (error != null || review() == null || !"QUESTIONS".equals(review().stage) || review().finished()) return;
        try {
            JourneyRunSave.State next = run.copy(); RiverState r = RiverState.of(next);
            r.review.answer(ui.progress(),next,yes); r.settle(); commit(next);
            settleGrades(); inventory(); ui.riverChanged();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    private void settleGrades() throws Exception {
        if (review() == null) return;
        review().replay(ui.progress()); ui.storage.saveProgress(ui.progress()); ui.refreshLearning();
    }
    void finish() {
        if (error != null || review() == null || !"RESULT".equals(review().stage)) return;
        try {
            JourneyRunSave.State next = run.copy(); RiverState.of(next).review.stage = "DONE"; commit(next);
            applyDexterity(); battleRequested = false; ui.closeRiverRealm();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    private void applyDexterity() throws Exception {
        if (review() == null || !"DONE".equals(review().stage)) return;
        String key = game.battleKey();
        // A later inventory/save retry outside this combat must not replay its buff.
        if (!review().battleKey.equals(key)) return;
        if (key.equals(appliedBattle) && battleRoom == appliedRoom) return;
        if (river().owned) game.dexterity(Math.max(0,river().charges));
        appliedBattle = key; appliedRoom = battleRoom;
    }
    boolean enterRealm() {
        if (ui.learningEnded()) return false;
        try {
            if (game.player() == null || !game.finalCampfire() || !ui.canEnterRealm()) return false;
            realmOpen = true;
            realmCards = realmCardChosen() ? Collections.emptyList() : new ArrayList<AbstractCard>(game.realmCards());
            awardRealm(); ui.openRealm(); return true;
        } catch (Exception | LinkageError e) { realmOpen = true; fail(e); return true; }
    }

    List<AbstractCard> realmCards() { return realmCards; }
    boolean realmCardChosen() { return river().realmChoice != null; }
    void chooseRealmCard(int index) {
        if (error != null || !realmOpen || realmCardChosen() || index < 0 || index >= realmCards.size()) return;
        try {
            AbstractCard selected = realmCards.get(index);
            JourneyRunSave.State next = run.copy();
            RiverState choice = RiverState.of(next);
            choice.realmChoice = selected.cardID;
            choice.realmDeckCount = game.realmCardCount(selected.cardID);
            choice.realmChoiceRevision = next.revision + 1;
            commit(next);
            settleRealmChoice();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    private boolean needsRealmSettlement() throws Exception {
        RiverState choice = river();
        return choice.realmChoice != null && (!choice.realmChoiceSaved
            || (choice.realmChoiceRevision > 0 && run.nativeRevision() >= 0
                && run.nativeRevision() < choice.realmChoiceRevision
                && game.realmCardCount(choice.realmChoice) <= choice.realmDeckCount));
    }
    private void settleRealmChoice() throws Exception {
        RiverState choice = river();
        if (game.realmCardCount(choice.realmChoice) <= choice.realmDeckCount) {
            AbstractCard selected = null;
            for (AbstractCard card : realmCards) if (choice.realmChoice.equals(card.cardID)) { selected = card; break; }
            game.addRealmCard(selected == null ? game.realmCard(choice.realmChoice) : selected);
        }
        game.saveRealmChoice();
        JourneyRunSave.State next = run.copy();
        RiverState.of(next).realmChoiceSaved = true;
        commit(next);
        leaveRealm();
    }
    private void awardRealm() throws Exception {
        if (!river().realm && completedGroups() >= 16 && river().owned && game.hasRelic(RiverRelic.ID)) {
            JourneyRunSave.State next = run.copy(); RiverState.of(next).realm = true; commit(next);
        }
        inventory();
    }
    void leaveRealm() { if (error == null) { realmOpen = false; realmCards = Collections.emptyList(); ui.closeRiverRealm(); } }
    void retry() {
        try {
            if (pending != null) { JourneyRunSave.State next = pending; pending = null; commit(next); }
            error = null; settleGrades(); syncGroups(); inventory();
            if (battleRequested && (review() == null || !review().battleKey.equals(game.battleKey()))) { beginBattle(battleRoom); if (error != null) return; }
            if (game.finalCampfire() && needsRealmSettlement()) settleRealmChoice();
            else if (realmOpen) { awardRealm(); ui.openRealm(); }
            else if (review() != null && review().active()) { battleHere = true; ui.openRiverCheck(); ui.riverChanged(); }
            else { applyDexterity(); ui.closeRiverRealm(); }
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void uiFailure(Throwable e) { fail(e); }
    private void fail(Throwable e) {
        VocabularySpire.log("river / realm",e); error = "遗物进度暂未保存或结算完成，请检查可用空间后重试。\n" + e.getClass().getSimpleName();
        if (realmOpen) ui.openRealm(); else ui.openRiverCheck();
    }
}
