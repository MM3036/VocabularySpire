package vocabularyspire;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

final class ScreeningLibrary {
   static final String[][] EXAMS = new String[][]{
      {"cet4", "四级"}, {"cet6", "六级"}, {"ielts", "雅思"}, {"postgrad", "考研"}, {"toefl", "托福"}, {"upgrade", "专升本"}, {"toeic", "托业"}, {"gaokao", "高考"}
   };
   private static final String ROOT = "/vocabularyspire/exams/";

   static ScreeningLibrary.Group installed(CoursePart var0) {
      return new ScreeningLibrary.Group(var0.id, var0.name, var0.chapters);
   }

   // $VF: Could not inline inconsistent finally blocks
   static ScreeningLibrary.Group exam(int var0, Storage var1) throws IOException {
      String var2 = EXAMS[var0][0];
      String var3 = EXAMS[var0][1];
      ArrayList var4 = new ArrayList();

      try {
         Throwable var5 = null;
         Object var6 = null;

         try {
            InputStream var7 = ScreeningLibrary.class.getResourceAsStream("/vocabularyspire/exams/" + var2 + "/index.txt");

            try {
               if (var7 != null) {
                  String[] var8 = WordLists.read(var7).split("\\R");
                  if (var8.length > 512) {
                     throw new IOException("考试专项数量超出上限");
                  }

                  for (int var9 = 0; var9 < var8.length; var9++) {
                     String var10 = var8[var9].trim();
                     if (var10.isEmpty()) {
                        throw new IOException("考试专项名称为空");
                     }

                     Throwable var11 = null;
                     Object var12 = null;

                     try {
                        InputStream var13 = ScreeningLibrary.class.getResourceAsStream("/vocabularyspire/exams/" + var2 + "/" + (var9 + 1) + ".tsv");

                        try {
                           if (var13 == null) {
                              throw new IOException("缺少内置专项：" + var10);
                           }

                           var4.add(new Chapter(Chapter.hash(var2 + ":" + var10.toLowerCase(Locale.ROOT)), var10, WordLists.parse(WordLists.read(var13))));
                        } finally {
                           if (var13 != null) {
                              var13.close();
                           }
                        }
                     } catch (Throwable var35) {
                        throw var35;
                     }
                  }

                  new Course(var4);
               }
            } finally {
               if (var7 != null) {
                  var7.close();
               }
            }
         } catch (Throwable var37) {
            throw var37;
         }
      } catch (IllegalArgumentException var38) {
         throw new IOException("考试词库数据无效：" + var3, var38);
      }

      return new ScreeningLibrary.Group(Chapter.hash("exam:" + var2), var3, var4);
   }

   private ScreeningLibrary() {
   }

   static final class Group {
      final String id;
      final String name;
      final List<Chapter> sections;

      Group(String var1, String var2, List<Chapter> var3) {
         this.id = var1;
         this.name = var2;
         this.sections = Collections.unmodifiableList(new ArrayList<>(var3));
      }

      ScreeningLibrary.Source source(int var1) {
         return new ScreeningLibrary.Source(this, var1 < 0 ? this.sections : Collections.singletonList(this.sections.get(var1)), var1 < 0);
      }
   }

   static final class Source {
      final ScreeningLibrary.Group group;
      final String id;
      final String revision;
      final String section;
      final List<Word> words;

      Source(ScreeningLibrary.Group var1, List<Chapter> var2, boolean var3) {
         if (var2.isEmpty()) {
            throw new IllegalArgumentException("词库没有可筛选的词");
         } else {
            this.group = var1;
            this.section = var3 ? "全部专项" : ((Chapter)var2.get(0)).name;
            LinkedHashMap var4 = new LinkedHashMap();

            for (Chapter var5 : var2) {
               for (Word var7 : var5.words) {
                  String var9 = var7.english.trim().toLowerCase(Locale.ROOT) + '\u0000' + var7.meaning.trim();
                  var4.putIfAbsent(var9, var7);
               }
            }

            this.words = Collections.unmodifiableList(new ArrayList<>(var4.values()));
            this.revision = Chapter.hash(WordLists.serialize(this.words));
            this.id = Chapter.hash(var1.id + ":" + (var3 ? "all" : ((Chapter)var2.get(0)).sourceId) + ":" + this.revision);
         }
      }

      String title() {
         return this.group.name + " / " + this.section;
      }
   }
}
