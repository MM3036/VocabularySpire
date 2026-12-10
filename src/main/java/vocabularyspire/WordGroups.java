package vocabularyspire;

import java.util.ArrayList;
import java.util.List;

final class WordGroups {
   static final int SIZE = 20;

   static Course book(String var0, String var1, List<Word> var2) {
      ArrayList var3 = new ArrayList();

      for (int var4 = 0; var4 < var2.size(); var4 += 20) {
         String var5 = var2.size() <= 20 ? var0 : var0 + " · 第 " + (var3.size() + 1) + " 组";
         var3.add(new Chapter(Chapter.hash(var1 + ":" + var4), var5, var2.subList(var4, Math.min(var4 + 20, var2.size()))));
      }

      return new Course(var3);
   }

   static Course groupImported(Course var0) {
      if (var0.chapters.stream().noneMatch(var0x -> var0x.words.size() > 20)) {
         return var0;
      } else {
         ArrayList var1 = new ArrayList();

         for (Chapter var2 : var0.chapters) {
            if (var2.words.size() <= 20) {
               var1.add(var2);
            } else {
               var1.addAll(book(var2.name, "import-groups:" + var2.sourceId, var2.words).chapters);
            }
         }

         return new Course(var1);
      }
   }

   private WordGroups() {
   }
}
