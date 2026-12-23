package vocabularyspire;

import java.util.Random;

final class RoomStudyController {
   private final Overlay ui;
   private final JourneyRunSave run;
   private final JourneyController journey;
   private final JourneyGame game;
   private final Random random;
   private final CompletedCourseReview completed;
   private MasterySession activeSession;
   private Course activeCourse;
   private boolean skipLastRestoredGrade;
   private boolean questionFromMasterySession;
   private JourneyRunSave.State pending;
   private Object boundPlayer;
   private long appliedRevision = -1L;
   private long shownRevision = -1L;
   private String error;
   private boolean activeHere;

   RoomStudyController(Overlay var1, JourneyRunSave var2, JourneyController var3, JourneyGame var4, Random var5) {
      this.ui = var1;
      this.run = var2;
      this.journey = var3;
      this.game = var4;
      this.random = var5;
      this.completed = new CompletedCourseReview(var5);
      var1.rooms = this;
   }

   private JourneyRunSave.State state() {
      return this.pending == null ? this.run.state() : this.pending;
   }

   RoomChallenge review() {
      return this.state().roomReview;
   }

   String error() {
      return this.error;
   }

   boolean ownsFlow() {
      return this.error != null || this.activeHere && this.review() != null && !"DONE".equals(this.review().stage);
   }

   void reset() {
      this.pending = null;
      this.activeSession = null;
      this.activeCourse = null;
      this.skipLastRestoredGrade = false;
      this.questionFromMasterySession = false;
      this.boundPlayer = null;
      this.appliedRevision = this.shownRevision = -1L;
      this.error = null;
      this.activeHere = false;
      this.completed.clear();
   }

   private void commit(JourneyRunSave.State var1) throws Exception {
      this.pending = var1;
      this.run.commit(var1);
      this.pending = null;
   }

   static String roomKey(String var0) {
      String[] var1 = var0.split(":", 3);
      return var1.length < 2 ? var0 : var1[0] + ":" + var1[1];
   }

   private String key() throws Exception {
      return roomKey(this.game.battleKey());
   }

   private void bind() throws Exception {
      this.journey.prepareRoom();
      if (this.boundPlayer != this.game.player()) {
         this.boundPlayer = this.game.player();
         this.appliedRevision = this.run.nativeRevision();
         this.shownRevision = -1L;
      }
   }

   void enter() {
      if (!this.ui.learningEnded() && !this.ui.suspended) {
         try {
            if (this.game.player() == null || this.ui.course().totalWords == 0) {
               return;
            }

            if (this.ui.progress().reviewMode()
               && this.ui.studyRemaining() == 0
               && (this.review() == null || !this.key().equals(this.review().roomKey))) {
               this.activeHere = false;
               return;
            }

            if (!this.game.roomChallengeAllowed()) {
               this.activeHere = false;
               return;
            }

            this.bind();
            if (this.review() == null || !this.key().equals(this.review().roomKey)) {
               this.activeSession = null;
               this.activeCourse = null;
               this.skipLastRestoredGrade = false;
               this.questionFromMasterySession = false;
               this.completed.clear();
               JourneyRunSave.State var1 = this.run.copy();
               var1.roomReview = new RoomChallenge();
               var1.roomReview.roomKey = this.key();
               this.commit(var1);
            }

            this.activeHere = !"DONE".equals(this.review().stage);
            this.shownRevision = -1L;
            if (this.activeHere) {
               this.settle();
            }
         } catch (LinkageError | Exception var2) {
            this.fail(var2);
         }
      }
   }

   void tick() {
      if (this.ui.suspended) {
         this.activeHere = false;
      } else if (this.error == null && !this.journey.terminal() && !this.journey.ownsFlow()) {
         try {
            if (this.game.player() == null) {
               return;
            }

            if (!this.game.roomChallengeAllowed()) {
               this.activeHere = false;
               return;
            }

            this.bind();
            if (this.review() == null || !this.key().equals(this.review().roomKey) || "DONE".equals(this.review().stage)) {
               this.activeHere = false;
               return;
            }

            this.activeHere = true;
            this.settle();
         } catch (LinkageError | Exception var2) {
            this.fail(var2);
         }
      }
   }

   int baseQuestions() {
      return this.ui.storage.roomBaseQuestions + (this.state().wristBladeDone ? 5 : 0);
   }

   int extraReviews() {
      return this.run.state().extraReviews;
   }

   boolean canAdd() {
      return !this.ui.learningEnded() && !this.state().wristBladeDone && this.review() != null && "CHOICE".equals(this.review().stage);
   }

   void addFive() {
      if (this.error == null && this.canAdd() && !this.review().extraSelected) {
         try {
            JourneyRunSave.State var1 = this.run.copy();
            var1.roomReview.extraSelected = true;
            this.commit(var1);
            this.shownRevision = -1L;
            this.settle();
         } catch (LinkageError | Exception var2) {
            this.fail(var2);
         }
      }
   }

   void start(int var1) {
      if (!this.ui.learningEnded() && this.error == null && this.ownsFlow() && "CHOICE".equals(this.review().stage)) {
         try {
            JourneyRunSave.State var2 = this.run.copy();
            this.activeCourse = this.ui.course();
            this.activeSession = this.ui.studySession(this.activeCourse, this.random);
            int var3 = this.ui.progress().reviewMode() ? this.activeSession.remaining() : 0;
            if (this.ui.progress().reviewMode() && var3 == 0) {
               var2.roomReview.stage = "DONE";
               this.commit(var2);
               this.activeHere = false;
               this.ui.closeRoomReview();
               return;
            }

            var2.roomReview.healthRules = this.ui.storage.healthRules.copy();
            if (this.state().wristBladeDone) {
               var2.roomReview.extraSelected = false;
            }

            var2.roomReview.start(var1 + (this.state().wristBladeDone ? 5 : 0));
            if (this.ui.progress().reviewMode()) {
               var2.roomReview.limitTo(var3);
            }

            this.skipLastRestoredGrade = false;
            this.questionFromMasterySession = false;
            var2.roomReview.current = this.nextQuestion();
            this.commit(var2);
            this.settle();
         } catch (LinkageError | Exception var4) {
            this.fail(var4);
         }
      }
   }

   private ExamSession.Question nextQuestion() {
      if (this.activeSession == null || this.activeCourse != this.ui.course()) {
         this.activeCourse = this.ui.course();
         this.activeSession = this.ui.studySession(this.activeCourse, this.random);
         this.completed.clear();
         this.skipLastRestoredGrade = true;
         this.questionFromMasterySession = false;
      }

      if (this.activeSession.finished() && this.ui.progress().reviewMode()) {
         return null;
      } else {
         this.questionFromMasterySession = !this.activeSession.finished();
         MasterySession.Review var1 = this.questionFromMasterySession ? this.activeSession.select() : this.completed.next(this.ui.course());
         if (this.skipLastRestoredGrade) {
            this.skipLastRestoredGrade = false;
            RoomChallenge var2 = this.review();
            if (this.questionFromMasterySession
               && var2 != null
               && !var2.grades.isEmpty()
               && var1.key.equals(var2.grades.get(var2.grades.size() - 1).key)
               && this.activeSession.completedCount(var1.chapterIndex) + 1 < var1.chapter.words.size()) {
               this.activeSession.answerSaved();
               var1 = this.activeSession.select();
            }
         }

         ExamSession.Question var3 = new ExamSession.Question();
         var3.key = var1.key;
         var3.english = var1.word.english;
         var3.meaning = var1.word.meaning;
         return var3;
      }
   }

   void answer(boolean var1) {
      long started022 = System.nanoTime();
      if (this.error == null && this.ownsFlow() && "QUESTIONS".equals(this.review().stage) && this.review().current != null) {
         try {
            JourneyRunSave.State var2 = this.run.copy();
            RoomChallenge var3 = var2.roomReview;
            ExamSession.Question var4 = var3.current;
            var4.answer = var1 ? 1 : 0;
            var4.after = this.ui.progress().gradeRecord(this.ui.progress().get(var4.key), var1);
            var3.grades.add(var4);
            var3.current = null;
            var3.answerSaved(var1);
            var3.stage = "GRADING";
            this.commit(var2);
            this.settle(false);
         } catch (LinkageError | Exception var9) {
            this.fail(var9);
         }
      }

      Object var8 = null;
      Patch022.slow("room answer", started022);
   }

   private void settle() throws Exception {
      this.settle(true);
   }

   private void settle(boolean var1) throws Exception {
      RoomChallenge var2 = this.review();
      if ("GRADING".equals(var2.stage)) {
         int var3 = var1 ? 0 : Math.max(0, var2.grades.size() - 1);
         String var4 = null;
         MasteryProgress.Record var5 = null;
         MasteryProgress.Record var6 = null;

         for (int var7 = var3; var7 < var2.grades.size(); var7++) {
            ExamSession.Question var8 = var2.grades.get(var7);
            if (var8.after != null) {
               MasteryProgress.Record var9 = this.ui.progress().get(var8.key);
               this.ui.progress().restoreCheckpoint(var8.key, var8.after);
               if (!var1 && var7 == var2.grades.size() - 1) {
                  var4 = var8.key;
                  var5 = var9;
                  var6 = this.ui.progress().get(var8.key);
               }
            }
         }

         this.ui.storage.saveProgress(this.ui.progress());
         if (!var1 && var4 != null ? !this.journey.afterGrade(var4, var5, var6) : !this.journey.afterGrade()) {
            return;
         }

         if (var1 || var4 == null || this.activeSession == null) {
            this.activeCourse = this.ui.course();
            this.activeSession = this.ui.studySession(this.activeCourse, this.random);
            this.skipLastRestoredGrade = !var2.grades.isEmpty();
            this.questionFromMasterySession = false;
         } else if (this.questionFromMasterySession) {
            this.activeSession.answerSaved();
         }

         JourneyRunSave.State var13 = this.run.copy();
         var2 = var13.roomReview;
         if (this.ui.progress().reviewMode() && this.activeSession.finished()) {
            var2.limitTo(var2.answered());
         }

         if (var2.finished()) {
            if (!this.journey.vanilla() && var2.extraSelected && !var2.extraCredited && var2.target() >= var2.baseTarget + 5) {
               var2.extraCredited = true;
               var13.extraReviews++;
            }

            if (!this.journey.vanilla()) {
               this.ui.creditNotebook(var13, "room:" + var2.roomKey);
               var2.hpAfter = Math.max(0, this.game.hp() - var2.hpLoss());
            }
            var2.effectRevision = var13.revision + 1L;
            var2.stage = "RESULT";
            this.activeSession = null;
            this.activeCourse = null;
            this.skipLastRestoredGrade = false;
            this.questionFromMasterySession = false;
            this.ui.refreshLearning();
         } else {
            var2.current = this.nextQuestion();
            var2.stage = "QUESTIONS";
         }

         this.commit(var13);
         var2 = this.review();
      }

      if ("RESULT".equals(var2.stage) && var2.effectRevision > this.appliedRevision) {
         DeathReview var11 = this.state().death;
         boolean var12 = var11 != null && var2.roomKey.equals(roomKey(var11.battleKey));
         if (!this.journey.vanilla() && !var12 && var2.hpLoss() > 0) {
            if (var2.hpAfter == 0 && this.ui.storage.unlockHomeAchievement()) {
               this.ui.notice = "成就已解锁：回家吧孩子";
            }

            this.game.hp(var2.hpAfter);
            if (var2.hpAfter == 0) {
               this.journey.roomLethal();
            }
         }

         this.appliedRevision = var2.effectRevision;
      }

      if (!this.journey.terminal() && !this.journey.ownsFlow()) {
         if (this.shownRevision != this.run.state().revision) {
            this.ui.showRoomReview(var2);
            this.shownRevision = this.run.state().revision;
         }
      }
   }

   void closeResult() {
      if (this.error == null && this.review() != null && "RESULT".equals(this.review().stage)) {
         try {
            JourneyRunSave.State var1 = this.run.copy();
            var1.roomReview.stage = "DONE";
            this.commit(var1);
            this.activeHere = false;
            this.ui.closeRoomReview();
         } catch (LinkageError | Exception var2) {
            this.fail(var2);
         }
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
         this.shownRevision = -1L;
         this.activeHere = true;
         this.settle();
      } catch (LinkageError | Exception var2) {
         this.fail(var2);
      }
   }

   void uiFailure(Throwable var1) {
      this.fail(var1);
   }

   private void fail(Throwable var1) {
      VocabularySpire.log("room challenge", var1);
      this.error = "房间挑战暂未保存或结算完成，请检查空间后重试。\n" + var1.getClass().getSimpleName();
      this.activeHere = true;
      this.ui.openRoomError();
   }
}
