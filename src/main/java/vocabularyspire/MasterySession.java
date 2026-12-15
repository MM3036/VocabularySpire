package vocabularyspire;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;
import java.util.function.Predicate;

public final class MasterySession {
   public Course course;
   public final MasteryProgress progress;
   private final Random random;
   private final boolean normalOnly;
   private final Predicate<String> runCompleted;
   private final ArrayDeque<Integer> bag = new ArrayDeque<>();
   private int[] completedCounts;
   private int chapterIndex;
   private boolean verifyingCompletedChapters;
   private int lastWord = -1;
   private MasterySession.Review active;

   public MasterySession(Course var1, MasteryProgress var2, Random var3) {
      this(var1, var2, var3, false);
   }

   MasterySession(Course var1, MasteryProgress var2, Random var3, boolean var4) {
      this(var1, var2, var3, var4, null);
   }

   MasterySession(Course var1, MasteryProgress var2, Random var3, boolean var4, Predicate<String> runCompleted) {
      this.course = var1;
      this.progress = var2;
      this.random = var3;
      this.normalOnly = var4;
      this.runCompleted = runCompleted;
      this.completedCounts = new int[var1.chapters.size()];
      Arrays.fill(this.completedCounts, -1);
      this.advance();
   }

   int completedCount(int var1) {
      int var2 = this.completedCounts[var1];
      if (var2 < 0) {
         var2 = 0;
         Chapter var3 = this.course.chapters.get(var1);

         for (int var4 = 0; var4 < var3.words.size(); var4++) {
            if (this.completed(var3.wordKey(var4))) {
               var2++;
            }
         }

         this.completedCounts[var1] = var2;
      }

      return var2;
   }

   private boolean completed(String var1) {
      if (this.runCompleted != null) return this.runCompleted.test(var1);
      return this.normalOnly ? this.progress.masteredNormally(var1) : this.progress.completed(var1);
   }

   int remaining() {
      int count = 0;
      for (int chapter = this.runCompleted == null ? this.chapterIndex : 0; chapter < this.course.chapters.size(); chapter++) {
         count += this.course.chapters.get(chapter).words.size() - this.completedCount(chapter);
      }
      return count;
   }

   private void advance() {
      while (this.chapterIndex < this.course.chapters.size()) {
         Chapter var1 = this.course.chapters.get(this.chapterIndex);
         if (this.completedCount(this.chapterIndex) >= var1.words.size()) {
            this.chapterIndex++;
            this.bag.clear();
            this.lastWord = -1;
            continue;
         }
         break;
      }
      if (this.finished() && this.runCompleted != null && !this.verifyingCompletedChapters) {
         this.verifyingCompletedChapters = true;
         this.chapterIndex = 0;
         this.advance();
      }
   }

   public MasterySession.Review select() {
      if (this.active != null) {
         return this.active;
      } else {
         this.advance();
         if (this.finished()) {
            return null;
         } else {
            Chapter var1 = this.course.chapters.get(this.chapterIndex);

            int var4;
            do {
               if (this.bag.isEmpty()) {
                  ArrayList<Integer> var2 = new ArrayList<>();

                  for (int var3 = 0; var3 < var1.words.size(); var3++) {
                     if (!this.completed(var1.wordKey(var3))) {
                        var2.add(var3);
                     }
                  }

                  Collections.shuffle(var2, this.random);
                  if (this.runCompleted != null) {
                     // Continue with unfinished learning first, then verify words already studied.
                     var2.sort((Integer a, Integer b) -> Boolean.compare(
                        this.progress.completed(var1.wordKey(a)), this.progress.completed(var1.wordKey(b))));
                  }
                  if (var2.size() > 1 && (Integer)var2.get(0) == this.lastWord) {
                     Collections.swap(var2, 0, 1);
                  }

                  this.bag.addAll(var2);
               }

               var4 = this.bag.removeFirst();
            } while (this.completed(var1.wordKey(var4)));

            this.lastWord = var4;
            this.active = new MasterySession.Review(var1, this.chapterIndex, var4);
            return this.active;
         }
      }
   }

   public void answerSaved() {
      if (this.active == null) {
         throw new IllegalStateException("没有正在复习的词");
      } else {
         if (this.completed(this.active.key)) {
            this.completedCounts[this.active.chapterIndex]++;
         }

         this.active = null;
         this.advance();
      }
   }

   /** Appends newly imported run chapters while retaining an in-progress question and word order. */
   boolean extendCourse(Course updated) {
      if (updated == null || updated.chapters.size() <= this.course.chapters.size()) return false;
      for (int i = 0; i < this.course.chapters.size(); i++) {
         if (!this.course.chapters.get(i).id.equals(updated.chapters.get(i).id)) return false;
      }
      int[] expanded = new int[updated.chapters.size()];
      java.util.Arrays.fill(expanded, -1);
      System.arraycopy(this.completedCounts, 0, expanded, 0, this.completedCounts.length);
      this.completedCounts = expanded;
      this.course = updated;
      this.advance();
      return true;
   }

   public boolean finished() {
      return this.chapterIndex >= this.course.chapters.size();
   }

   public int chapterIndex() {
      return this.chapterIndex;
   }

   public static final class Review {
      public final Chapter chapter;
      public final int chapterIndex;
      public final int wordIndex;
      public final Word word;
      public final String key;

      Review(Chapter var1, int var2, int var3) {
         this.chapter = var1;
         this.chapterIndex = var2;
         this.wordIndex = var3;
         this.word = var1.words.get(var3);
         this.key = var1.wordKey(var3);
      }
   }
}
