package vocabularyspire;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

final class RunWordSummary {
   static RunWordSummary.Saved save(Storage var0, Course var1, Course var2, JourneyRunSave.State var3) throws IOException {
      List var4 = collect(var2, var3);
      if (var4.isEmpty()) {
         return null;
      } else {
         String var5 = Chapter.hash(WordLists.serialize(var4));
         String var6 = "本局错词 · " + var3.runId.substring(0, Math.min(var3.runId.length(), 8));
         String var7 = "run-summary:" + var3.runId + ":" + var5;
         if (var4.size() > 20) {
            var7 = var7 + ":20";
         }

         Course var8 = WordGroups.book(var6, var7, var4);
         Course var9 = var1.append(var8, var6);
         File var10 = new File(var0.directory, "word-summaries");
         if (!var10.isDirectory() && !var10.mkdirs()) {
            throw new IOException("无法创建错词文件夹");
         } else {
            String var11 = Chapter.hash(var3.runId).substring(0, 20) + "-" + var5.substring(0, 20);
            int var12 = var8.chapters.size();

            for (int var13 = 0; var13 < var12; var13++) {
               StudyExport.Snapshot var14 = StudyExport.wordbookSnapshot(var8.chapters.get(var13).words);
               String var15 = var12 == 1 ? "" : String.format(Locale.ROOT, "-%03d", var13 + 1);
               File var16 = new File(var10, "VocabularySpire-错词-" + var11 + var15 + ".csv");
               if (!var14.matches(var16)) {
                  var14.saveAs(var16, var16.exists());
               }
            }

            if (var9 != var1) {
               var0.installCourse(var9);
            }

            return new RunWordSummary.Saved(var9, var4.size(), var12);
         }
      }
   }

   static List<Word> collect(Course var0, JourneyRunSave.State var1) {
      LinkedHashMap var2 = new LinkedHashMap();

      for (Chapter var3 : var0.chapters) {
         for (int var5 = 0; var5 < var3.words.size(); var5++) {
            String var6 = var3.wordKey(var5);
            Integer var7 = var1.runFailures.get(var6);
            Integer var8 = var1.reportOnlyFailures == null ? null : var1.reportOnlyFailures.get(var6);
            if (var7 != null && var7 > 0 || var8 != null && var8 > 0) {
               Word var9 = var3.words.get(var5);
               var2.putIfAbsent(var9.english.trim().toLowerCase(Locale.ROOT) + '\u0000' + var9.meaning.trim(), var9);
            }
         }
      }

      if (var1.missedWords != null) {
         for (java.util.Map.Entry<String, String> miss : var1.missedWords.entrySet()) {
            if (var1.misses(miss.getKey()) <= 0) continue;
            Word word = BoneDragonStore.decode(miss.getValue());
            var2.putIfAbsent(BoneDragonStore.identity(word), word);
         }
      }
      return new ArrayList<>(var2.values());
   }

   private RunWordSummary() {
   }

   static final class Saved {
      final Course catalog;
      final int count;
      final int groups;

      Saved(Course var1, int var2, int var3) {
         this.catalog = var1;
         this.count = var2;
         this.groups = var3;
      }
   }
}
