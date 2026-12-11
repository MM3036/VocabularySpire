package vocabularyspire;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class CourseIO {
   private static final int MAX_TOTAL = 16777216;
   private static final long MAX_ZIP = 20971520L;

   public static Course read(File var0) throws IOException {
      if (var0.isDirectory()) {
         return readFolder(var0);
      } else if (!var0.getName().toLowerCase(Locale.ROOT).endsWith(".zip") && !zipSignature(var0)) {
         String var1 = var0.getName();
         String var2 = var1.toLowerCase(Locale.ROOT);
         if (!var2.endsWith(".csv") && !var2.endsWith(".tsv") && !var2.endsWith(".txt")) {
            var1 = "系统导入的单章词表.csv";
         }

         FileInputStream var3 = new FileInputStream(var0);

         Course var5;
         try {
            var5 = build(Collections.singletonList(new CourseIO.Source(var1, WordLists.read(var3))));
         } finally {
            var3.close();
         }

         return var5;
      } else {
         return readZip(var0);
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   private static boolean zipSignature(File var0) throws IOException {
      Throwable var1 = null;
      Object var2 = null;

      try {
         FileInputStream var3 = new FileInputStream(var0);

         boolean var10000;
         try {
            int var4 = var3.read();
            int var5 = var3.read();
            int var6 = var3.read();
            int var7 = var3.read();
            var10000 = var4 == 80 && var5 == 75 && (var6 == 3 && var7 == 4 || var6 == 5 && var7 == 6 || var6 == 7 && var7 == 8);
         } finally {
            if (var3 != null) {
               var3.close();
            }
         }

         return var10000;
      } catch (Throwable var13) {
         throw var13;
      }
   }

   private static Course readFolder(File var0) throws IOException {
      ArrayList var1 = new ArrayList();
      int[] var2 = new int[2];
      collect(var0.getCanonicalFile(), var0.getCanonicalFile(), var1, var2, 0);
      return build(var1);
   }

   private static void collect(File var0, File var1, List<CourseIO.Source> var2, int[] var3, int var4) throws IOException {
      if (var4 > 16) {
         throw new IOException("章节目录层级过深");
      } else {
         File[] var5 = var1.listFiles();
         if (var5 == null) {
            throw new IOException("无法读取目录：" + var1.getName());
         } else {
            for (File var6 : var5) {
               if (++var3[0] > 10000) {
                  throw new IOException("目录文件数量过多，请单独建立词表文件夹");
               }

               if (!var6.getName().startsWith(".") && !Files.isSymbolicLink(var6.toPath())) {
                  if (var6.isDirectory()) {
                     collect(var0, var6, var2, var3, var4 + 1);
                  } else if (chapterFile(var6.getName())) {
                     FileInputStream var11 = new FileInputStream(var6);

                     String var10;
                     try {
                        var10 = WordLists.read(var11);
                     } finally {
                        var11.close();
                     }

                     var3[1] += var10.getBytes(StandardCharsets.UTF_8).length;
                     if (var3[1] > 16777216) {
                        throw new IOException("整本词表内容不能超过 16 MB");
                     }

                     String var12 = var0.toPath().relativize(var6.toPath()).toString().replace('\\', '/');
                     var2.add(new CourseIO.Source(var12, var10));
                     if (var2.size() > 512) {
                        throw new IOException("最多导入 512 个章节");
                     }
                  }
               }
            }
         }
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   private static Course readZip(File var0) throws IOException {
      if (var0.length() > 20971520L) {
         throw new IOException("章节 ZIP 不能超过 20 MB");
      } else {
         ArrayList var1 = new ArrayList();
         int var2 = 0;
         int var3 = 0;
         Throwable var4 = null;
         Object var5 = null;

         try {
            ZipFile var6 = new ZipFile(var0, StandardCharsets.UTF_8);

            try {
               Enumeration var7 = var6.entries();

               while (var7.hasMoreElements()) {
                  ZipEntry var8 = (ZipEntry)var7.nextElement();
                  if (++var2 > 10000) {
                     throw new IOException("ZIP 内文件数量过多");
                  }

                  String var9 = var8.getName().replace('\\', '/');

                  while (var9.startsWith("./")) {
                     var9 = var9.substring(2);
                  }

                  if (!var8.isDirectory() && chapterFile(var9) && !hidden(var9)) {
                     if (var9.startsWith("/") || var9.matches("^[A-Za-z]:.*") || Arrays.asList(var9.split("/")).contains("..")) {
                        throw new IOException("章节文件路径无效：" + var9);
                     }

                     Throwable var11 = null;
                     Object var12 = null;

                     String var10;
                     try {
                        InputStream var13 = var6.getInputStream(var8);

                        try {
                           var10 = WordLists.read(var13);
                        } finally {
                           if (var13 != null) {
                              var13.close();
                           }
                        }
                     } catch (Throwable var31) {
                        throw var31;
                     }

                     var3 += var10.getBytes(StandardCharsets.UTF_8).length;
                     if (var3 > 16777216) {
                        throw new IOException("ZIP 解压后的词表内容不能超过 16 MB");
                     }

                     var1.add(new CourseIO.Source(var9, var10));
                     if (var1.size() > Course.MAX_CHAPTERS) {
                        throw new IOException("最多导入 " + Course.MAX_CHAPTERS + " 个章节");
                     }
                  }
               }
            } finally {
               if (var6 != null) {
                  var6.close();
               }
            }
         } catch (Throwable var33) {
            throw var33;
         }

         return build(var1);
      }
   }

   private static boolean chapterFile(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      return var1.endsWith(".csv") || var1.endsWith(".tsv");
   }

   private static boolean hidden(String var0) {
      String[] var4;
      for (String var1 : var4 = var0.split("/")) {
         if (var1.startsWith(".") || var1.equals("__MACOSX")) {
            return true;
         }
      }

      return false;
   }

   private static Course build(List<CourseIO.Source> var0) throws IOException {
      if (var0.isEmpty()) {
         throw new IOException("没有找到 CSV / TSV 章节文件");
      } else {
         List<CourseIO.Source> var11 = new ArrayList<>(var0);
         String var1 = parent(((CourseIO.Source)var11.get(0)).path);

         for (CourseIO.Source var2 : var11) {
            while (!var2.path.startsWith(var1)) {
               var1 = parent(var1.substring(0, var1.length() - 1));
            }
         }

         String var12 = var1;
         Collections.sort(var11, (var1x, var2x) -> natural(var1x.path.substring(var12.length()), var2x.path.substring(var12.length())));
         ArrayList var13 = new ArrayList();
         HashSet var4 = new HashSet();

         for (CourseIO.Source var5 : var11) {
            String var7 = var5.path.substring(var12.length());
            String var8 = var7.toLowerCase(Locale.ROOT);
            if (!var4.add(var8)) {
               throw new IOException("章节路径重复：" + var7);
            }

            String var9 = var7.substring(0, var7.lastIndexOf(46));
            var13.add(new Chapter(Chapter.hash(var8), var9, var5.words));
         }

         try {
            return new Course(var13);
         } catch (IllegalArgumentException var10) {
            throw new IOException(var10.getMessage(), var10);
         }
      }
   }

   private static String parent(String var0) {
      int var1 = var0.lastIndexOf(47);
      return var1 < 0 ? "" : var0.substring(0, var1 + 1);
   }

   public static int natural(String var0, String var1) {
      int var2 = 0;
      int var3 = 0;

      while (var2 < var0.length() && var3 < var1.length()) {
         char var4 = var0.charAt(var2);
         char var5 = var1.charAt(var3);
         if (digit(var4) && digit(var5)) {
            int var12 = var2;
            int var7 = var3;

            while (var12 < var0.length() && digit(var0.charAt(var12))) {
               var12++;
            }

            while (var7 < var1.length() && digit(var1.charAt(var7))) {
               var7++;
            }

            int var8 = var2;
            int var9 = var3;

            while (var8 + 1 < var12 && var0.charAt(var8) == '0') {
               var8++;
            }

            while (var9 + 1 < var7 && var1.charAt(var9) == '0') {
               var9++;
            }

            if (var12 - var8 != var7 - var9) {
               return Integer.compare(var12 - var8, var7 - var9);
            }

            int var10 = var0.substring(var8, var12).compareTo(var1.substring(var9, var7));
            if (var10 != 0) {
               return var10;
            }

            var2 = var12;
            var3 = var7;
         } else {
            int var6 = Character.compare(Character.toLowerCase(var4), Character.toLowerCase(var5));
            if (var6 != 0) {
               return var6;
            }

            var2++;
            var3++;
         }
      }

      int var11 = Integer.compare(var0.length() - var2, var1.length() - var3);
      return var11 != 0 ? var11 : var0.compareTo(var1);
   }

   private static boolean digit(char var0) {
      return var0 >= '0' && var0 <= '9';
   }

   // $VF: Could not inline inconsistent finally blocks
   public static byte[] encode(Course var0) throws IOException {
      ByteArrayOutputStream var1 = new ByteArrayOutputStream();
      Throwable var2 = null;
      Object var3 = null;

      try {
         ZipOutputStream var4 = new ZipOutputStream(var1);

         try {
            Properties var5 = new Properties();
            var5.setProperty("format", "2");
            var5.setProperty("count", Integer.toString(var0.chapters.size()));
            var5.setProperty("parts", Integer.toString(var0.parts.size()));
            var5.setProperty("legacyFingerprint", var0.legacyFingerprint == null ? "" : var0.legacyFingerprint);

            for (int var6 = 0; var6 < var0.parts.size(); var6++) {
               CoursePart var7 = var0.parts.get(var6);
               String var8 = "part." + var6 + ".";
               var5.setProperty(var8 + "id", var7.id);
               var5.setProperty(var8 + "name", var7.name);
               var5.setProperty(var8 + "fingerprint", var7.fingerprint);
               var5.setProperty(var8 + "scoped", Boolean.toString(var7.scoped));
               var5.setProperty(var8 + "start", Integer.toString(var0.partStart(var6)));
               var5.setProperty(var8 + "count", Integer.toString(var7.chapters.size()));
            }

            for (int var15 = 0; var15 < var0.chapters.size(); var15++) {
               Chapter var16 = var0.chapters.get(var15);
               var5.setProperty(var15 + ".id", var16.id);
               var5.setProperty(var15 + ".name", var16.name);
               var5.setProperty(var15 + ".sourceId", var16.sourceId);
               var4.putNextEntry(new ZipEntry("chapter-" + var15 + ".tsv"));
               var4.write(WordLists.serialize(var16.words).getBytes(StandardCharsets.UTF_8));
               var4.closeEntry();
            }

            var4.putNextEntry(new ZipEntry("manifest.properties"));
            var5.store(var4, "VocabularySpire course 1");
            var4.closeEntry();
         } finally {
            if (var4 != null) {
               var4.close();
            }
         }
      } catch (Throwable var14) {
         throw var14;
      }

      return var1.toByteArray();
   }

   // $VF: Could not inline inconsistent finally blocks
   public static Course decode(File var0) throws IOException {
      Throwable var1 = null;
      Object var2 = null;

      try {
         ZipFile var3 = new ZipFile(var0, StandardCharsets.UTF_8);

         Course var10000;
         try {
            ZipEntry var4 = var3.getEntry("manifest.properties");
            if (var4 == null) {
               throw new IOException("已保存的章节清单缺失");
            }

            Properties var5 = new Properties();
            Throwable var6 = null;
            Object var7 = null;

            try {
               InputStream var8 = var3.getInputStream(var4);

               try {
                  var5.load(var8);
               } finally {
                  if (var8 != null) {
                     var8.close();
                  }
               }
            } catch (Throwable var69) {
               throw var69;
            }

            int var73;
            try {
               var73 = Integer.parseInt(var5.getProperty("count", "0"));
            } catch (NumberFormatException var65) {
               throw new IOException("章节清单损坏", var65);
            }

            boolean var74 = "2".equals(var5.getProperty("format"));
            if (var73 < (var74 ? 0 : 1) || var73 > 4096) {
               throw new IOException("已保存的章节数量无效");
            }

            ArrayList var75 = new ArrayList();

            for (int var9 = 0; var9 < var73; var9++) {
               String var10 = var5.getProperty(var9 + ".id");
               String var11 = var5.getProperty(var9 + ".name");
               String var12 = var5.getProperty(var9 + ".sourceId", var10);
               ZipEntry var13 = var3.getEntry("chapter-" + var9 + ".tsv");
               if (var10 == null || !var10.matches("[0-9a-f]{64}") || var12 == null || !var12.matches("[0-9a-f]{64}") || var11 == null || var13 == null) {
                  throw new IOException("第 " + (var9 + 1) + " 章损坏");
               }

               Throwable var14 = null;
               Object var15 = null;

               try {
                  InputStream var16 = var3.getInputStream(var13);

                  try {
                     var75.add(new Chapter(var10, var11, WordLists.parse(WordLists.read(var16)), var12));
                  } finally {
                     if (var16 != null) {
                        var16.close();
                     }
                  }
               } catch (Throwable var67) {
                  throw var67;
               }
            }

            try {
               if (var74) {
                  int var76 = Integer.parseInt(var5.getProperty("parts", "-1"));
                  int var77 = 0;
                  if (var76 >= 0 && var76 <= var73) {
                     ArrayList var78 = new ArrayList();
                     int var79 = 0;

                     while (var79 < var76) {
                        String var81 = "part." + var79 + ".";
                        int var82 = Integer.parseInt(var5.getProperty(var81 + "start", "-1"));
                        int var83 = Integer.parseInt(var5.getProperty(var81 + "count", "0"));
                        if (var82 == var77 && var83 >= 1 && var83 <= var73 - var82) {
                           String var84 = var5.getProperty(var81 + "scoped");
                           if (var5.getProperty(var81 + "name") != null && ("true".equals(var84) || "false".equals(var84))) {
                              var78.add(
                                 new CoursePart(
                                    var5.getProperty(var81 + "id"),
                                    var5.getProperty(var81 + "name"),
                                    var5.getProperty(var81 + "fingerprint"),
                                    Boolean.parseBoolean(var84),
                                    var75.subList(var82, var82 + var83)
                                 )
                              );
                              var77 += var83;
                              var79++;
                              continue;
                           }

                           throw new IllegalArgumentException("部分名称或标识缺失");
                        }

                        throw new IllegalArgumentException("部分章节范围无效");
                     }

                     if (var77 != var73) {
                        throw new IllegalArgumentException("部分章节数量不一致");
                     }

                     String var80 = var5.getProperty("legacyFingerprint", "");
                     if (!var80.isEmpty() && !var80.matches("[0-9a-f]{64}")) {
                        throw new IllegalArgumentException("旧词表标识无效");
                     }

                     return Course.fromParts(var78, var80.isEmpty() ? null : var80);
                  }

                  throw new IllegalArgumentException("词表部分数量无效");
               }

               var10000 = new Course(var75);
            } catch (IllegalArgumentException var70) {
               throw new IOException("词表目录损坏：" + var70.getMessage(), var70);
            }
         } finally {
            if (var3 != null) {
               var3.close();
            }
         }

         return var10000;
      } catch (Throwable var72) {
         throw var72;
      }
   }

   private CourseIO() {
   }

   private static final class Source {
      final String path;
      final List<Word> words;

      Source(String var1, String var2) throws IOException {
         this.path = var1;

         try {
            this.words = WordLists.parse(var2);
         } catch (IOException var4) {
            throw new IOException(var1 + "：" + var4.getMessage(), var4);
         }

         if (WordLists.serialize(this.words).getBytes(StandardCharsets.UTF_8).length > 2097152) {
            throw new IOException(var1 + "：章节内容过大");
         }
      }
   }
}
