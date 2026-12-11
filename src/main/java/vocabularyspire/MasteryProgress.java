package vocabularyspire;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.Map.Entry;

public final class MasteryProgress {
   public static final int TARGET = 3;
   private final Map<String, MasteryProgress.Record> records = new HashMap<>();
   private final Map<String, String> generations = new HashMap<>();
   private final Set<String> dirtyRecords = new HashSet<>();
   private boolean requiresFullSave;
   private long revision;
   private boolean reviewMode;

   public boolean reviewMode() {
      return this.reviewMode;
   }

   public void reviewMode(boolean var1) {
      if (this.reviewMode != var1) {
         this.reviewMode = var1;
         this.revision++;
      }
   }

   public int target() {
      return this.reviewMode ? 1 : 3;
   }

   public boolean completed(String var1) {
      return this.reviewMode ? this.get(var1).reviewSeen : this.mastered(var1);
   }

   public int completedCount(Chapter var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < var1.words.size(); var3++) {
         if (this.completed(var1.wordKey(var3))) {
            var2++;
         }
      }

      return var2;
   }

   // A negative count distinguishes an untouched chapter from one with answers but no completed words.
   int chapterProgress(Chapter chapter, boolean rapid) {
      int complete = 0;
      boolean attempted = false;
      for (int i = 0; i < chapter.words.size(); i++) {
         Record record = this.records.get(chapter.wordKey(i));
         if (record != null) {
            attempted |= record.remembered > 0 || record.forgotten > 0 || record.reviewSeen || record.streak > 0;
            if (rapid ? record.reviewSeen : record.streak >= TARGET) {
               complete++;
            }
         }
      }
      return attempted ? complete : -1;
   }

   public int remaining(Course var1) {
      int var2 = 0;

      for (Chapter var3 : var1.chapters) {
         var2 += var3.words.size() - this.completedCount(var3);
      }

      return var2;
   }

   public MasteryProgress.Record gradeRecord(MasteryProgress.Record var1, boolean var2) {
      MasteryProgress.Record var3 = graded(var1, var2, this.target());
      if (this.reviewMode) {
         var3.reviewSeen = true;
      }

      return var3;
   }

   public long revision() {
      return this.revision;
   }

   public MasteryProgress.Record get(String var1) {
      MasteryProgress.Record var2 = this.records.get(var1);
      if (var2 != null) {
         return var2.copy();
      } else {
         MasteryProgress.Record var3 = new MasteryProgress.Record();
         var3.generation = this.generation(var1);
         return var3;
      }
   }

   public int countErrorsAtLeast(int var1) {
      int var2 = 0;

      for (MasteryProgress.Record var3 : this.records.values()) {
         if (var3.forgotten >= var1) {
            var2++;
         }
      }

      return var2;
   }

   public boolean mastered(String var1) {
      MasteryProgress.Record var2 = this.records.get(var1);
      return var2 != null && var2.streak >= this.target();
   }

   boolean masteredNormally(String var1) {
      MasteryProgress.Record var2 = this.records.get(var1);
      return var2 != null && var2.streak >= 3;
   }

   void answerNormally(String var1, boolean var2) {
      this.restore(var1, graded(this.get(var1), var2));
   }

   public void restore(String var1, MasteryProgress.Record var2) {
      MasteryProgress.Record var3 = this.get(var1);
      this.records.put(var1, var2.copy());
      if (var3.streak != var2.streak
         || var3.remembered != var2.remembered
         || var3.forgotten != var2.forgotten
         || var3.failureStreak != var2.failureStreak
         || var3.passed != var2.passed
         || var3.passErrors != var2.passErrors
         || var3.reviewSeen != var2.reviewSeen
         || !Objects.equals(var3.generation, var2.generation)) {
         this.revision++;
         this.dirtyRecords.add(var1);
      }
   }

   public void restoreCheckpoint(String var1, MasteryProgress.Record var2) {
      if (Objects.equals(this.generation(var1), var2.generation)) {
         MasteryProgress.Record var3 = var2.copy();
         MasteryProgress.Record var4 = this.get(var1);
         boolean var5 = var3.remembered >= var4.remembered
            && var3.forgotten >= var4.forgotten
            && (var3.remembered > var4.remembered || var3.forgotten > var4.forgotten);
         MasteryProgress.Record var6 = var5 ? var3 : var4;
         var6.reviewSeen = var6.reviewSeen | var4.reviewSeen;
         if (var4.passed) {
            var6.passed = true;
            var6.passErrors = var4.passErrors;
         } else if (var3.passed || var3.streak >= 3) {
            var6.passed = true;
            var6.passErrors = var3.passed ? var3.passErrors : var3.forgotten;
         }

         this.restore(var1, var6);
      }
   }

   public void answer(String var1, boolean var2) {
      MasteryProgress.Record var3 = this.gradeRecord(this.get(var1), var2);
      this.records.put(var1, var3);
      this.revision++;
      this.dirtyRecords.add(var1);
   }

   public static MasteryProgress.Record graded(MasteryProgress.Record var0, boolean var1) {
      return graded(var0, var1, 3);
   }

   private static MasteryProgress.Record graded(MasteryProgress.Record var0, boolean var1, int var2) {
      if (!var0.passed && var0.streak >= 3) {
         var0.passed = true;
         var0.passErrors = var0.forgotten;
      }

      if (var1) {
         var0.streak = Math.min(3, var0.streak + 1);
         var0.remembered = increment(var0.remembered);
         var0.failureStreak = 0;
         if (!var0.passed && var0.streak >= var2) {
            var0.passed = true;
            var0.passErrors = var0.forgotten;
         }
      } else {
         var0.streak = 0;
         var0.forgotten = increment(var0.forgotten);
         var0.failureStreak = increment(var0.failureStreak);
      }

      return var0;
   }

   public int masteredCount(Chapter var1) {
      int var2 = 0;

      for (int var3 = 0; var3 < var1.words.size(); var3++) {
         if (this.mastered(var1.wordKey(var3))) {
            var2++;
         }
      }

      return var2;
   }

   public void resetStreaks(Course var1) {
      for (Chapter var2 : var1.chapters) {
         for (int var4 = 0; var4 < var2.words.size(); var4++) {
            String var5 = var2.wordKey(var4);
            MasteryProgress.Record var6 = this.get(var5);
            var6.streak = 0;
            var6.reviewSeen = false;
            this.records.put(var5, var6);
            this.revision++;
            this.dirtyRecords.add(var5);
         }
      }
   }

   public void resetReviewSweep(Course var1) {
      for (Chapter var2 : var1.chapters) {
         for (int var4 = 0; var4 < var2.words.size(); var4++) {
            String var5 = var2.wordKey(var4);
            MasteryProgress.Record var6 = this.get(var5);
            if (var6.reviewSeen) {
               var6.reviewSeen = false;
               this.records.put(var5, var6);
               this.revision++;
               this.dirtyRecords.add(var5);
            }
         }
      }
   }

   private String generation(String var1) {
      return var1 != null && var1.length() >= 64 ? this.generations.get(var1.substring(0, 64)) : null;
   }

   public void clearSelected(Course var1, String var2) {
      for (Chapter var3 : var1.chapters) {
         if (!var2.equals(this.generations.get(var3.id))) {
            Iterator var5 = this.records.keySet().iterator();

            while (var5.hasNext()) {
               String var6 = (String)var5.next();
               if (var6.startsWith(var3.id + ".")) {
                  var5.remove();
                  this.dirtyRecords.remove(var6);
                  this.requiresFullSave = true;
               }
            }

            this.generations.put(var3.id, var2);
            this.revision++;
            this.requiresFullSave = true;
         }
      }
   }

   String singleRecordUpdate() {
      if (!this.requiresFullSave && this.dirtyRecords.size() == 1) {
         String var1 = this.dirtyRecords.iterator().next();
         MasteryProgress.Record var2 = this.records.get(var1);
         return var2 == null ? null : var1 + "=" + recordValue(var2);
      } else {
         return null;
      }
   }

   void saved() {
      this.dirtyRecords.clear();
      this.requiresFullSave = false;
   }

   public Properties properties() {
      Properties var1 = new Properties();
      var1.setProperty("format", "4");

      for (Entry var2 : this.generations.entrySet()) {
         var1.setProperty("generation." + (String)var2.getKey(), (String)var2.getValue());
      }

      for (Entry var4 : this.records.entrySet()) {
         var1.setProperty((String)var4.getKey(), recordValue((MasteryProgress.Record)var4.getValue()));
      }

      return var1;
   }

   private static String recordValue(MasteryProgress.Record var0) {
      return var0.streak
         + ","
         + var0.remembered
         + ","
         + var0.forgotten
         + ","
         + var0.failureStreak
         + ","
         + (var0.passed ? 1 : 0)
         + ","
         + var0.passErrors
         + ","
         + (var0.generation == null ? "" : var0.generation)
         + ","
         + (var0.reviewSeen ? 1 : 0);
   }

   public static MasteryProgress from(Properties var0) {
      MasteryProgress var1 = new MasteryProgress();

      for (String var2 : var0.stringPropertyNames()) {
         if (var2.matches("generation\\.[0-9a-f]{64}")) {
            var1.generations.put(var2.substring(11), var0.getProperty(var2));
         } else if (var2.matches("[0-9a-f]{64}\\.[0-9a-f]{64}")) {
            String[] var4 = var0.getProperty(var2).split(",", -1);
            if (var4.length == 3 || var4.length == 6 || var4.length == 7 || var4.length == 8) {
               try {
                  MasteryProgress.Record var5 = new MasteryProgress.Record();
                  var5.streak = Math.max(0, Math.min(3, Integer.parseInt(var4[0])));
                  var5.remembered = Math.max(0, Integer.parseInt(var4[1]));
                  var5.forgotten = Math.max(0, Integer.parseInt(var4[2]));
                  var5.failureStreak = var4.length >= 6 ? Math.max(0, Integer.parseInt(var4[3])) : 0;
                  var5.passed = var4.length >= 6 ? "1".equals(var4[4]) : var5.streak >= 3;
                  var5.passErrors = var4.length >= 6 ? Math.max(0, Integer.parseInt(var4[5])) : var5.forgotten;
                  var5.reviewSeen = var4.length >= 8 && "1".equals(var4[7]);
                  var5.generation = var4.length >= 7 && !var4[6].isEmpty() ? var4[6] : null;
                  var1.records.put(var2, var5);
               } catch (NumberFormatException var6) {
               }
            }
         }
      }

      return var1;
   }

   private static int increment(int var0) {
      return var0 == Integer.MAX_VALUE ? var0 : var0 + 1;
   }

   public static final class Record {
      public int streak;
      public int remembered;
      public int forgotten;
      public int failureStreak;
      public int passErrors;
      public boolean passed;
      public boolean reviewSeen;
      public String generation;

      MasteryProgress.Record copy() {
         MasteryProgress.Record var1 = new MasteryProgress.Record();
         var1.streak = this.streak;
         var1.remembered = this.remembered;
         var1.forgotten = this.forgotten;
         var1.reviewSeen = this.reviewSeen;
         var1.generation = this.generation;
         var1.failureStreak = this.failureStreak;
         var1.passed = this.passed;
         var1.passErrors = this.passErrors;
         return var1;
      }
   }
}
