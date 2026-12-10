package vocabularyspire;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WordLists {
   public static final int MAX_BYTES = 2097152;

   public static String read(InputStream var0) throws IOException {
      ByteArrayOutputStream var1 = new ByteArrayOutputStream();
      byte[] var2 = new byte[8192];

      int var3;
      while ((var3 = var0.read(var2)) != -1) {
         if (var1.size() + var3 > 2097152) {
            throw new IOException("词表不能超过 2 MB");
         }

         var1.write(var2, 0, var3);
      }

      try {
         return Charset.forName("UTF-8")
            .newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(var1.toByteArray()))
            .toString();
      } catch (CharacterCodingException var4) {
         throw new IOException("文件不是 UTF-8 编码，请另存为 UTF-8 后导入");
      }
   }

   public static List<Word> parse(String var0) throws IOException {
      return ReportCsv022.parse(var0);
   }

   private static char delimiter(String var0) {
      int var1 = 0;

      while (var1 < var0.length()) {
         int var2 = var0.indexOf(10, var1);
         if (var2 < 0) {
            var2 = var0.length();
         }

         String var3 = var0.substring(var1, var2).trim();
         if (!var3.isEmpty() && !var3.startsWith("#")) {
            break;
         }

         var1 = var2 + 1;
      }

      boolean var7 = false;
      boolean var8 = true;
      boolean var4 = false;

      for (int var5 = var1; var5 < var0.length(); var5++) {
         char var6 = var0.charAt(var5);
         if (var7) {
            if (var6 == '"') {
               if (var5 + 1 < var0.length() && var0.charAt(var5 + 1) == '"') {
                  var5++;
               } else {
                  var7 = false;
               }
            }
         } else if (var6 == '"' && var8) {
            var7 = true;
            var8 = false;
         } else {
            if (var6 == '\r' || var6 == '\n') {
               break;
            }

            if (var6 != ',' && var6 != '\t') {
               var8 = false;
            } else {
               if (var6 == '\t') {
                  var4 = true;
               }

               var8 = true;
            }
         }
      }

      return (char)(var4 ? '\t' : ',');
   }

   private static boolean isHeader(String var0, String var1) {
      var0 = var0.toLowerCase(Locale.ROOT);
      var1 = var1.toLowerCase(Locale.ROOT);
      return (
            var0.equals("word")
               || var0.equals("english")
               || var0.equals("front")
               || var0.equals("英文")
               || var0.equals("单词")
               || var0.equals("英文单词")
               || var0.equals("单词/词组")
         )
         && (var1.equals("meaning") || var1.equals("chinese") || var1.equals("back") || var1.equals("中文") || var1.equals("释义") || var1.equals("中文释义"));
   }

   private static List<List<String>> rows(String var0, char var1) throws IOException {
      ArrayList var2 = new ArrayList();
      ArrayList var3 = new ArrayList();
      StringBuilder var4 = new StringBuilder();
      boolean var5 = false;
      boolean var6 = false;

      for (int var7 = 0; var7 < var0.length(); var7++) {
         char var8 = var0.charAt(var7);
         if (var5) {
            if (var8 == '"') {
               if (var7 + 1 < var0.length() && var0.charAt(var7 + 1) == '"') {
                  var4.append('"');
                  var7++;
               } else {
                  var5 = false;
                  var6 = true;
               }
            } else {
               var4.append(var8);
            }
         } else if (var8 == var1) {
            var3.add(var4.toString());
            var4.setLength(0);
            var6 = false;
         } else if (var8 != '\n' && var8 != '\r') {
            if (var8 == '"' && var4.length() == 0 && !var6) {
               var5 = true;
            } else {
               if (var6 && !Character.isWhitespace(var8)) {
                  throw new IOException("CSV 引号后有多余文字");
               }

               var4.append(var8);
            }
         } else {
            if (var8 == '\r' && var7 + 1 < var0.length() && var0.charAt(var7 + 1) == '\n') {
               var7++;
            }

            var3.add(var4.toString());
            var2.add(var3);
            if (var2.size() > 100000) {
               throw new IOException("词表行数过多");
            }

            var3 = new ArrayList();
            var4.setLength(0);
            var6 = false;
         }

         if (var4.length() > 20000) {
            throw new IOException("词表中有过长字段");
         }
      }

      if (var5) {
         throw new IOException("CSV 引号没有配对");
      } else {
         var3.add(var4.toString());
         var2.add(var3);
         return var2;
      }
   }

   public static String serialize(List<Word> var0) {
      StringBuilder var1 = new StringBuilder("word\tmeaning\n");

      for (Word var2 : var0) {
         var1.append(quote(var2.english)).append('\t').append(quote(var2.meaning)).append('\n');
      }

      return var1.toString();
   }

   private static String quote(String var0) {
      return "\"" + var0.replace("\"", "\"\"") + "\"";
   }

   private WordLists() {
   }
}
