package vocabularyspire;

import com.google.gson.Gson;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Probability enumeration, real modifier API, and UI/checkpoint integration without a game jar. */
public final class ExamTests {
    private static int checks;
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); checks++; }
    static AbstractCard card(String id, int damage, int block) {
        AbstractCard c = new AbstractCard(); c.cardID = id; c.name = id; c.baseDamage = damage; c.baseBlock = block;
        c.rawDescription = (damage >= 0 ? "造成 !D! 点伤害。" : "") + (block >= 0 ? "获得 !B! 点格挡。" : ""); return c;
    }
    private static AbstractCard copyCard(AbstractCard original) {
        AbstractCard c = card(original.cardID, original.baseDamage, original.baseBlock);
        ExamCardModifier mod = ExamCards.modifier(original);
        if (mod != null) {
            ExamCardModifier saved = new Gson().fromJson(new Gson().toJson(mod), ExamCardModifier.class);
            basemod.helpers.CardModifierManager.addModifier(c, saved);
        }
        return c;
    }
    static final class Game implements ExamGame {
        Object player = new Object(); String battle = "1:1:JawWorm";
        boolean approved = true, complete = true, failSave;
        int saves; List<AbstractCard> cards = new ArrayList<AbstractCard>();
        public Object player() { return player; }
        public String signature() { return "seed:IRONCLAD"; }
        public String battleKey() { return battle; }
        public boolean postCombat() { return complete; }
        public boolean approved() { return approved; }
        public List<AbstractCard> deck() { return cards; }
        public void save() throws IOException { if (failSave) throw new IOException("fixture full disk"); saves++; }
    }
    private static Course course() throws Exception {
        StringBuilder words = new StringBuilder();
        for (int i = 0; i < 40; i++) words.append("word").append(i).append(",词义").append(i).append('\n');
        return Course.single("01.csv", WordLists.parse(words.toString()));
    }
    private static Overlay overlay(Path dir, Course course) throws Exception {
        Storage storage = new Storage(dir.toFile()); storage.installCourse(course);
        MasteryProgress progress = new MasteryProgress();
        for (int i = 0; i < 20; i++) for (int n = 0; n < 3; n++) progress.answer(course.chapters.get(0).wordKey(i), true);
        storage.saveProgress(progress); return new Overlay(storage, course);
    }
    private static Random roll(final int value) {
        return new Random(42) { @Override public int nextInt(int bound) { return bound == 100 ? value : super.nextInt(bound); } };
    }
    private static void uiAnswer(boolean yes) { OverlayTests.click(960, 335); OverlayTests.click(yes ? 1180 : 740, 335); }
    private static void select(ExamController exams, int index, String stat) {
        exams.selectCard(index); exams.tick(); exams.selectStat(stat); exams.tick();
    }
    public static void run() throws Exception {
        System.setProperty("vocabularyspire.test.gameReady", "true");
        for (int correct = 0; correct <= 20; correct++) {
            int success = 0, penalties = 0;
            for (int value = 0; value < 100; value++) {
                int effect = ExamRules.outcome(correct, value);
                if (effect == 1) success++; if (effect == -1) penalties++;
            }
            int expectedFailure = correct <= 15 ? 90 - 2 * correct : 60 - 3 * (correct - 15);
            check(ExamRules.failurePercent(correct) == expectedFailure, "failure curve at " + correct);
            check(success == 100 - expectedFailure, "exact uniform success probability at " + correct);
            check(penalties == (correct < 10 ? expectedFailure : 0), "penalty cutoff at " + correct);
        }
        Path root = Files.createTempDirectory("vocabularyspire-exams-");
        try {
            Course course = course(); Overlay ui = overlay(root.resolve("first"), course);
            MasteryProgress progress = ui.progress();
            Set<String> orders = new HashSet<String>();
            for (int seed = 0; seed < 50; seed++) {
                ExamSession sample = ExamSession.create("battle", course, progress, new Random(seed));
                int known = 0; Set<String> keys = new HashSet<String>(); String order = "";
                for (ExamSession.Question q : sample.questions) { if (q.wasMastered) known++; keys.add(q.key); order += q.english + ","; }
                check(sample.questions.size() == 20 && known == 10 && keys.size() == 20, "ten unique from each pool"); orders.add(order);
                check(sample.roll >= 0 && sample.roll < 100, "one bounded lottery roll");
            }
            check(orders.size() > 45, "sampling order is randomized");
            check(ExamSession.create("battle", course, new MasteryProgress(), new Random(1)).questions.size() == 20, "one pool fills the other pool");

            AbstractCard both = card("both", 6, 5), empty = card("power", -1, -1);
            check(ExamCards.eligible(both) && !ExamCards.eligible(empty), "statless cards excluded");
            check(ExamCards.eligible(card("zero", 0, -1)), "real zero-damage variable can be strengthened");
            ExamCardModifier mod = ExamCards.mark(both, "token"); mod.damageDelta = 2; mod.blockDelta = -10;
            check(mod.modifyBaseDamage(6, DamageInfo.DamageType.NORMAL, both, null) == 8, "real BaseMod damage callback changes combat damage");
            check(mod.modifyBaseBlock(5, both) == 0, "block never goes negative");
            ExamCardModifier copied = (ExamCardModifier) mod.makeCopy();
            check(copied.cardToken.equals("token") && copied.damageDelta == 2 && copied.blockDelta == -10, "combat copies preserve both deltas and saved identity");
            check(ExamCards.value(copyCard(both), "DAMAGE") == 8, "Gson modifier round trip retains strengthening");
            check(mod.modifyDescription("text", both).contains("伤害+2"), "card description exposes permanent modifiers");

            Game game = new Game(); game.cards.add(empty); game.cards.add(card("same", 6, 5)); game.cards.add(card("same", 6, -1));
            ExamRunSave run = new ExamRunSave(); ExamController controller = new ExamController(ui, run, game, roll(99));
            OverlayTests.use(ui);
            game.approved = false; check(!controller.begin(game.battle), "relic required before entering exam");
            game.approved = true;
            check(!controller.begin(game.battle) && controller.ownsFlow(), "optional reward locks flow once accepted");
            controller.tick(); check(game.saves == 1, "begin snapshot is delayed until next update after reward claim");
            OverlayTests.back(); check(controller.ownsFlow() && OverlayTests.tick(false, 0, 0), "back cannot leave card selection");
            OverlayTests.click(960, 760); // First eligible card, deck index 1.
            check(controller.exam().cardIndex == 1 && "STAT".equals(controller.exam().stage), "UI hides statless card and selects correct original index");
            controller.tick(); OverlayTests.back();
            check("STAT".equals(controller.exam().stage), "back cannot leave stat selection");
            OverlayTests.click(1200, 490); controller.tick();
            check("QUESTIONS".equals(controller.exam().stage) && "BLOCK".equals(controller.exam().stat), "choose block before first question");
            check(ExamCards.value(game.cards.get(1), "BLOCK") == 5, "selection has no premature effect");
            ExamRunSave.State nativeStart = run.onSave(); AbstractCard nativeCard = copyCard(game.cards.get(1));
            String order = new Gson().toJson(controller.exam().questions); int lottery = controller.exam().roll;
            OverlayTests.back(); check("QUESTIONS".equals(controller.exam().stage), "back cannot leave question flow");
            ui.enqueue("unrelated card callback"); check(controller.exam().index == 0, "ordinary quiz callback cannot alter exam");
            String first = controller.exam().current().key;
            int remembered = ui.progress().get(first).remembered;
            uiAnswer(true);
            check(controller.exam().index == 1 && controller.exam().correct == 1 && ui.progress().get(first).remembered == remembered, "successful lottery answer changes score only, without learning credit");
            OverlayTests.tick(true, 1180, 335); OverlayTests.tick(true, 1180, 335); OverlayTests.tick(false, 1180, 335);
            check(controller.exam().index == 1, "repeat answer touch without reveal cannot grade next question");

            // Restart from a native snapshot older than the lightweight exam checkpoint.
            Overlay restarted = new Overlay(ui.storage, course); Game restoredGame = new Game();
            restoredGame.cards.add(card("power", -1, -1)); restoredGame.cards.add(nativeCard); restoredGame.cards.add(card("same", 6, -1));
            ExamRunSave restoredRun = new ExamRunSave(); restoredRun.onLoad(nativeStart);
            ExamController restored = new ExamController(restarted, restoredRun, restoredGame, roll(0)); restored.tick();
            check(restored.exam().index == 1 && restored.exam().roll == lottery, "restart restores answered position and fixed roll");
            check(new Gson().toJson(restored.exam().questions).replaceAll("\\\"answer\\\":1", "\\\"answer\\\":-1").contains("word"), "restored sample contains original words");
            for (int i = 0; i < 20; i++) check(restored.exam().questions.get(i).english.equals(controller.exam().questions.get(i).english), "restart preserves exact question order");
            check(restarted.progress().get(first).remembered == remembered, "replaying a successful lottery answer never creates learning credit");
            OverlayTests.use(restarted);
            for (int i = 1; i < 20; i++) uiAnswer(true);
            check("RESULT".equals(restored.exam().stage) && restored.exam().correct == 20, "twenty saved answers settle once");
            check(ExamCards.value(restoredGame.cards.get(1), "BLOCK") == 6 && ExamCards.value(restoredGame.cards.get(1), "DAMAGE") == 6, "success modifies only chosen block");
            check(ExamCards.modifier(restoredGame.cards.get(2)) == null, "duplicate card ID does not modify unselected copy");
            restored.answer(true); restored.tick();
            check(ExamCards.value(restoredGame.cards.get(1), "BLOCK") == 6, "extra answer after settlement cannot strengthen twice");
            OverlayTests.back(); check(restored.ownsFlow(), "result must be acknowledged before exit");
            OverlayTests.click(960, 310);
            check(!restored.ownsFlow() && restoredRun.state().completed.contains(restoredGame.battle), "result closes and battle is consumed");
            check(restored.begin(restoredGame.battle) && !restored.ownsFlow(), "stale reward consumes without a second exam");

            // An old native snapshot plus a newer DONE journal must apply the absolute result exactly once.
            Game oldNativeGame = new Game(); oldNativeGame.cards.add(empty); oldNativeGame.cards.add(copyCard(nativeCard));
            ExamRunSave oldNativeRun = new ExamRunSave(); oldNativeRun.onLoad(nativeStart);
            Overlay recoveredUI = new Overlay(ui.storage, course);
            ExamController recovered = new ExamController(recoveredUI, oldNativeRun, oldNativeGame, roll(0)); recovered.tick();
            check(ExamCards.value(oldNativeGame.cards.get(1), "BLOCK") == 6 && !recovered.ownsFlow(), "completed journal recovers lost native card effect");
            recovered.tick(); check(ExamCards.value(oldNativeGame.cards.get(1), "BLOCK") == 6, "completed recovery does not stack");
            ExamRunSave.State currentNative = oldNativeRun.onSave(); ExamCards.modifier(oldNativeGame.cards.get(1)).blockDelta = 4;
            ExamRunSave upToDate = new ExamRunSave(); upToDate.onLoad(currentNative);
            ExamController after = new ExamController(new Overlay(ui.storage, course), upToDate, oldNativeGame, roll(0)); after.tick();
            check(ExamCards.value(oldNativeGame.cards.get(1), "BLOCK") == 9, "up-to-date native save does not reapply old result over later changes");

            // Both pools must remain sufficient, including a completed course.
            for (Chapter chapter : course.chapters) for (int i = 0; i < chapter.words.size(); i++)
                for (int n = recoveredUI.progress().get(chapter.wordKey(i)).streak; n < 3; n++) recoveredUI.progress().answer(chapter.wordKey(i), true);
            Game allKnownGame = new Game(); allKnownGame.cards.add(card("strike", 6, -1));
            ExamController allKnown = new ExamController(recoveredUI, new ExamRunSave(), allKnownGame, roll(99));
            check(!allKnown.begin(allKnownGame.battle) && allKnown.ownsFlow(), "all-mastered pool can fill all twenty questions");

            for (int correct : new int[] {0, 9, 10, 15, 20}) {
                Overlay grading = overlay(root.resolve("grade" + correct), course); Game gradingGame = new Game(); gradingGame.cards.add(card("strike", 1, -1));
                ExamController exam = new ExamController(grading, new ExamRunSave(), gradingGame, roll(0));
                check(!exam.begin(gradingGame.battle) && exam.ownsFlow(), "grading exam opens without consuming native reward before completion"); select(exam, 0, "DAMAGE");
                for (int q = 0; q < 20; q++) exam.answer(q < correct);
                check(exam.exam().delta == (correct < 10 ? -1 : 0), "failed lottery penalty at " + correct);
                check(ExamCards.value(gradingGame.cards.get(0), "DAMAGE") == (correct < 10 ? 0 : 1), "attack result at " + correct);
                exam.closeResult();
                check(!exam.ownsFlow(), "grading result releases flow");
            }

            Overlay failureUI = overlay(root.resolve("failure"), course); Game failureGame = new Game(); failureGame.cards.add(card("strike", 6, -1));
            ExamController failure = new ExamController(failureUI, new ExamRunSave(), failureGame, roll(99));
            failure.begin(failureGame.battle); failureGame.failSave = true; failure.tick();
            check(failure.error() != null && failure.ownsFlow(), "native save failure keeps exam locked and retryable");
            failureGame.failSave = false; failure.retry(); check(failure.error() == null, "native save retry resumes same exam");
            select(failure, 0, "DAMAGE");
            Path progressPath = failureUI.storage.directory.toPath().resolve("progress.properties"), backup = progressPath.resolveSibling("backup");
            Files.move(progressPath, backup); Files.createDirectory(progressPath); Files.write(progressPath.resolve("keep"), new byte[] {1});
            String failedKey = failure.exam().current().key; int oldForgotten = failureUI.progress().get(failedKey).forgotten;
            failure.answer(false);
            check(failure.exam().index == 1 && failure.error() != null, "journal precedes grade save failure");
            failure.answer(false); check(failure.exam().index == 1, "cannot answer again until failed save is resolved");
            Files.delete(progressPath.resolve("keep")); Files.delete(progressPath); Files.move(backup, progressPath);
            failure.retry();
            check(failure.error() == null && failureUI.storage.loadProgress().get(failedKey).forgotten == oldForgotten + 1, "grade save retry records forgotten count exactly once");
            ExamRunSave.State beforeLoad = failure.run.onSave(); Game combatGame = new Game(); combatGame.complete = false; combatGame.cards.add(copyCard(failureGame.cards.get(0)));
            ExamRunSave combatRun = new ExamRunSave(); combatRun.onLoad(beforeLoad);
            Overlay combatUI = new Overlay(failureUI.storage, course); ExamController combat = new ExamController(combatUI, combatRun, combatGame, roll(0)); combat.tick();
            check(combatRun.needsRecovery(), "pre-battle save does not interrupt unfinished combat with postcombat exam");
            combatGame.complete = true; combat.tick(); check(!combatRun.needsRecovery() && combat.exam().index == 1, "same battle completion resumes fixed exam");
            combat.reset(); check(!combat.ownsFlow() && combat.run.state().completed.isEmpty(), "new character clears run-specific effects and consumed battles");
        } finally {
            try (java.util.stream.Stream<Path> paths = Files.walk(root)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> { try { Files.delete(path); } catch (IOException e) { throw new RuntimeException(e); } });
            }
        }
        System.out.println("PASS: " + checks + " exam probability / modifier / UI / checkpoint checks (game fixtures)");
    }
}
