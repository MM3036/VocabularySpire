package vocabularyspire;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;

final class JourneyController {
   final JourneyRunSave run;
   private final Overlay ui;
   private final JourneyGame game;
   private final Random random;
   private final boolean lifetimeFailures;
   private final ApprovalRunSave legacyApproval;
   private boolean pendingGrades;
   private boolean terminal;
   private String error;
   private JourneyRunSave.State pending;
   private long checkedVersion = -1L;
   private Course checkedCourse;
   private Object boundPlayer;
   private long appliedHealthRevision = -1L;
   private long appliedDeathRevision = -1L;
   static final long FAILURE_DIALOGUE_NANOS = 2500000000L;
   private boolean failedResultWaiting;
   private long failedResultShownAt;

   JourneyController(Overlay var1, JourneyRunSave var2, JourneyGame var3, Random var4, boolean var5) {
      this(var1, var2, var3, var4, var5, null);
   }

   JourneyController(Overlay var1, JourneyRunSave var2, JourneyGame var3, Random var4, boolean var5, ApprovalRunSave var6) {
      this.ui = var1;
      this.run = var2;
      this.game = var3;
      this.random = var4;
      this.lifetimeFailures = var5;
      this.legacyApproval = var6;
      var2.directory(var1.storage.directory);
      var2.catalog(var1.storage, var1::notebookCourse);
      var1.journey = this;
   }

   private JourneyRunSave.State state() {
      return this.pending == null ? this.run.state() : this.pending;
   }

   DeathReview death() {
      return this.state().death;
   }

   String error() {
      return this.error;
   }

   boolean terminal() {
      return this.terminal || this.state().heartKilled || this.state().endReason != null;
   }

   void prepareRoom() throws Exception {
      this.ensure();
   }

   boolean vanilla() {
      return this.state().gameMode == GameMode.VANILLA;
   }

   void gameMode(GameMode mode) throws IOException {
      JourneyRunSave.State updated = this.run.copy();
      updated.gameMode = mode;
      this.run.commit(updated);
   }

   void roomLethal() throws Exception {
      if (!this.interceptDeath()) {
         this.forceDefeat();
      }
   }

   boolean ownsFlow() {
      return this.error != null || this.actPending() || this.death() != null && this.death().active();
   }

   void reset() {
      this.run.reset();
      this.pending = null;
      this.error = null;
      this.pendingGrades = this.terminal = this.failedResultWaiting = false;
      this.checkedVersion = -1L;
      this.checkedCourse = null;
      this.boundPlayer = null;
      this.appliedHealthRevision = this.appliedDeathRevision = -1L;
      this.ui.closeJourney();
   }

   private void commit(JourneyRunSave.State var1) throws Exception {
      this.pending = var1;
      this.run.commit(var1);
      this.pending = null;
   }

   private void ensure() throws Exception {
      if (this.state().endReason != null) {
         this.ui.releaseScope022();
      } else {
         Object var1 = this.game.player();
         this.run.bind(var1, this.game.signature());
         if (this.legacyApproval != null) {
            this.legacyApproval.bind(var1);
         }

         this.ui.syncGameMode(this.state().gameMode);
         this.ui.applyScope(this.state().selectedChapters);
         if (this.state().selectedChapters != null && !this.state().scopeReady) {
            if (this.state().scopeResetToken != null) {
               // Finish an interrupted scope reset written by an older version.
               this.ui.progress().clearSelected(this.ui.course(), this.state().scopeResetToken);
               this.ui.storage.saveProgress(this.ui.progress());
               this.ui.refreshLearning();
            } else {
               this.ui.storage.saveRunSelection(this.ui.notebookCourse(), this.state().selectedChapters);
            }
            JourneyRunSave.State confirmed = this.run.copy();
            confirmed.scopeReady = true;
            this.commit(confirmed);
         }

         if (!this.vanilla() && this.state().rulesVersion < 1) {
            JourneyRunSave.State var8 = this.run.copy();
            var8.rulesVersion = 1;
            var8.pressure = new HashMap<>();

            for (Chapter var3 : this.ui.course().chapters) {
               for (int var5 = 0; var5 < var3.words.size(); var5++) {
                  String var6 = var3.wordKey(var5);
                  Integer var7 = var8.runFailures.get(var6);
                  if (var7 != null && var7 > 0) {
                     var8.pressure.put(var6, var7);
                  }
               }
            }

            if (var8.scrollGiftDone && var8.scrollGiftStage == 0) {
               var8.scrollGiftStage = 3;
               var8.bladeRevision = var8.preparedRevision = var8.upgradeRevision = var8.scrollGiftRevision;
            }

            var8.pressureAct = this.act();
            this.commit(var8);
         }

         RiverReview var9 = this.vanilla() ? null : RiverState.of(this.state()).review;
         if (var9 != null) {
            long var10 = this.ui.progress().revision();
            var9.replay(this.ui.progress());
            if (var10 != this.ui.progress().revision()) {
               this.ui.storage.saveProgress(this.ui.progress());
               this.ui.refreshLearning();
            }
         }

         if (this.boundPlayer != var1) {
            this.boundPlayer = var1;
            this.appliedHealthRevision = this.appliedDeathRevision = this.run.nativeRevision();
            this.checkedVersion = -1L;
            this.checkedCourse = null;
            if (this.ui.suspended != this.state().reviewsSuspended) {
               this.ui.restoreReviewPause(this.state().reviewsSuspended);
            }
         }

         if (this.vanilla()) {
            if (!this.state().initialized) {
               JourneyRunSave.State initialized = this.run.copy();
               initialized.initialized = true;
               this.observe(initialized);
               this.commit(initialized);
            }
            return;
         }

         if (!this.state().initialized || !this.state().studyHealthInitialized) {
            JourneyRunSave.State var11 = this.run.copy();
            var11.initialized = true;
            var11.studyHealthInitialized = true;
            var11.studyRuleSignature = this.ui.activeRules().signature();
            var11.masteryRewardGateVersion = 1;
            this.observe(var11);
            this.commit(var11);
         }

         if (this.state().masteryRewardGateVersion < 1) {
            JourneyRunSave.State var12 = this.run.copy();
            var12.masteryRewardGateVersion = 1;
            var12.rewardRemainder = 0;
            this.observe(var12);
            this.commit(var12);
         }

         if (!this.ui.activeRules().signature().equals(this.state().studyRuleSignature)) {
            this.rebaseRules();
         }

         if (this.death() != null && "QUESTIONS".equals(this.death().stage) && this.death().questions.size() > 100) {
            JourneyRunSave.State var13 = this.run.copy();
            var13.death.limitUnfinished();
            this.commit(var13);
         }
      }
   }

   private int act() throws Exception {
      return Integer.parseInt(this.game.battleKey().split(":", 2)[0]);
   }

   boolean actPending() {
      return this.state().actReview != null && (!this.state().actReview.finished() || this.state().actReview.resultPending);
   }

   void selectScope(Set<String> var1) {
      try {
         if (this.error != null || !this.ui.selectingScope() || this.game.player() == null) {
            return;
         }

         this.run.bind(this.game.player(), this.game.signature());
         JourneyRunSave.State var2 = this.run.copy();
         var2.isolatedStudy = true;
         var2.selectedChapters = new HashSet<>(var1);
         var2.scopeResetToken = null;
         var2.scopeReady = false;
         this.commit(var2);
         this.ensure();
         this.ui.scopeConfirmed();
      } catch (LinkageError | Exception var3) {
         this.fail(var3);
      }
   }

   boolean includeChapters(Set<String> chapters) {
      if (chapters == null || chapters.isEmpty() || this.error != null || this.terminal()
            || this.state().selectedChapters == null || this.state().endReason != null) return false;
      try {
         JourneyRunSave.State updated = this.run.copy();
         boolean changed = updated.selectedChapters.addAll(chapters);
         if (!changed) return true;
         updated.scopeReady = true;
         this.commit(updated);
         this.ui.storage.saveRunSelection(this.ui.notebookCourse(), updated.selectedChapters);
         this.checkedCourse = null;
         this.checkedVersion = -1L;
         this.courseChanged();
         return this.error == null;
      } catch (LinkageError | Exception error) {
         this.fail(error);
         return false;
      }
   }

   boolean replaceScope(Set<String> chapters) {
      if (this.terminal() || this.state().selectedChapters == null) return true;
      try {
         JourneyRunSave.State updated = this.run.copy();
         updated.selectedChapters = new HashSet<>(chapters);
         updated.scopeReady = false;
         this.commit(updated);
         this.ensure();
         this.checkedCourse = null;
         this.checkedVersion = -1L;
         return true;
      } catch (Exception | LinkageError error) {
         this.fail(error);
         return false;
      }
   }

   boolean prepareAct() {
      try {
         if (!this.terminal() && this.game.player() != null && !this.ui.selectingScope()) {
            this.ensure();
            if (this.vanilla()) return this.error == null;
            int var1 = this.act();
            if (this.state().pressureAct == 0) {
               JourneyRunSave.State var2 = this.run.copy();
               var2.pressureAct = var1;
               this.commit(var2);
            }

            if (var1 > this.state().pressureAct) {
               JourneyRunSave.State var4 = this.run.copy();
               var4.pressureAct = var1;
               var4.actReview = ActReview.create(var1, this.ui.course(), var4.pressure);
               if (var4.actReview.finished()) {
                  NotebookState.of(var4).updateFailures(var4.actReview);
               }

               this.commit(var4);
            }

            if (this.actPending()) {
               this.ui.openActReview();
               return false;
            } else {
               return this.error == null;
            }
         } else {
            return false;
         }
      } catch (LinkageError | Exception var3) {
         this.fail(var3);
         return false;
      }
   }

   void answerAct(boolean var1) {
      if (this.error == null && this.actPending() && !this.state().actReview.finished()) {
         try {
            JourneyRunSave.State var2 = this.run.copy();
            if (!var1) {
               StudyExport.recordReportMiss(var2, var2.actReview.current().key);
            }

            var2.actReview.answer(var2.pressure, var1);
            if (var2.actReview.finished()) {
               this.settleAct(var2);
            }

            this.commit(var2);
            this.ui.actChanged();
         } catch (LinkageError | Exception var3) {
            this.fail(var3);
         }
      }
   }

   private void settleAct(JourneyRunSave.State var1) {
      ActReview var2 = var1.actReview;
      var2.resultPending = true;
         var2.resultPressure = new EnemyPressure.Snapshot(this.ui.course(), var1.pressure, var2.act, 0, false, EnemyPressure.scoreGuideEquipped());
      NotebookState.of(var1).updateFailures(var2);
   }

   void closeActResult() {
      if (this.error == null && this.actPending() && this.state().actReview.finished()) {
         try {
            JourneyRunSave.State var1 = this.run.copy();
            var1.actReview.resultPending = false;
            this.commit(var1);
            this.ui.closeActReview();
         } catch (LinkageError | Exception var2) {
            this.fail(var2);
         }
      }
   }

   private void observe(JourneyRunSave.State var1) {
      for (Chapter var2 : this.ui.course().chapters) {
         for (int var4 = 0; var4 < var2.words.size(); var4++) {
            String var5 = var2.wordKey(var4);
            MasteryProgress.Record var6 = this.ui.progress().get(var5);
            JourneyRunSave.ProgressObservation var7 = var1.observation(var5);
            if (var7.empty()) {
               var7.failures = var6.forgotten;
               var7.remembered = var6.remembered;
               var7.failureStreak = var6.failureStreak;
               var7.masteryStreak = var6.streak;
               var7.passed = var6.passed || var6.streak >= 3;
               var1.observation(var5, var7);
            }
         }
      }
   }

   private static void putSparse(Map<String, Integer> var0, String var1, int var2) {
      if (var2 == 0) {
         var0.remove(var1);
      } else {
         var0.put(var1, var2);
      }
   }

   private void compactZeroBaselines() {
      JourneyRunSave.State var1 = this.state();
      removeZeros(var1.runFailures);
      removeZeros(var1.pressure);
   }

   private static void removeZeros(Map<String, Integer> var0) {
      Iterator var1 = var0.entrySet().iterator();

      while (var1.hasNext()) {
         Integer var2 = (Integer)((Entry)var1.next()).getValue();
         if (var2 == null || var2 == 0) {
            var1.remove();
         }
      }
   }

   private void rebaseRules() throws Exception {
      JourneyRunSave.State var1 = this.run.copy();
      var1.studyRuleSignature = this.ui.activeRules().signature();
      var1.rewardRemainder = 0;

      if (!var1.isolatedStudy) {
         for (String key : this.allKeys(this.ui.course())) {
            MasteryProgress.Record record = this.ui.progress().get(key);
            JourneyRunSave.ProgressObservation value = new JourneyRunSave.ProgressObservation();
            value.failures = record.forgotten;
            value.remembered = record.remembered;
            value.failureStreak = record.failureStreak;
            value.masteryStreak = record.streak;
            value.passed = record.passed || record.streak >= 3;
            var1.observation(key, value);
         }
      }

      this.commit(var1);
   }

   boolean setReviewPause(boolean var1) {
      try {
         if (this.game.player() != null) {
            this.ensure();
            JourneyRunSave.State var2 = this.run.copy();
            var2.reviewsSuspended = var1;
            this.commit(var2);
         }

         return true;
      } catch (LinkageError | Exception var3) {
         this.fail(var3);
         return false;
      }
   }

   void rulesChanged() {
      try {
         if (this.game.player() != null) {
            this.ensure();
         }
      } catch (LinkageError | Exception var2) {
         this.fail(var2);
      }
   }

   void healthApplied(long var1) {
      this.appliedHealthRevision = Math.max(this.appliedHealthRevision, var1);
   }

   int rewardTotal() {
      return this.state().rewardedMaxHp;
   }

   int rewardPendingWords() {
      return this.state().rewardRemainder;
   }

   int nextLoss(String var1) {
      StudyHealthRules var2 = this.ui.activeRules();
      if (this.state().isolatedStudy) {
         return var2.nextLoss(this.localErrors(var1, var2.consecutive));
      }
      MasteryProgress.Record var3 = this.ui.progress().get(var1);
      int var4 = var2.consecutive
         ? var3.failureStreak
         : (this.lifetimeFailures ? var3.forgotten : (this.state().runFailures.containsKey(var1) ? this.state().runFailures.get(var1) : 0));
      return var2.nextLoss(var4);
   }

   int localErrors(String key, boolean consecutive) {
      return consecutive ? Math.max(0, -this.state().streak(key)) : this.state().runFailures.getOrDefault(key, 0);
   }

   boolean restartChapterStudy(Course course, boolean rapidOnly) {
      if (!this.state().isolatedStudy || this.terminal()) return true;
      try {
         JourneyRunSave.State next = this.run.copy();
         for (String key : this.allKeys(course)) {
            next.rapidChecks.remove(key);
            if (!rapidOnly && next.streak(key) > 0) next.streak(key, 0);
         }
         next.runMasteryRevision++;
         this.commit(next);
         return true;
      } catch (LinkageError | Exception error) {
         this.fail(error);
         return false;
      }
   }

   void courseChanged() {
      if (!this.terminal()) {
         try {
            if (this.game.player() == null) {
               return;
            }

            this.ensure();
            JourneyRunSave.State var1 = this.run.copy();
            this.observe(var1);
            this.commit(var1);
            this.checkedVersion = -1L;
         } catch (LinkageError | Exception var2) {
            this.fail(var2);
         }
      }
   }

   void tick() {
      this.tickAt(System.nanoTime());
   }

   void tickAt(long var1) {
      if (this.error == null) {
         try {
            if (this.terminal && this.state().endReason != null) {
               this.reportPrompt();
               return;
            }

            if (this.game.player() == null) {
               return;
            }

            this.ensure();
            if (this.state().heartKilled && this.state().endReason == null) {
               this.endRun("胜利");
               return;
            }

            if (this.state().endReason != null && !this.run.recovering()) {
               this.terminal = true;
               this.reportPrompt();
               return;
            }

            if (this.terminal) {
               return;
            }

            if (this.vanilla()) {
               if (this.run.recovering()) {
                  this.syncPenalties();
                  this.run.recovered();
               }
               if (this.state().endReason != null) {
                  this.terminal = true;
                  this.reportPrompt();
               }
               return;
            }

            if (this.run.recovering()) {
               JourneyRunSave.HealthChange var3 = this.state().health;
               if (var3 != null && var3.revision > this.run.nativeRevision() && var3.battleKey.equals(this.game.battleKey())) {
                  this.game.maxHp(var3.maxAfter);
                  this.appliedHealthRevision = var3.revision;
                  if (var3.maxAfter == 0) {
                     this.forceDefeat();
                     this.run.recovered();
                     return;
                  }
               }

               DeathReview var4 = this.death();
               if (var4 != null && var4.battleKey.equals(this.game.battleKey())) {
                  if (var4.active()) {
                     this.game.holdDeath();
                     this.pendingGrades = var4.index > 0;
                     this.ui.openDeathCheck();
                     this.settleDeath();
                  } else if (var4.resultRevision > this.run.nativeRevision()) {
                     this.applyDeathResult();
                  }
               } else if (var4 != null && var4.active()) {
                  return;
               }

               this.run.recovered();
               this.syncPenalties();
               if (this.terminal) {
                  return;
               }
            }

            if (this.state().endReason != null) {
               this.terminal = true;
               this.reportPrompt();
               return;
            }

            if (!this.prepareAct()) {
               return;
            }

            this.game.blessingUsed(this.state().blessingUsed);
            if (this.death() != null && "RESULT".equals(this.death().stage) && this.death().revivalPercent == 0) {
               if (!this.failedResultWaiting) {
                  this.failedResultWaiting = true;
                  this.failedResultShownAt = var1;
               }

               if (var1 - this.failedResultShownAt >= 2500000000L) {
                  this.finishDeath(false);
               }
            } else {
               this.failedResultWaiting = false;
            }

            if (this.terminal || this.error != null) {
               return;
            }

            if (!this.ownsFlow() && (this.ui.riverRealm == null || !this.ui.riverRealm.ownsFlow()) && this.game.hp() > 0) {
               this.award();
            }
         } catch (LinkageError | Exception var5) {
            this.fail(var5);
         }
      }
   }

   private boolean award() throws Exception {
      if (this.vanilla()) return false;
      if (this.checkedCourse == this.ui.course() && this.checkedVersion == this.state().masteryRevision(this.ui.progress())) {
         return false;
      } else {
         int var1 = this.game.learningRelicStage();
         int var2 = Math.max(this.state().relicStage, var1);
         int var3 = Math.max(0, var2);

         for (int var4 : this.state().awards) {
            var3 = Math.max(var3, var4);
         }

         if (this.legacyApproval != null && this.legacyApproval.earned()) {
            var3 = Math.max(var3, 1);
         }

         int highestStage = LearningRelics.STAGES[LearningRelics.STAGES.length - 1];
         if (var3 < highestStage) {
            JourneyRunSave.State current = this.state();
            int completedChapters = ChapterMilestones.completedCount(this.ui.course(),
               key -> current.mastered(key, this.ui.progress()), highestStage);
            for (int stage : LearningRelics.STAGES) {
               if (stage <= completedChapters) var3 = Math.max(var3, stage);
            }
         }

         if (this.state().relicStage != var3) {
            JourneyRunSave.State var10 = this.run.copy();
            var10.relicStage = var3;

            for (int var13 : LearningRelics.STAGES) {
               if (var13 > 0 && var13 <= var3) {
                  var10.awards.add(var13);
               }
            }

            this.commit(var10);
         }

         this.game.replaceLearningRelic(var3, this.state().blessingUsed);
         if (var3 >= 1 && this.legacyApproval != null) {
            this.legacyApproval.grant();
         }

         if (var3 > var2) {
            this.ui.notice = var3 == 0 ? "开局获得“重生回到考试前...”" : "学习遗物已进阶为“" + LearningRelics.name(var3) + "”";
         }

         boolean var11 = var2 < 1 && var3 >= 1;
         if (var11) {
            this.ui.approvalGranted();
         }

         this.checkedCourse = this.ui.course();
         this.checkedVersion = this.state().masteryRevision(this.ui.progress());
         return var11;
      }
   }

   boolean updateRelic() {
      if (!this.terminal() && this.error == null && !this.ui.selectingScope() && (this.ui.riverRealm == null || !this.ui.riverRealm.ownsFlow())) {
         try {
            if (this.game.player() != null && this.game.hp() > 0) {
               this.ensure();
               return this.award();
            } else {
               return false;
            }
         } catch (LinkageError | Exception var2) {
            this.fail(var2);
            return false;
         }
      } else {
         return false;
      }
   }

   boolean afterGrade() {
      if (!this.terminal() && !this.state().heartKilled) {
         try {
            if (this.game.player() == null) {
               return true;
            } else {
               this.ensure();
               this.syncPenalties();
               if (!this.terminal) {
                  this.award();
               }

               return !this.terminal && this.error == null;
            }
         } catch (LinkageError | Exception var2) {
            this.fail(var2);
            return false;
         }
      } else {
         return false;
      }
   }

   boolean afterGrade(String var1, MasteryProgress.Record var2, MasteryProgress.Record var3) {
      if (!this.terminal() && !this.state().heartKilled) {
         try {
            if (this.game.player() == null) {
               return true;
            } else {
               this.ensure();
               if (this.state().isolatedStudy || this.vanilla()) {
                  this.syncPenalties(var1);
                  if (!this.terminal) this.award();
                  return !this.terminal && this.error == null;
               }
               this.compactZeroBaselines();
               int var4 = this.ui.progress().target();
               boolean var5 = var2.streak < var4 && var3.streak >= var4;
               boolean var6 = var3.forgotten > var2.forgotten;
               if (!var5 && !var6) {
                  return true;
               } else {
                  this.syncPenalties(var1);
                  if (!this.terminal && var5) {
                     this.award();
                  }

                  return !this.terminal && this.error == null;
               }
            }
         } catch (LinkageError | Exception var7) {
            this.fail(var7);
            return false;
         }
      } else {
         return false;
      }
   }

   private void syncPenalties() throws Exception {
      this.syncPenalties(null);
   }

   private void syncPenalties(String var1) throws Exception {
      JourneyRunSave.State var2 = this.run.copy();
      boolean gameplayExtras = !this.vanilla();
      long var3 = 0L;
      long var5 = 0L;
      boolean var7 = false;
      StudyHealthRules var8 = this.ui.activeRules();

      for (String var10 : var1 == null ? this.allKeys(this.ui.course()) : Collections.singleton(var1)) {
         MasteryProgress.Record var12 = this.ui.progress().get(var10);
         int var13 = var12.forgotten;
         JourneyRunSave.ProgressObservation var14 = var2.observation(var10);
         int var15 = var14.masteryStreak;
         int localBefore = var2.streak(var10);
         int newCorrect = Math.max(0, var12.remembered - var14.remembered);
         int newMisses = Math.max(0, var13 - var14.failures);
         if (var15 != var12.streak) {
            var14.masteryStreak = var12.streak;
            var7 = true;
         }

         int var16 = var14.failures;
         if (var13 > var16) {
            Integer var17 = var2.runFailures.get(var10);
            int var18 = var17 == null ? 0 : var17;
            int var19 = (int)Math.min(2147483647L, (long)var18 + var13 - var16);
            int var20 = this.lifetimeFailures ? var16 : var18;
            int var21 = this.lifetimeFailures ? var13 : var19;
            if (var8.consecutive) {
               var21 = var12.failureStreak;
               var20 = var14.remembered == var12.remembered ? var14.failureStreak : Math.max(0, var21 - (var13 - var16));
            }
            if (var2.isolatedStudy) {
               var20 = var8.consecutive ? Math.max(0, -localBefore) : var18;
               var21 = var8.consecutive ? addCount(var20, newMisses) : var19;
               if (var8.consecutive && newCorrect > 0) {
                  // A recovery may contain both outcomes. Only the trailing misses can form the current streak.
                  var20 = 0;
                  var21 = Math.min(newMisses, var12.failureStreak);
               }
            }

            if (gameplayExtras) {
               var3 = Math.min(2147483647L, var3 + var8.lossBetween(var20, var21));
               int pressure = var2.pressure.getOrDefault(var10, 0);
               putSparse(var2.pressure, var10, addCount(pressure, newMisses));
            }
            var14.failures = var13;
            putSparse(var2.runFailures, var10, var19);
            var7 = true;
         }

         if (var14.remembered != var12.remembered || var14.failureStreak != var12.failureStreak) {
            var14.remembered = var12.remembered;
            var14.failureStreak = var12.failureStreak;
            var7 = true;
         }

         int target = this.ui.progress().target();
         boolean firstPass = false;
         if (var2.isolatedStudy && (newCorrect > 0 || newMisses > 0)) {
            // A correct answer can continue the learner's existing streak. Current-run
            // mastery starts only once that word has actually been answered in this run.
            int localAfter = var12.failureStreak == 0 ? var12.streak
               : newCorrect == 0 ? -addCount(Math.max(0, -localBefore), newMisses)
               : -Math.min(newMisses, var12.failureStreak);
            var2.streak(var10, localAfter);
            if (this.ui.progress().reviewMode()) var2.markRapidCheck(var10);
            firstPass = localAfter >= target && var2.runPasses.put(var10, true) == null
               && var2.runFailures.getOrDefault(var10, 0) <= var8.rewardMaxErrors;
         }

         if (var12.passed && !var14.passed) {
            var14.passed = true;
            var7 = true;
            if (!var2.isolatedStudy) {
               firstPass = var15 < target && var12.streak >= target && var12.remembered >= target
                  && var12.passErrors <= var8.rewardMaxErrors;
            }
         }
         if (gameplayExtras && firstPass) {
            var2.qualifyingWords = addCount(var2.qualifyingWords, 1);
            var2.rewardRemainder++;
            if (var2.rewardRemainder >= var8.rewardEvery) {
               var2.rewardRemainder -= var8.rewardEvery;
               var5 = Math.min(Integer.MAX_VALUE, var5 + var8.rewardHp);
            }
         }

         var2.observation(var10, var14);
      }

      if (var7) {
         if (!gameplayExtras) {
            this.commit(var2);
            return;
         }
         int var24 = (int)Math.max(0L, this.game.maxHp() - var3);
         int var25 = var24 == 0 ? 0 : (int)Math.min(var5, 2147483647L - var24);
         if (var3 > 0L || var25 > 0) {
            JourneyRunSave.HealthChange var26 = new JourneyRunSave.HealthChange();
            var26.battleKey = this.game.battleKey();
            var26.maxAfter = var24 + var25;
            var26.revision = var2.revision + 1L;
            var2.health = var26;
            var2.rewardedMaxHp = (int)Math.min(2147483647L, (long)var2.rewardedMaxHp + var25);
         }

         this.commit(var2);
         if (var3 > 0L || var25 > 0) {
            this.game.maxHp(this.state().health.maxAfter);
            this.appliedHealthRevision = this.state().health.revision;
            this.ui.notice = var3 > 0L ? "单词错误，本次扣除" + var3 + "点最大生命值" : "低错误通关，最大生命+" + var25 + "；本局已增加" + this.rewardTotal();
            if (this.game.maxHp() == 0) {
               this.forceDefeat();
            }
         }
      }
   }

   private static int addCount(int before, int added) {
      return (int)Math.min(Integer.MAX_VALUE, (long)before + added);
   }

   private Iterable<String> allKeys(Course var1) {
      ArrayList var2 = new ArrayList();

      for (Chapter var3 : var1.chapters) {
         for (int var5 = 0; var5 < var3.words.size(); var5++) {
            var2.add(var3.wordKey(var5));
         }
      }

      return var2;
   }

   boolean interceptDeath() {
      if (this.terminal() && !this.state().heartKilled) {
         return false;
      } else {
         try {
            if (this.game.player() != null && this.game.maxHp() > 0) {
               if (!this.state().heartKilled && this.game.learningRelicStage() < 4) {
                  return false;
               } else {
                  this.ensure();
                  if (this.state().heartKilled) {
                     this.terminal = true;
                     this.ui.cancelForDeath();
                     this.unlockAchievement();
                     this.game.victory();
                     this.endRun("胜利");
                     return true;
                  } else if (this.death() != null && this.death().active()) {
                     this.game.holdDeath();
                     return true;
                  } else if (!this.state().blessingUsed && this.game.learningRelicStage() >= 4) {
                     JourneyRunSave.State var1 = this.run.copy();
                     var1.blessingUsed = true;
                     var1.death = DeathReview.create(this.game.battleKey(), this.ui.course(), key -> var1.mastered(key, this.ui.progress()), this.random);
                     var1.death.healthRules = this.ui.activeRules().copy();
                     this.game.holdDeath();
                     this.ui.cancelCardExamForDeath();
                     var1.death.stage = "CHOICE";
                     this.commit(var1);
                     Object var10000 = null;
                     this.game.blessingUsed(true);
                     this.ui.openDeathCheck();
                     this.settleDeath();
                     return true;
                  } else {
                     return false;
                  }
               }
            } else {
               return false;
            }
         } catch (LinkageError | Exception var6) {
            if (this.death() == null) {
               VocabularySpire.log("death gate unavailable", var6);
               return false;
            } else {
               try {
                  this.game.holdDeath();
               } catch (Exception var5) {
               }

               this.fail(var6);
               return true;
            }
         }
      }
   }

   void answerDeath(boolean var1) {
      if (this.error == null && this.death() != null && "QUESTIONS".equals(this.death().stage) && !this.death().finished()) {
         try {
            JourneyRunSave.State var2 = this.run.copy();
            var2.death.answer(this.ui.progress(), var1);
            this.pendingGrades = true;
            this.commit(var2);
            this.settleDeath();
            if (!this.terminal) {
               this.ui.deathChanged();
            }
         } catch (LinkageError | Exception var3) {
            this.fail(var3);
         }
      }
   }

   private void settleDeath() throws Exception {
      if (this.pendingGrades) {
         this.death().replay(this.ui.progress());
         this.ui.storage.saveProgress(this.ui.progress());
         this.syncPenalties();
         this.ui.refreshLearning();
         this.pendingGrades = false;
         if (this.terminal) {
            return;
         }
      }

      if (this.death() != null && "QUESTIONS".equals(this.death().stage) && this.death().finished()) {
         JourneyRunSave.State var1 = this.run.copy();
         var1.death.revivalPercent = DeathReview.revivalPercent(var1.death.correct, var1.death.questions.size());
         if (!var1.death.questions.isEmpty()) {
            this.ui.creditNotebook(var1, "death:" + var1.death.battleKey);
         }

         var1.death.stage = "RESULT";
         this.commit(var1);
      }
   }

   void finishDeath() {
      this.finishDeath(true);
   }

   void finishDeath(boolean var1) {
      try {
         if (this.error != null || this.death() == null || !"RESULT".equals(this.death().stage)) {
            return;
         }

         JourneyRunSave.State var2 = this.run.copy();
         var2.death.stage = "DONE";
         var2.death.resultRevision = var2.revision + 1L;
         var2.death.declined = var2.death.revivalPercent > 0 && !var1;
         this.commit(var2);
         this.applyDeathResult();
      } catch (LinkageError | Exception var3) {
         this.fail(var3);
      }
   }

   private void applyDeathResult() throws Exception {
      int var1 = this.death().declined ? 0 : DeathReview.revivalHp(this.game.maxHp(), this.death().revivalPercent);
      this.ui.closeJourney();
      if (var1 <= 0) {
         this.forceDefeat();
      } else {
         this.game.revive(var1);
         this.ui.notice = "四级的祝福：以" + var1 + "点生命复活，本局机会已用完";
      }

      this.appliedDeathRevision = this.death().resultRevision;
   }

   private void forceDefeat() throws Exception {
      this.ui.cancelForDeath();
      this.game.defeat();
      this.endRun("最终失败");
   }

   void endRun(String var1) {
      try {
         if (this.run.state().endReason == null) {
            if (this.game.player() != null) {
               this.ensure();
            } else if (!this.run.state().initialized) {
               return;
            }
         }

         this.settleRunEnd(var1);
      } catch (LinkageError | Exception var3) {
         this.fail(var3);
      }
   }

   void abandonSavedRun(JourneyRunSave.State var1) {
      try {
         if (!this.run.restoreAbandoned(var1)) {
            return;
         }

         this.pending = null;
         this.error = null;
         this.ui.applyScope(this.run.state().selectedChapters);
         this.settleRunEnd("放弃本局");
      } catch (LinkageError | Exception var3) {
         this.fail(var3);
      }
   }

   private void settleRunEnd(String var1) throws Exception {
      if (this.run.state().endReason == null) {
         JourneyRunSave.State var2 = this.run.copy();
         var2.endReason = var1;
         this.commit(var2);
         this.ui.cancelForDeath();
      }

      this.terminal = true;
      this.reportPrompt();
   }

   void reportPrompt() throws Exception {
      if (this.state().endReason != null) {
         this.ui.releaseScope022();
      }

      if (this.state().endReason != null && !this.state().reportAnswered) {
         if (!this.state().reportAsked) {
            JourneyRunSave.State var1 = this.run.copy();
            var1.reportAsked = true;
            this.commit(var1);
         }

         this.ui.openReport();
      }
   }

   void reportDecision(boolean var1) {
      if (this.state().endReason != null && !this.state().reportAnswered && this.error == null) {
         try {
            JourneyRunSave.State var2 = this.run.copy();
            var2.reportAnswered = true;
            var2.reportAccepted = var1;
            this.commit(var2);
            this.ui.reportDecided(var1);
         } catch (LinkageError | Exception var3) {
            this.fail(var3);
         }
      }
   }

   void heartVictory() {
      try {
         if (!this.game.heartRoom()) {
            return;
         }

         this.ensure();
         if (this.vanilla()) {
            this.endRun("胜利");
            return;
         }
         if (this.state().heartKilled) {
            this.endRun("胜利");
            this.unlockAchievement();
            return;
         }

         JourneyRunSave.State var1 = this.run.copy();
         var1.heartKilled = true;
         this.commit(var1);
         this.terminal = true;
         this.ui.cancelForDeath();
         this.unlockAchievement();
         this.endRun("胜利");
      } catch (LinkageError | Exception var2) {
         VocabularySpire.log("heart achievement", var2);
         this.ui.notice = "心脏胜利成就保存失败，请提供日志";
      }
   }

   private void unlockAchievement() throws Exception {
      if (this.ui.storage.unlockAchievement()) {
         this.ui.showAchievement();
      }
   }

   void retry() {
      try {
         if (this.pending != null) {
            JourneyRunSave.State var1 = this.pending;
            this.pending = null;
            this.commit(var1);
         }

         this.error = null;
         if (!this.terminal() && this.game.player() != null) this.ensure();
         if (this.state().endReason != null) {
            this.terminal = true;
            this.reportPrompt();
            if (this.state().reportAnswered) {
               this.ui.reportDecided(this.state().reportAccepted);
            }

            return;
         }

         if (this.ui.selectingScope() && this.state().selectedChapters != null) {
            this.ensure();
            this.ui.scopeConfirmed();
            return;
         }

         if (this.vanilla()) {
            this.syncPenalties();
            this.ui.refreshLearning();
            this.ui.journeyRetryFinished();
            return;
         }

         if (this.actPending()) {
            this.ui.openActReview();
            return;
         }

         JourneyRunSave.HealthChange var3 = this.state().health;
         if (var3 != null && var3.revision > this.appliedHealthRevision && var3.battleKey.equals(this.game.battleKey())) {
            this.game.maxHp(var3.maxAfter);
            this.appliedHealthRevision = var3.revision;
            if (var3.maxAfter == 0) {
               this.forceDefeat();
               return;
            }
         }

         if (this.game.maxHp() <= 0) {
            this.forceDefeat();
            return;
         }

         if (this.death() != null && "DONE".equals(this.death().stage) && this.death().resultRevision > this.appliedDeathRevision) {
            this.applyDeathResult();
            return;
         }

         if (this.death() != null && this.death().active()) {
            this.settleDeath();
            if (this.terminal) {
               return;
            }

            this.game.blessingUsed(true);
            this.ui.openDeathCheck();
            this.ui.deathChanged();
         } else {
            this.syncPenalties();
            if (!this.terminal) {
               this.award();
            }

            this.ui.refreshLearning();
            this.ui.journeyRetryFinished();
         }
      } catch (LinkageError | Exception var2) {
         this.fail(var2);
      }
   }

   private void fail(Throwable var1) {
      this.failedResultWaiting = false;
      VocabularySpire.log("journey", var1);
      this.error = "进度暂未保存或结算完成，请检查手机空间后重试。\n" + var1.getClass().getSimpleName();
      if (this.death() != null && this.death().active()) {
         this.ui.openDeathCheck();
      } else {
         this.ui.openJourneyError();
      }
   }

   void uiFailure(Throwable var1) {
      this.fail(var1);
   }

   void chooseDeath024(boolean var1) {
      if (this.error == null && this.death() != null && this.death().active() && !this.terminal()) {
         if (!var1 || "CHOICE".equals(this.death().stage)) {
            try {
               JourneyRunSave.State var2 = this.run.copy();
               if (var1) {
                  var2.death.stage = "QUESTIONS";
                  this.commit(var2);
                  this.settleDeath();
                  if (!this.terminal) {
                     this.ui.deathChanged();
                  }
               } else {
                  var2.death.stage = "DONE";
                  var2.death.declined = true;
                  var2.death.resultRevision = var2.revision + 1L;
                  this.commit(var2);
                  this.applyDeathResult();
               }
            } catch (Exception var4) {
               this.fail(var4);
            } catch (LinkageError var5) {
               this.fail(var5);
            }
         }
      }
   }
}
