package vocabularyspire;

import com.megacrit.cardcrawl.cards.AbstractCard;
import java.util.*;

/** Checkpoint first, then apply grades and absolute card changes: retries never award twice. */
final class ExamController {
    final ExamRunSave run;
    private final Overlay ui;
    private final ExamGame game;
    private final Random random;
    private boolean syncGrades, applyEffect, savePending;
    private String error;

    ExamController(Overlay ui, ExamRunSave run, ExamGame game, Random random) {
        this.ui = ui; this.run = run; this.game = game; this.random = random;
        run.directory(ui.storage.directory); ui.exams = this;
    }
    ExamSession exam() { return run.state().exam; }
    boolean ownsFlow() { return error != null || exam() != null && exam().active(); }
    String error() { return error; }
    List<AbstractCard> deck() {
        try { return game.deck(); }
        catch (Exception e) { failed(e); return Collections.emptyList(); }
    }
    void reset() { run.newCharacter(); syncGrades = applyEffect = savePending = false; error = null; ui.endExam(); }
    void stopForDeath() {
        try {
            if (exam() != null && exam().active()) {
                ExamRunSave.State next = run.copy(); next.exam.stage = "DONE"; run.commit(next);
            }
        } catch (Exception e) { VocabularySpire.log("stop exam on death", e); }
        syncGrades = applyEffect = savePending = false; error = null;
    }
    void resumeAfterJourney() { syncGrades = exam() != null && "QUESTIONS".equals(exam().stage) && exam().hasRecordedFailures(); }

    void tick() {
        if (ui.learningEnded()) return;
        if (!run.needsRecovery() && !syncGrades && !applyEffect && !savePending) return;
        try {
            Object player = game.player();
            if (player == null) return;
            run.bind(player, game.signature());
            ExamSession exam = exam();
            if (run.needsRecovery()) {
                if (exam == null) run.recoveryDone();
                else if (exam.battleKey.equals(game.battleKey()) && game.postCombat()) {
                    syncGrades = exam.active() && exam.hasRecordedFailures();
                    applyEffect = exam.effectPrepared && run.state().revision > run.nativeRevision();
                    savePending = true; run.recoveryDone();
                    if (exam.active()) ui.openExam();
                } else return; // A pre-battle native save must finish this same battle first.
            }
            if (error == null && (syncGrades || applyEffect || savePending)) settle();
        } catch (Exception | LinkageError e) { failed(e); }
    }

    boolean begin(String battle) {
        if (ui.learningEnded()) return false;
        try {
            Object player = game.player();
            if (player == null) return false;
            run.bind(player, game.signature());
            if (run.state().completed.contains(battle)) return true;
            if (ownsFlow()) { ui.openExam(); return false; }
            if (!game.approved()) { ui.examInfo("拥有“四级的认可”后才可参加考试。"); return false; }
            int[] counts = ExamSession.poolCounts(ui.course(), ui.progress());
            if (counts[0] + counts[1] == 0) { ui.examInfo("本局学习范围没有可用词条，本次机会保留。"); return false; }
            boolean eligible = false;
            for (AbstractCard card : game.deck()) if (ExamCards.eligible(card)) eligible = true;
            if (!eligible) { ui.examInfo("牌组没有可选择的攻击或格挡数值。\n本次没有消耗考试机会。"); return false; }
            ExamRunSave.State next = run.copy();
            if (next.exam != null && battle.equals(next.exam.battleKey) && "CANCELLED".equals(next.exam.stage)) next.exam.stage = "CARD";
            else if (next.cancelled.containsKey(battle)) {
                if (next.exam != null && "CANCELLED".equals(next.exam.stage)) next.cancelled.put(next.exam.battleKey, next.exam);
                next.exam = next.cancelled.remove(battle); next.exam.stage = "CARD";
            } else {
                if (next.exam != null && "CANCELLED".equals(next.exam.stage)) next.cancelled.put(next.exam.battleKey, next.exam);
                next.exam = ExamSession.create(battle, ui.course(), ui.progress(), random, ui.storage.examInitialFailurePercent);
                next.exam.pityBonus = next.failedExams >= 2 ? 10 : 0;
                next.exam.healthRules = ui.storage.healthRules.copy();
            }
            run.commit(next); savePending = true; ui.openExam(); return false;
        } catch (Exception | LinkageError e) { failed(e); return false; }
    }

    void selectCard(int index) {
        try {
            if (!"CARD".equals(exam().stage)) return;
            AbstractCard card = game.deck().get(index);
            if (!ExamCards.eligible(card)) return;
            ExamRunSave.State next = run.copy();
            next.exam.cardIndex = index; next.exam.cardId = card.cardID;
            next.exam.cardName = card.name;
            ExamCardModifier marker = ExamCards.modifier(card);
            next.exam.cardToken = marker == null || marker.cardToken == null ? UUID.randomUUID().toString() : marker.cardToken;
            next.exam.stage = "STAT"; run.commit(next);
            ExamCards.mark(card, next.exam.cardToken); savePending = true; ui.examChanged();
        } catch (Exception | LinkageError e) { failed(e); }
    }

    void selectStat(String stat) {
        try {
            if (!"STAT".equals(exam().stage) || !("DAMAGE".equals(stat) || "BLOCK".equals(stat))) return;
            AbstractCard card = ExamCards.find(game.deck(), exam());
            if (!ExamCards.supports(card, stat)) return;
            ExamRunSave.State next = run.copy(); next.exam.stat = stat; next.exam.stage = "QUESTIONS";
            next.exam.pityBonus = next.failedExams >= 2 ? 10 : 0;
            run.commit(next); ExamCards.mark(card, next.exam.cardToken); savePending = true; ui.examChanged();
        } catch (Exception | LinkageError e) { failed(e); }
    }

    void cancel() {
        try {
            if (exam() == null || !("CARD".equals(exam().stage) || "STAT".equals(exam().stage))) return;
            ExamRunSave.State next = run.copy(); next.exam.stage = "CANCELLED"; run.commit(next);
            savePending = true; ui.endExam(); settle();
        } catch (Exception | LinkageError e) { failed(e); }
    }
    void chooseAgain() {
        try {
            if (!"STAT".equals(exam().stage)) return;
            ExamRunSave.State next = run.copy(); next.exam.stage = "CARD"; run.commit(next);
            savePending = true; ui.examChanged();
        } catch (Exception | LinkageError e) { failed(e); }
    }

    void answer(boolean remembered) {
        try {
            if (error != null || !"QUESTIONS".equals(exam().stage) || exam().questionsDone()) return;
            ExamRunSave.State next = run.copy(); next.exam.answer(ui.progress(), remembered);
            run.commit(next); syncGrades = !remembered; settle(); ui.examChanged();
        } catch (Exception | LinkageError e) { failed(e); }
    }

    private void settle() throws Exception {
        ExamSession exam = exam();
        if (syncGrades) {
            exam.replayGrades(ui.progress()); ui.storage.saveProgress(ui.progress());
            ui.refreshLearning(); syncGrades = false; VocabularySpire.tryAwardApproval();
            if (!ui.afterGrade()) { ui.examChanged(); return; }
        }
        if ("QUESTIONS".equals(exam.stage) && exam.questionsDone()) {
            AbstractCard card = ExamCards.find(game.deck(), exam);
            ExamCardModifier mod = ExamCards.modifier(card);
            ExamRunSave.State next = run.copy(); ExamSession result = next.exam;
            result.delta = result.outcome();
            result.afterDamage = mod == null ? 0 : mod.damageDelta;
            result.afterBlock = mod == null ? 0 : mod.blockDelta;
            if ("DAMAGE".equals(result.stat)) result.afterDamage = Math.max(-card.baseDamage, result.afterDamage + result.delta);
            else result.afterBlock = Math.max(-card.baseBlock, result.afterBlock + result.delta);
            result.afterSuccesses = ExamCards.successes(card) + (result.delta > 0 ? 1 : 0);
            next.failedExams = result.pityBonus > 0 || result.delta > 0 ? 0 : Math.min(2, next.failedExams + 1);
            result.effectPrepared = true; result.stage = "RESULT";
            next.completed.add(result.battleKey); run.commit(next);
            exam = result; applyEffect = true; savePending = true;
        }
        if (exam.questionsDone() && ("RESULT".equals(exam.stage) || "DONE".equals(exam.stage)) && ui.notebook != null) ui.notebook.group("exam:" + exam.battleKey);
        if (applyEffect) { ExamCards.apply(game.deck(), exam); applyEffect = false; }
        if (savePending) {
            if (!game.postCombat()) return;
            game.save(); savePending = false;
        }
        error = null;
        if ("DONE".equals(exam.stage)) ui.endExam();
    }

    void closeResult() {
        try {
            if (error != null || !"RESULT".equals(exam().stage)) return;
            ExamRunSave.State next = run.copy(); next.exam.stage = "DONE"; run.commit(next);
            savePending = true; settle();
        } catch (Exception | LinkageError e) { failed(e); }
    }
    void retry() {
        try { settle(); ui.examChanged(); }
        catch (Exception | LinkageError e) { failed(e); }
    }
    void uiFailure(Throwable e) { failed(e); }
    private void failed(Throwable e) {
        VocabularySpire.log("exam", e);
        if (exam() == null) { error = null; ui.examInfo("考试暂时无法开启，机会保留。\n" + e.getClass().getSimpleName()); }
        else { error = "考试进度暂未完成保存。请检查可用空间后重试。\n" + e.getClass().getSimpleName(); ui.openExam(); }
    }
}
