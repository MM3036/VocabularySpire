package vocabularyspire;

import basemod.abstracts.CustomSavable;
import com.google.gson.Gson;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;
import java.util.Map;
import java.util.function.Supplier;

public final class JourneyRunSave implements CustomSavable<JourneyRunSave.State> {
   static final String SAVE_KEY = "VocabularySpire:journey";
   private static final Gson JSON = new Gson();
   private JourneyRunSave.State value = new JourneyRunSave.State();
   private File directory;
   private Object boundPlayer;
   private boolean recovering;
   private long nativeRevision = -1L;
   private long loadGeneration;
   private Storage storage;
   private Supplier<Course> catalog;

   void catalog(Storage storage, Supplier<Course> catalog) {
      this.storage = storage;
      this.catalog = catalog;
   }

   public long loadGeneration() {
      return this.loadGeneration;
   }

   GameMode gameMode() {
      return this.value.gameMode;
   }

   public void directory(File var1) {
      this.directory = var1;
   }

   public JourneyRunSave.State state() {
      this.value.normalizeObservations();
      return this.value;
   }

   public JourneyRunSave.State copy() {
      this.value.normalizeObservations();
      return SaveCopies.copy(this.value);
   }

   public long nativeRevision() {
      return this.nativeRevision;
   }

   public boolean recovering() {
      return this.recovering;
   }

   public void recovered() {
      this.recovering = false;
   }

   public void reset() {
      this.syncBoneDragon(this.value);
      this.value = new JourneyRunSave.State();
      this.value.challengeEnabled = true;
      this.boundPlayer = null;
      this.recovering = false;
      this.nativeRevision = -1L;
   }

   public void bind(Object var1, String var2) throws IOException {
      if (this.boundPlayer != var1) {
         this.boundPlayer = var1;
         if (this.value.signature != null && !this.value.signature.equals(var2)) {
            this.value = new JourneyRunSave.State();
            this.nativeRevision = -1L;
         }

         this.value.signature = var2;
         this.value = this.latest(this.value);
         if (this.catalog != null) this.value.captureMissedWords(this.catalog.get());
         this.syncBoneDragon(this.value);
      }
   }

   boolean restoreAbandoned(JourneyRunSave.State var1) throws IOException {
      if (var1 != null && var1.signature != null) {
         JourneyRunSave.State var2 = this.latest(var1);
         if (var2.initialized && !var2.reportAnswered) {
            this.onLoad(var2);
            this.recovered();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private JourneyRunSave.State latest(JourneyRunSave.State var1) throws IOException {
      JourneyRunSave.State var2 = Journal022.latest(this.directory, var1);
      restoreNotebookFailures(var2);
      return var2;
   }

   private static void restoreNotebookFailures(JourneyRunSave.State var0) {
      NotebookState var1 = var0.notebook;
      ActReview var2 = var0.actReview;
      if (var1 != null && var1.failedWords != null && var2 != null && var2.finished() && var1.failedWords.size() < var2.failed()) {
         boolean var3 = var1.ranked;
         var1.updateFailures(var2);
         var1.ranked = var3;
      }
   }

   public void commit(JourneyRunSave.State var1) throws IOException {
      if (this.catalog != null) var1.captureMissedWords(this.catalog.get());
      Journal022.commit(this.directory, this.value, var1);
      this.value = var1;
      this.syncBoneDragon(var1);
   }

   private void syncBoneDragon(JourneyRunSave.State state) {
      if (this.storage != null && state.missedWords != null && !state.missedWords.isEmpty()) {
         try { this.storage.boneDragon().observe(state); }
         catch (IOException | RuntimeException error) { VocabularySpire.log("bone dragon save", error); }
      }
   }

   private File file(String var1) throws IOException {
      if (this.directory != null && var1 != null && var1.matches("[0-9a-fA-F-]{36}")) {
         return new File(this.directory, "journey-" + var1 + ".json");
      } else {
         throw new IOException("进度存档标识无效");
      }
   }

   public JourneyRunSave.State onSave() {
      Journal022.checkpointQuiet(this.directory, this.value);
      return this.copy();
   }

   public void onLoad(JourneyRunSave.State var1) {
      this.loadGeneration++;
      this.value = var1 == null ? new JourneyRunSave.State() : JSON.fromJson(JSON.toJson(var1), JourneyRunSave.State.class);
      this.value.normalizeObservations();
      restoreNotebookFailures(this.value);
      this.nativeRevision = var1 == null ? -1L : this.value.revision;
      this.boundPlayer = null;
      this.recovering = true;
   }

   public static final class HealthChange {
      public String battleKey;
      public int maxAfter;
      public long revision;
   }

   public static final class ProgressObservation {
      public int failures;
      public int remembered;
      public int failureStreak;
      public int masteryStreak;
      public boolean passed;

      boolean empty() {
         return this.failures == 0 && this.remembered == 0 && this.failureStreak == 0 && this.masteryStreak == 0 && !this.passed;
      }
   }

   public static final class State {
      public String runId = UUID.randomUUID().toString();
      public GameMode gameMode;
      public String signature;
      public long revision;
      public int rulesVersion;
      public HashSet<String> selectedChapters;
      public String scopeResetToken;
      public boolean scopeReady;
      public boolean reviewsSuspended;
      public int extraReviews;
      public int scrollGiftStage;
      public long scrollStageRevision;
      public long bladeRevision;
      public long preparedRevision;
      public long upgradeRevision;
      public boolean wristBasePending;
      public EnemyPressure.Snapshot battlePressure;
      public String pressureBattle;
      public HashMap<String, Integer> pressure = new HashMap<>();
      public int pressureAct;
      public ActReview actReview;
      public String endReason;
      public boolean reportAsked;
      public boolean reportAccepted;
      public boolean reportAnswered;
      public int relicStage = -1;
      public boolean initialized;
      public boolean blessingUsed;
      public boolean heartKilled;
      public HashSet<Integer> awards = new HashSet<>();
      public HashMap<String, String> observations = new HashMap<>();
      public HashMap<String, Integer> observedFailures = new HashMap<>();
      public HashMap<String, Integer> runFailures = new HashMap<>();
      // Present on new runs; saves already in progress keep their original calculation.
      public boolean isolatedStudy;
      public HashMap<String, Integer> runStreaks = new HashMap<>();
      public HashMap<String, Boolean> runPasses = new HashMap<>();
      public HashMap<String, Boolean> rapidChecks = new HashMap<>();
      public long runMasteryRevision;
      public HashMap<String, Integer> reportOnlyFailures = new HashMap<>();
      public HashMap<String, String> missedWords = new HashMap<>();

      int misses(String key) {
         long count = this.runFailures.getOrDefault(key, 0);
         if (this.reportOnlyFailures != null) count += this.reportOnlyFailures.getOrDefault(key, 0);
         return (int)Math.min(Integer.MAX_VALUE, count);
      }

      void captureMissedWords(Course course) {
         if (this.missedWords == null) this.missedWords = new HashMap<>();
         HashSet<String> keys = new HashSet<>(this.runFailures.keySet());
         if (this.reportOnlyFailures != null) keys.addAll(this.reportOnlyFailures.keySet());
         for (String key : keys) {
            if (this.missedWords.containsKey(key) || this.misses(key) <= 0) continue;
            Word word = course.findWord(key);
            if (word != null) this.missedWords.put(key, word.english + "\u0000" + word.meaning);
         }
      }
      public HashMap<String, Integer> observedRemembered = new HashMap<>();
      public HashMap<String, Integer> observedFailureStreaks = new HashMap<>();
      public HashMap<String, Integer> observedMasteryStreaks = new HashMap<>();
      public HashSet<String> observedPasses = new HashSet<>();
      public int masteryRewardGateVersion;
      public boolean studyHealthInitialized;
      public String studyRuleSignature;
      public int rewardRemainder;
      public int qualifyingWords;
      public int rewardedMaxHp;
      public JourneyRunSave.HealthChange health;
      public DeathReview death;
      public boolean challengeEnabled;
      public String challengeChoice;
      public long pigHealthRevision;
      public ProtectedRestReview restReview;
      public HashSet<String> restReviewRooms = new HashSet<>();
      public String scrollGiftToken;
      public boolean scrollGiftDone;
      public long scrollGiftRevision;
      public boolean firstBossDefeated;
      public boolean scrollChapterFiveReached;
      public boolean wristBladeDone;
      public long wristBladeRevision;
      public RoomChallenge roomReview;
      public LessonSession lesson;
      public NotebookState notebook = new NotebookState();
      public RiverState river = new RiverState();

      int streak(String key) {
         return this.runStreaks.getOrDefault(key, 0);
      }

      void streak(String key, int streak) {
         if (this.streak(key) != streak || !this.runStreaks.containsKey(key)) {
            // Keep an explicit zero: it means this run has touched the word and
            // must override any mastery inherited from earlier runs.
            this.runStreaks.put(key, streak);
            this.runMasteryRevision++;
         }
      }

      boolean mastered(String key, MasteryProgress learning) {
         if (!this.isolatedStudy) return learning.mastered(key);
         return this.streak(key) >= learning.target() && (!learning.reviewMode() || this.rapidChecks.containsKey(key));
      }

      boolean completed(String key, MasteryProgress learning) {
         if (!this.isolatedStudy) return learning.completed(key);
         if (learning.reviewMode()) return learning.get(key).reviewSeen || this.rapidChecks.containsKey(key);
         if (!this.runStreaks.containsKey(key)) return false;
         return this.mastered(key, learning);
      }

      void markRapidCheck(String key) {
         if (this.rapidChecks.put(key, true) == null) this.runMasteryRevision++;
      }

      long masteryRevision(MasteryProgress learning) {
         return this.isolatedStudy ? this.runMasteryRevision * 2 + (learning.reviewMode() ? 1 : 0) : learning.revision();
      }

      JourneyRunSave.ProgressObservation observation(String var1) {
         String var2 = this.observations.get(var1);
         if (var2 == null) {
            return new JourneyRunSave.ProgressObservation();
         } else {
            try {
               String[] var3 = var2.split(",", -1);
               if (var3.length != 5) {
                  return new JourneyRunSave.ProgressObservation();
               } else {
                  JourneyRunSave.ProgressObservation var4 = new JourneyRunSave.ProgressObservation();
                  var4.failures = Math.max(0, Integer.parseInt(var3[0]));
                  var4.remembered = Math.max(0, Integer.parseInt(var3[1]));
                  var4.failureStreak = Math.max(0, Integer.parseInt(var3[2]));
                  var4.masteryStreak = Math.max(0, Integer.parseInt(var3[3]));
                  var4.passed = "1".equals(var3[4]);
                  return var4;
               }
            } catch (NumberFormatException var5) {
               return new JourneyRunSave.ProgressObservation();
            }
         }
      }

      void observation(String var1, JourneyRunSave.ProgressObservation var2) {
         if (var2 != null && !var2.empty()) {
            this.observations
               .put(var1, var2.failures + "," + var2.remembered + "," + var2.failureStreak + "," + var2.masteryStreak + "," + (var2.passed ? 1 : 0));
         } else {
            this.observations.remove(var1);
         }
      }

      void normalizeObservations() {
         if (this.observations == null) {
            this.observations = new HashMap<>();
         }

         if (this.observedFailures == null) {
            this.observedFailures = new HashMap<>();
         }

         if (this.observedRemembered == null) {
            this.observedRemembered = new HashMap<>();
         }

         if (this.observedFailureStreaks == null) {
            this.observedFailureStreaks = new HashMap<>();
         }

         if (this.observedMasteryStreaks == null) {
            this.observedMasteryStreaks = new HashMap<>();
         }

         if (this.observedPasses == null) {
            this.observedPasses = new HashSet<>();
         }

         if (!this.observedFailures.isEmpty()
            || !this.observedRemembered.isEmpty()
            || !this.observedFailureStreaks.isEmpty()
            || !this.observedMasteryStreaks.isEmpty()
            || !this.observedPasses.isEmpty()) {
            HashSet<String> var1 = new HashSet<>();
            var1.addAll(this.observedFailures.keySet());
            var1.addAll(this.observedRemembered.keySet());
            var1.addAll(this.observedFailureStreaks.keySet());
            var1.addAll(this.observedMasteryStreaks.keySet());
            var1.addAll(this.observedPasses);

            for (String var2 : var1) {
               JourneyRunSave.ProgressObservation var4 = this.observation(var2);
               Integer var5 = this.observedFailures.get(var2);
               if (var4.failures == 0 && var5 != null) {
                  var4.failures = var5;
               }

               var5 = this.observedRemembered.get(var2);
               if (var4.remembered == 0 && var5 != null) {
                  var4.remembered = var5;
               }

               var5 = this.observedFailureStreaks.get(var2);
               if (var4.failureStreak == 0 && var5 != null) {
                  var4.failureStreak = var5;
               }

               var5 = this.observedMasteryStreaks.get(var2);
               if (var4.masteryStreak == 0 && var5 != null) {
                  var4.masteryStreak = var5;
               }

               var4.passed = var4.passed | this.observedPasses.contains(var2);
               this.observation(var2, var4);
            }

            this.observedFailures.clear();
            this.observedRemembered.clear();
            this.observedFailureStreaks.clear();
            this.observedMasteryStreaks.clear();
            this.observedPasses.clear();
         }
      }
   }
}
