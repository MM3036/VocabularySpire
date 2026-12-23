package vocabularyspire;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Course {
   static final int MAX_CHAPTERS = 4096;
   public final List<Chapter> chapters;
   public final List<CoursePart> parts;
   final String legacyFingerprint;
   public final int totalWords;
   private final int[] partAt;
   private final int[] localAt;
   private final int[] starts;
   private final Map<String, Integer> chapterIds = new HashMap<>();

   public Course(List<Chapter> var1) {
      this(legacyParts(var1), CoursePart.fingerprint(var1));
   }

   private static List<CoursePart> legacyParts(List<Chapter> var0) {
      if (var0.isEmpty()) {
         throw new IllegalArgumentException("章节不能为空");
      } else {
         String var1 = CoursePart.fingerprint(var0);
         return Collections.singletonList(
            new CoursePart(Chapter.hash("part:" + var1), var0.size() == 1 ? ((Chapter)var0.get(0)).name : "原有词表", var1, false, var0)
         );
      }
   }

   static Course fromParts(List<CoursePart> var0, String var1) {
      return new Course(var0, var1);
   }

   private Course(List<CoursePart> var1, String var2) {
      List<Chapter> var3 = new ArrayList<>();
      HashSet var4 = new HashSet();

      for (CoursePart var5 : var1) {
         if (!var4.add(var5.id)) {
            throw new IllegalArgumentException("词表部分重复");
         }

         var3.addAll(var5.chapters);
      }

      if (var3.size() > 4096) {
         throw new IllegalArgumentException("所有部分合计最多 4096 章");
      } else {
         HashSet var12 = new HashSet();
         int var13 = 0;
         long var7 = 0L;

         for (Chapter var9 : var3) {
            if (!var12.add(var9.id)) {
               throw new IllegalArgumentException("章节名称重复");
            }

            var13 += var9.words.size();
            var7 += WordLists.serialize(var9.words).getBytes(StandardCharsets.UTF_8).length;
         }

         if (var13 > 50000) {
            throw new IllegalArgumentException("所有部分合计最多50000个词条");
         } else if (var7 > 16777216L) {
            throw new IllegalArgumentException("所有部分合计文字不能超过16MB");
         } else {
            this.chapters = Collections.unmodifiableList(new ArrayList<>(var3));
            this.parts = Collections.unmodifiableList(new ArrayList<>(var1));
            this.legacyFingerprint = var2;
            this.partAt = new int[var3.size()];
            this.localAt = new int[var3.size()];
            this.starts = new int[var1.size()];
            int var14 = 0;

            for (int var15 = 0; var15 < var1.size(); var15++) {
               this.starts[var15] = var14;

               for (int var11 = 0; var11 < ((CoursePart)var1.get(var15)).chapters.size(); var14++) {
                  this.partAt[var14] = var15;
                  this.localAt[var14] = var11;
                  this.chapterIds.put(((Chapter)var3.get(var14)).id, var14);
                  var11++;
               }
            }

            this.totalWords = var13;
         }
      }
   }

   public int partIndex(int var1) {
      return this.partAt[var1];
   }

   public int localChapter(int var1) {
      return this.localAt[var1];
   }

   public int partStart(int var1) {
      return this.starts[var1];
   }

   public String position(int var1) {
      return "第" + (this.partAt[var1] + 1) + "部分 第" + (this.localAt[var1] + 1) + "章";
   }

   boolean containsWord(String key) {
      int separator = key == null ? -1 : key.indexOf('.');
      Integer chapter = separator < 0 ? null : this.chapterIds.get(key.substring(0, separator));
      return chapter != null && this.chapters.get(chapter).containsWord(key);
   }

   Word findWord(String key) {
      int separator = key == null ? -1 : key.indexOf('.');
      Integer chapter = separator < 0 ? null : this.chapterIds.get(key.substring(0, separator));
      if (chapter == null) return null;
      Chapter source = this.chapters.get(chapter);
      for (int i = 0; i < source.words.size(); i++) {
         if (source.wordKey(i).equals(key)) return source.words.get(i);
      }
      return null;
   }
   public String positionForKey(String var1) {
      if (var1 != null && var1.length() >= 64) {
         Integer var2 = this.chapterIds.get(var1.substring(0, 64));
         return var2 == null ? "" : this.position(var2);
      } else {
         return "";
      }
   }

   public int findPart(String var1) {
      for (int var2 = 0; var2 < this.parts.size(); var2++) {
         if (this.parts.get(var2).fingerprint.equals(var1)) {
            return var2;
         }
      }

      return -1;
   }

   public Course append(Course var1, String var2) {
      if (var1.chapters.isEmpty()) {
         throw new IllegalArgumentException("新词表没有章节");
      } else {
         String var3 = CoursePart.fingerprint(var1.chapters);
         if (this.findPart(var3) >= 0) {
            return this;
         } else {
            String var4 = Chapter.hash("part:" + var3);
            boolean var5 = !var3.equals(this.legacyFingerprint);
            ArrayList var6 = new ArrayList();

            for (Chapter var7 : var1.chapters) {
               var6.add(new Chapter(var5 ? Chapter.hash(var4 + ":" + var7.sourceId) : var7.sourceId, var7.name, var7.words, var7.sourceId));
            }

            ArrayList var9 = new ArrayList<>(this.parts);
            var9.add(new CoursePart(var4, var2, var3, var5, var6));
            return fromParts(var9, this.legacyFingerprint);
         }
      }
   }

   public Course move(int var1, int var2) {
      if (var1 >= 0 && var1 < this.parts.size() && var2 >= 0 && var2 < this.parts.size()) {
         ArrayList var3 = new ArrayList<>(this.parts);
         var3.add(var2, (CoursePart)var3.remove(var1));
         return fromParts(var3, this.legacyFingerprint);
      } else {
         return this;
      }
   }

   public Course remove(int var1) {
      ArrayList var2 = new ArrayList<>(this.parts);
      var2.remove(var1);
      return fromParts(var2, this.legacyFingerprint);
   }

   public Course selected(Set<String> var1) {
      if (var1 == null) {
         return this;
      } else {
         ArrayList var2 = new ArrayList();

         for (CoursePart var3 : this.parts) {
            ArrayList var5 = new ArrayList();

            for (Chapter var6 : var3.chapters) {
               if (var1.contains(var6.id)) {
                  var5.add(var6);
               }
            }

            if (!var5.isEmpty()) {
               var2.add(new CoursePart(var3.id, var3.name, var3.fingerprint, var3.scoped, var5));
            }
         }

         return fromParts(var2, this.legacyFingerprint);
      }
   }

   public static Course single(String var0, List<Word> var1) {
      return new Course(Collections.singletonList(new Chapter(Chapter.hash(var0), var0, var1)));
   }
}
