package vocabularyspire;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public final class StudyExport {
   public static String csv(Course var0, MasteryProgress var1) {
      return csv(var0, var1, false);
   }

   public static String csv(Course var0, MasteryProgress var1, boolean var2) {
      return ReportCsv022.csv(var0, var1, var2);
   }

   private static String cell(String var0) {
      String var1 = var0.trim();
      if (!var1.isEmpty() && "=+-@".indexOf(var1.charAt(0)) >= 0 || !var0.isEmpty() && (var0.charAt(0) == '\t' || var0.charAt(0) == '\r')) {
         var0 = "'" + var0;
      }

      return "\"" + var0.replace("\"", "\"\"") + "\"";
   }

   public static StudyExport.Snapshot snapshot(Course var0, MasteryProgress var1) {
      return new StudyExport.Snapshot(csv(var0, var1).getBytes(StandardCharsets.UTF_8), var0.totalWords);
   }

   public static StudyExport.Snapshot reviewSnapshot(Course var0, MasteryProgress var1) {
      int var2 = 0;

      for (Chapter var3 : var0.chapters) {
         for (int var5 = 0; var5 < var3.words.size(); var5++) {
            if (var1.get(var3.wordKey(var5)).forgotten > 0) {
               var2++;
            }
         }
      }

      return new StudyExport.Snapshot(csv(var0, var1, true).getBytes(StandardCharsets.UTF_8), var2);
   }

   static StudyExport.Snapshot wordbookSnapshot(List<Word> var0) {
      return ReportCsv022.words(var0, false);
   }

   static StudyExport.Snapshot screeningSnapshot(String var0, List<Word> var1) {
      return ReportCsv022.words(var1, true);
   }

   static void recordReportMiss(JourneyRunSave.State var0, String var1) {
      if (var0.reportOnlyFailures == null) {
         var0.reportOnlyFailures = new HashMap<>();
      }

      Integer var2 = var0.reportOnlyFailures.get(var1);
      var0.reportOnlyFailures.put(var1, var2 == null ? 1 : (var2 == Integer.MAX_VALUE ? var2 : var2 + 1));
   }

   public static StudyExport.Snapshot report(Course var0, MasteryProgress var1, JourneyRunSave.State var2) {
      return report(var0, var1, var2, false);
   }

   public static StudyExport.Snapshot report(Course var0, MasteryProgress var1, JourneyRunSave.State var2, boolean var3) {
      return ReportCsv022.report(var0, var1, var2, var3);
   }

   public static File write(File var0, Course var1, MasteryProgress var2) throws IOException {
      return snapshot(var1, var2).write(var0);
   }

   public static String saveUri(File var0) throws IOException {
      return var0.getCanonicalFile().toPath().toUri().toASCIIString();
   }

   private StudyExport() {
   }

   private static final class Row {
      final Chapter chapter;
      final int chapterIndex;
      final int wordIndex;
      final Word word;
      final MasteryProgress.Record record;

      Row(Chapter var1, int var2, int var3, MasteryProgress var4) {
         this.chapter = var1;
         this.chapterIndex = var2;
         this.wordIndex = var3;
         this.word = var1.words.get(var3);
         this.record = var4.get(var1.wordKey(var3));
      }
   }

   public static final class Snapshot {
      private final byte[] bytes;
      private final int words;
      private final boolean report;
      private final String extension;

      private Snapshot(byte[] var1, int var2) {
         this(var1, var2, false);
      }

      private Snapshot(byte[] var1, int var2, boolean var3) {
         this(var1, var2, var3, "csv");
      }

      Snapshot(byte[] bytes, int words, String extension) {
         this(bytes, words, false, extension);
      }

      private Snapshot(byte[] var1, int var2, boolean var3, String extension) {
         this.bytes = var1;
         this.words = var2;
         this.report = var3;
         this.extension = extension;
      }

      String extension() {
         return this.extension;
      }

      public int byteCount() {
         return this.bytes.length;
      }

      public int wordCount() {
         return this.words;
      }

      void writeTo(OutputStream var1, int var2, int var3) throws IOException {
         var1.write(this.bytes, var2, var3);
      }

      public String text() {
         String text = new String(this.bytes, StandardCharsets.UTF_8);
         return text.startsWith("﻿") ? text.substring(1) : text;
      }

      // $VF: Could not inline inconsistent finally blocks
      public boolean matches(File var1) throws IOException {
         if (var1 != null && var1.isFile() && var1.length() == this.bytes.length) {
            Throwable var2 = null;
            Object var3 = null;

            try {
               FileInputStream var4 = new FileInputStream(var1);

               boolean var10000;
               try {
                  byte[] var5 = new byte[8192];
                  int var6 = 0;

                  int var7;
                  while ((var7 = var4.read(var5)) != -1) {
                     if (var7 != 0) {
                        if (var7 > this.bytes.length - var6) {
                           return false;
                        }

                        for (int var8 = 0; var8 < var7; var8++) {
                           if (var5[var8] != this.bytes[var6 + var8]) {
                              return false;
                           }
                        }

                        var6 += var7;
                     }
                  }

                  var10000 = this.bytes.length > 3 && var6 == this.bytes.length;
               } finally {
                  if (var4 != null) {
                     var4.close();
                  }
               }

               return var10000;
            } catch (Throwable var14) {
               throw var14;
            }
         } else {
            return false;
         }
      }

      public void verify(File var1) throws IOException {
         if (!this.matches(var1)) {
            throw new IOException("导出文件缺失或内容不完整（应为 " + this.bytes.length + " 字节）");
         }
      }

      // $VF: Could not inline inconsistent finally blocks
      public void saveAs(File var1, boolean var2) throws IOException {
         Path var3 = var1.getAbsoluteFile().toPath();
         Path var4 = var3.getParent();
         if (var4 == null || !Files.isDirectory(var4)) {
            throw new IOException("请选择存在的保存目录");
         } else if (Files.isDirectory(var3)) {
            throw new IOException("保存位置是文件夹，请选择文件名");
         } else if (!var2 && Files.exists(var3)) {
            throw new IOException("文件已经存在，未覆盖；请重新选择保存位置");
         } else {
            Path var5 = Files.createTempFile(var4, ".VocabularySpire-save-", ".tmp");

            try {
               Throwable var6 = null;
               Object var7 = null;

               try {
                  FileOutputStream var8 = new FileOutputStream(var5.toFile());

                  try {
                     var8.write(this.bytes);
                     var8.flush();
                     var8.getFD().sync();
                  } finally {
                     if (var8 != null) {
                        var8.close();
                     }
                  }
               } catch (Throwable var24) {
                  throw var24;
               }

               this.verify(var5.toFile());
               if (var2) {
                  try {
                     FileMoves.move(var5, var3, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                  } catch (AtomicMoveNotSupportedException var22) {
                     throw new IOException("保存目录不支持安全替换，请换一个新文件名", var22);
                  }
               } else {
                  FileMoves.move(var5, var3);
               }

               this.verify(var3.toFile());
            } finally {
               Files.deleteIfExists(var5);
            }
         }
      }

      public File ensureFile(File var1, File var2) throws IOException {
         try {
            if (this.matches(var2)) {
               return var2;
            }
         } catch (IOException var3) {
         }

         return this.write(var1);
      }

      // $VF: Could not inline inconsistent finally blocks
      public File write(File var1) throws IOException {
         File var2 = new File(var1, this.report ? "reports" : "exports");
         if (!var2.isDirectory() && !var2.mkdirs()) {
            throw new IOException("无法创建导出目录");
         } else {
            File var3 = new File(var2, (this.report ? "VocabularySpire-report-" : "VocabularySpire-errors-") + UUID.randomUUID() + "." + this.extension);
            Path var4 = Files.createTempFile(var2.toPath(), ".export-", ".tmp");
            boolean var5 = false;

            File var10;
            try {
               Throwable var6 = null;
               Object var7 = null;

               try {
                  FileOutputStream var8 = new FileOutputStream(var4.toFile());

                  try {
                     var8.write(this.bytes);
                     var8.flush();
                     var8.getFD().sync();
                  } finally {
                     if (var8 != null) {
                        var8.close();
                     }
                  }
               } catch (Throwable var32) {
                  throw var32;
               }

               this.verify(var4.toFile());

               try {
                  FileMoves.move(var4, var3.toPath(), StandardCopyOption.ATOMIC_MOVE);
               } catch (AtomicMoveNotSupportedException var30) {
                  FileMoves.move(var4, var3.toPath());
               }

               var5 = true;
               this.verify(var3);
               var10 = var3;
            } catch (IOException var33) {
               if (var5) {
                  try {
                     Files.deleteIfExists(var3.toPath());
                  } catch (IOException var29) {
                     var33.addSuppressed(var29);
                  }
               }

               throw var33;
            } finally {
               Files.deleteIfExists(var4);
            }

            return var10;
         }
      }
   }
}
