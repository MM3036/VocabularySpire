package vocabularyspire;

import java.util.Random;

final class LessonController {
    private final Overlay ui;
    private final JourneyRunSave run;
    private final LessonGame game;
    private final Random random;
    private final boolean healOnGain;
    private VocabularyLessonEvent view;
    private JourneyRunSave.State pending;
    private Object boundPlayer;
    private boolean activeHere, syncGrades;
    private long appliedEffect = -1;
    private String error;

    LessonController(Overlay ui, JourneyRunSave run, LessonGame game, Random random, boolean healOnGain) {
        this.ui = ui; this.run = run; this.game = game; this.random = random; this.healOnGain = healOnGain; ui.lesson = this;
    }
    private JourneyRunSave.State state() { return pending == null ? run.state() : pending; }
    LessonSession session() { return state().lesson; }
    boolean seen() { return session() != null; }
    boolean ownsFlow() { return error != null || activeHere && session() != null && session().active(); }
    String error() { return error; }
    void reset() { pending = null; view = null; boundPlayer = null; activeHere = syncGrades = false; error = null; appliedEffect = -1; ui.closeLesson(); }
    private void commit(JourneyRunSave.State next) throws Exception { pending = next; run.commit(next); pending = null; }
    void attach(VocabularyLessonEvent view) {
        this.view = view;
        try {
            if (session() == null) return;
            if (!session().roomKey.equals(game.roomKey())) { view.showComplete("本局已参加过这节课。"); return; }
            if (session().active()) { activeHere = true; view.showPending(); } else view.showComplete(session().resultText());
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void begin(VocabularyLessonEvent view, String branch) {
        if (ui.learningEnded()) return;
        if (!(LessonRelic.SPA.equals(branch) || LessonRelic.GUIDE.equals(branch))) return;
        this.view = view;
        try {
            if (game.player() == null || !game.eventRoom()) return;
            if (LessonRelic.SPA.equals(branch) && ui.course().totalWords == 0) { ui.examInfo("请先在“单词”中添加词表，再选择考试。"); return; }
            if (boundPlayer != game.player()) { boundPlayer = game.player(); appliedEffect = run.nativeRevision(); }
            if (seen()) { attach(view); if (session().roomKey.equals(game.roomKey())) resume(view); return; }
            JourneyRunSave.State next = run.copy(); next.lesson = LessonSession.create(game.roomKey(), branch, ui.course(), random); next.lesson.healthRules = ui.storage.healthRules.copy();
            next.lesson.grantRevision = next.revision + 1; commit(next); activeHere = true; settle();
            if (ownsFlow()) ui.openLesson();
        } catch (Exception | LinkageError e) { activeHere = true; fail(e); }
    }
    void resume(VocabularyLessonEvent view) { this.view = view; tick(); if (ownsFlow()) ui.openLesson(); }
    void tick() {
        if (ui.learningEnded()) return;
        if (error != null || session() == null) return;
        try {
            Object player = game.player(); if (player == null || !game.eventRoom() || !session().roomKey.equals(game.roomKey())) return;
            if (boundPlayer != player) {
                boundPlayer = player; appliedEffect = run.nativeRevision(); activeHere = session().active();
                syncGrades = activeHere && session().index > 0;
                if (session().grantDone && session().grantRevision > run.nativeRevision()) game.giveRelic(session().branch);
            }
            if (session().active()) { settle(); if (ownsFlow()) ui.openLesson(); }
            else if ("DONE".equals(session().stage) && session().effectRevision > 0 && session().effectRevision > appliedEffect) applyEffect();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void answer(boolean yes) {
        if (error != null || session() == null || !"QUESTIONS".equals(session().stage) || session().index >= 20) return;
        try {
            JourneyRunSave.State next = run.copy(); next.lesson.answer(ui.progress(), yes);
            if (next.lesson.index == 10 || next.lesson.index == 20) ui.creditNotebook(next, "lesson:" + next.lesson.roomKey + ":" + next.lesson.index);
            syncGrades = true; commit(next);
            settle(); ui.lessonChanged();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void secondRound() {
        if (error != null || session() == null || !"BREAK".equals(session().stage)) return;
        try { JourneyRunSave.State next = run.copy(); next.lesson.stage = "QUESTIONS"; commit(next); ui.lessonChanged(); }
        catch (Exception | LinkageError e) { fail(e); }
    }
    private void settle() throws Exception {
        if (!session().grantDone) {
            game.giveRelic(session().branch);
            JourneyRunSave.State next = run.copy(); next.lesson.grantDone = true;
            if (LessonRelic.GUIDE.equals(next.lesson.branch)) next.lesson.stage = "DONE";
            commit(next);
        }
        if (syncGrades) {
            session().replay(ui.progress()); ui.storage.saveProgress(ui.progress()); syncGrades = false;
            if (!ui.afterGrade()) return;
            ui.refreshLearning();
        }
        if (LessonRelic.GUIDE.equals(session().branch)) { activeHere = false; completeView(); return; }
        if ("QUESTIONS".equals(session().stage) && session().index == 20) {
            JourneyRunSave.State next = run.copy(); next.lesson.prepare(game.maxHp(), game.hp(), healOnGain); commit(next);
        }
    }
    void finish() {
        if (error != null || session() == null || !"RESULT".equals(session().stage)) return;
        try {
            JourneyRunSave.State next = run.copy(); next.lesson.stage = "DONE"; next.lesson.effectRevision = next.revision + 1; commit(next); applyEffect();
        } catch (Exception | LinkageError e) { fail(e); }
    }
    private void applyEffect() throws Exception {
        int max = session().afterMax;
        JourneyRunSave.HealthChange later = state().health;
        if (later != null && later.revision > session().effectRevision) max = later.maxAfter;
        game.health(max, Math.min(max, session().afterHp)); appliedEffect = session().effectRevision;
        activeHere = false; completeView();
    }
    private void completeView() { if (view != null) view.showComplete(session().resultText()); ui.closeLesson(); }
    void resumeAfterJourney() { syncGrades = session() != null && session().active() && session().index > 0; }
    void stopForDeath() {
        try { if (session() != null && session().active()) { JourneyRunSave.State next = run.copy(); next.lesson.stage = "ABORTED"; commit(next); } }
        catch (Exception e) { VocabularySpire.log("lesson stopped on death", e); }
        activeHere = syncGrades = false; error = null;
    }
    void retry() {
        try {
            if (pending != null) { JourneyRunSave.State next = pending; pending = null; commit(next); }
            error = null;
            if ("DONE".equals(session().stage) && session().effectRevision > 0 && session().effectRevision > appliedEffect) applyEffect(); else settle();
            if (ownsFlow()) { ui.openLesson(); ui.lessonChanged(); }
        } catch (Exception | LinkageError e) { fail(e); }
    }
    void uiFailure(Throwable e) { fail(e); }
    private void fail(Throwable e) { VocabularySpire.log("lesson event", e); error = "事件进度暂未保存或结算完成，请检查空间后重试。\n" + e.getClass().getSimpleName(); ui.openLesson(); }
}
