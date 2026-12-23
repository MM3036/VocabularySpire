package vocabularyspire;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;

public final class Storage {
   public final File directory;
   private final Properties config = new Properties();
   private Properties achievementCache;
   private BoneDragonStore boneDragon;
   public boolean cards = true;
   public boolean rooms = true;
   public boolean sequential = true;
   public boolean guideSeen;
   public boolean reviewMode;
   private GameMode gameMode;
   boolean vanillaGuideSeen;
   public boolean reviewGuideSeen;
   public boolean warehouseGuideSeen;
   public boolean playGuideFloatVisible;
   public boolean nightTheme;
   public boolean firstCET4NoticeSeen;
   public boolean firstActNoticeSeen;
   public boolean firstPressureNoticeSeen;
   public boolean firstRevivalNoticeSeen;
   public String updateNoticeVersion = "";
   public String englishTestFont = "ROBOTO";
   public int cursor = 0;
   static final int HUD_POSITION_MAX = 10000;
   int hudX = -1;
   int hudY = -1;
   int playGuideX = -1;
   int playGuideY = -1;
   public int roomBaseQuestions = 10;
   public int examInitialFailurePercent = 90;
   public String warning = "";
   public final StudyHealthRules healthRules = new StudyHealthRules();

   public Storage(File var1) throws IOException {
      this.directory = var1;
      if (!var1.isDirectory() && !var1.mkdirs()) {
         throw new IOException("无法创建配置目录：" + var1);
      } else {
         File var2 = new File(var1, "settings.properties");
         if (var2.isFile()) {
            FileInputStream var3 = new FileInputStream(var2);

            try {
               this.config.load(var3);
            } finally {
               var3.close();
            }
         }

         this.cards = Boolean.parseBoolean(this.config.getProperty("onCard", "true"));
         this.rooms = Boolean.parseBoolean(this.config.getProperty("onRoom", "true"));
         this.sequential = Boolean.parseBoolean(this.config.getProperty("sequential", "true"));
         this.nightTheme = Boolean.parseBoolean(this.config.getProperty("nightTheme", "false"));
         this.guideSeen = Boolean.parseBoolean(this.config.getProperty("guideSeen", "false"));
         this.reviewMode = Boolean.parseBoolean(this.config.getProperty("reviewMode", "false"));
         if ("VANILLA".equals(this.config.getProperty("gameMode"))) {
            this.gameMode = GameMode.VANILLA;
         } else if ("REVIEW".equals(this.config.getProperty("gameMode"))) {
            this.reviewMode = true;
         } else if ("LEARNING".equals(this.config.getProperty("gameMode"))) {
            this.reviewMode = false;
         }
         this.vanillaGuideSeen = Boolean.parseBoolean(this.config.getProperty("vanillaGuideSeen", "false"));
         this.reviewGuideSeen = Boolean.parseBoolean(this.config.getProperty("reviewGuideSeen", "false"));
         this.warehouseGuideSeen = Boolean.parseBoolean(this.config.getProperty("warehouseGuideSeen", "false"));
         this.playGuideFloatVisible = Boolean.parseBoolean(this.config.getProperty("playGuideFloatVisible", "false"));
         this.firstCET4NoticeSeen = Boolean.parseBoolean(this.config.getProperty("firstCET4NoticeSeen", "false"));
         this.firstActNoticeSeen = Boolean.parseBoolean(this.config.getProperty("firstActNoticeSeen", "false"));
         this.firstPressureNoticeSeen = Boolean.parseBoolean(this.config.getProperty("firstPressureNoticeSeen", "false"));
         this.firstRevivalNoticeSeen = Boolean.parseBoolean(this.config.getProperty("firstRevivalNoticeSeen", "false"));
         this.updateNoticeVersion = this.config.getProperty("updateNoticeVersion", "");
         this.englishTestFont = fontSetting(this.config.getProperty("englishTestFont", "ROBOTO"));

         try {
            this.cursor = Integer.parseInt(this.config.getProperty("cursor", "0"));
         } catch (NumberFormatException var7) {
         }

         this.hudX = this.setting("wordHudX", -1, -1, 10000);
         this.hudY = this.setting("wordHudY", -1, -1, 10000);
         this.playGuideX = this.setting("playGuideX", -1, -1, 10000);
         this.playGuideY = this.setting("playGuideY", -1, -1, 10000);
         this.roomBaseQuestions = this.setting("roomBaseQuestions", 10, 1, 100);
         this.examInitialFailurePercent = this.setting("examInitialFailurePercent", 90, 0, 100);
         this.healthRules.rewardEvery = this.setting("rewardEvery", 1, 1, 1000);
         this.healthRules.rewardHp = this.setting("rewardHp", 1, 0, 1000);
         this.healthRules.rewardMaxErrors = this.setting("rewardMaxErrors", 1, 0, 1000);
         this.healthRules.penaltyStart = this.setting("penaltyStart", 4, 1, 1000);
         this.healthRules.penaltyHp = this.setting("penaltyHp", 1, 0, 1000);
         this.healthRules.consecutive = Boolean.parseBoolean(this.config.getProperty("penaltyConsecutive", "false"));
         this.healthRules.everyBlock = Boolean.parseBoolean(this.config.getProperty("penaltyEveryBlock", "false"));
      }
   }

   GameMode gameMode() {
      return this.gameMode == GameMode.VANILLA ? this.gameMode : this.legacyGameMode();
   }

   GameMode legacyGameMode() {
      return GameMode.fromReview(this.reviewMode);
   }

   void gameMode(GameMode mode) {
      this.gameMode = mode;
      if (mode != GameMode.VANILLA) this.reviewMode = mode == GameMode.REVIEW;
   }

   private int setting(String var1, int var2, int var3, int var4) {
      try {
         return Math.max(var3, Math.min(var4, Integer.parseInt(this.config.getProperty(var1, Integer.toString(var2)))));
      } catch (NumberFormatException var5) {
         return var2;
      }
   }

   private static String fontSetting(String value) {
      return "LATO".equals(value) || "LORA".equals(value) || "ROBOTO".equals(value) ? value : "ROBOTO";
   }

   public List<Word> loadWords() throws IOException {
      File var1 = new File(this.directory, "words.tsv");
      if (var1.isFile()) {
         FileInputStream var11 = new FileInputStream(var1);

         List var4;
         try {
            var4 = WordLists.parse(WordLists.read(var11));
         } finally {
            var11.close();
         }

         return var4;
      } else {
         InputStream var2 = Storage.class.getResourceAsStream("/vocabularyspire/default.tsv");
         if (var2 == null) {
            throw new IOException("缺少默认词表");
         } else {
            List var3;
            try {
               var3 = WordLists.parse(WordLists.read(var2));
            } finally {
               var2.close();
            }

            this.install(var3);
            return var3;
         }
      }
   }

   public void install(List<Word> var1) throws IOException {
      atomic(new File(this.directory, "words.tsv"), WordLists.serialize(var1).getBytes(StandardCharsets.UTF_8));
      this.cursor = 0;
      this.save();
   }

   public Course loadCourse() throws IOException {
      File var1 = new File(this.directory, "course.vsc");
      if (var1.isFile()) {
         return CourseIO.decode(var1);
      } else {
         Course var2 = Course.single("原词表", this.loadWords());
         this.installCourse(var2);
         return var2;
      }
   }

   public void installCourse(Course var1) throws IOException {
      atomic(new File(this.directory, "course.vsc"), CourseIO.encode(var1));
   }

   Course loadWarehouse() throws IOException {
      File file = new File(this.directory, "warehouse.vsc");
      return file.isFile() ? CourseIO.decode(file) : Course.fromParts(java.util.Collections.emptyList(), null);
   }

   void saveWarehouse(Course warehouse) throws IOException {
      atomic(new File(this.directory, "warehouse.vsc"), CourseIO.encode(warehouse));
   }

   BoneDragonStore boneDragon() throws IOException {
      if (this.boneDragon == null) this.boneDragon = new BoneDragonStore(this.directory);
      return this.boneDragon;
   }

   String loadNextRunBook() throws IOException {
      Path var1 = new File(this.directory, "next-tower-book").toPath();
      if (!Files.exists(var1)) {
         return null;
      } else if (Files.size(var1) != 64L) {
         throw new IOException("下局词组记录无效");
      } else {
         String var2 = new String(Files.readAllBytes(var1), StandardCharsets.US_ASCII);
         if (!var2.matches("[0-9a-f]{64}")) {
            throw new IOException("下局词组标识无效");
         } else {
            return var2;
         }
      }
   }

   void saveNextRunBook(String var1) throws IOException {
      File var2 = new File(this.directory, "next-tower-book");
      if (var1 == null) {
         Files.deleteIfExists(var2.toPath());
      } else {
         atomic(var2, var1.getBytes(StandardCharsets.US_ASCII));
      }
   }

   Set<String> loadRunSelection(Course catalog) throws IOException {
      Properties history = new Properties();
      File file = this.runSelectionFile();
      if (file.exists()) {
         try (InputStream input = new FileInputStream(file)) {
            history.load(input);
         } catch (IllegalArgumentException e) {
            throw new IOException("上一局选词历史无法读取", e);
         }
      }
      Set<String> selected = new LinkedHashSet<>();
      for (Chapter chapter : catalog.chapters) {
         if (!"false".equals(history.getProperty(chapter.id))) {
            selected.add(chapter.id);
         }
      }
      return selected;
   }

   void saveRunSelection(Course catalog, Set<String> selected) throws IOException {
      Properties history = new Properties();
      for (Chapter chapter : catalog.chapters) {
         history.setProperty(chapter.id, Boolean.toString(selected.contains(chapter.id)));
      }
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      history.store(bytes, "VocabularySpire last confirmed tower chapters");
      atomic(this.runSelectionFile(), bytes.toByteArray());
   }

   private File runSelectionFile() {
      return new File(this.directory, "last-run-selection.properties");
   }

   void pruneRunSelection(Course catalog) throws IOException {
      if (this.runSelectionFile().isFile()) {
         this.saveRunSelection(catalog, this.loadRunSelection(catalog));
      }
   }

   Properties loadScreening(String var1) throws IOException {
      File var2 = new File(this.directory, "screening/" + var1 + ".properties");
      if (!var2.exists()) {
         return null;
      } else if (var2.isFile() && var2.length() <= 2097152L) {
         Properties var3 = new Properties();
         FileInputStream var4 = new FileInputStream(var2);

         try {
            var3.load(var4);
         } catch (IllegalArgumentException var8) {
            throw new IOException("刷词进度文件损坏，原文件已保留", var8);
         } finally {
            var4.close();
         }

         return var3;
      } else {
         throw new IOException("刷词进度文件无效");
      }
   }

   void saveScreening(String var1, Properties var2) throws IOException {
      File var3 = new File(this.directory, "screening");
      if (!var3.isDirectory() && !var3.mkdirs()) {
         throw new IOException("无法创建筛词进度目录");
      } else {
         ByteArrayOutputStream var4 = new ByteArrayOutputStream();
         var2.store(var4, "VocabularySpire screening batch");
         atomic(new File(var3, var1 + ".properties"), var4.toByteArray());
      }
   }

   // $VF: Could not inline inconsistent finally blocks
   public MasteryProgress loadProgress() throws IOException {
      Properties var1 = new Properties();
      File var2 = new File(this.directory, "progress.properties");
      if (var2.isFile()) {
         Throwable var3 = null;
         Object var4 = null;

         try {
            FileInputStream var5 = new FileInputStream(var2);

            try {
               var1.load(var5);
            } finally {
               if (var5 != null) {
                  var5.close();
               }
            }
         } catch (Throwable var13) {
            throw var13;
         }
      }

      MasteryProgress var14 = MasteryProgress.from(var1);
      if (var2.isFile() && var2.length() > 0L) {
         ByteArrayOutputStream var15 = new ByteArrayOutputStream();
         var1.store(var15, "VocabularySpire mastery progress 1");
         if (var2.length() - var15.size() > 65536L) {
            atomic(var2, var15.toByteArray());
         }
      }

      ProgressIO022.loaded(this, var14);
      return var14;
   }

   public void saveProgress(MasteryProgress var1) throws IOException {
      ProgressIO022.save(this, var1);
   }

   public boolean hasAchievement() {
      return this.hasAchievement("cet4_final_victory");
   }

   public boolean unlockAchievement() throws IOException {
      return this.unlockAchievement("cet4_final_victory");
   }

   public boolean hasHomeAchievement() {
      return this.hasAchievement("go_home_child");
   }

   public boolean unlockHomeAchievement() throws IOException {
      return this.unlockAchievement("go_home_child");
   }

   // $VF: Could not inline inconsistent finally blocks
   private Properties achievements() throws IOException {
      if (this.achievementCache != null) {
         return this.achievementCache;
      } else {
         Properties var1 = new Properties();
         File var2 = new File(this.directory, "achievements.properties");
         if (var2.exists()) {
            Throwable var3 = null;
            Object var4 = null;

            try {
               FileInputStream var5 = new FileInputStream(var2);

               try {
                  var1.load(var5);
               } finally {
                  if (var5 != null) {
                     var5.close();
                  }
               }
            } catch (Throwable var11) {
               throw var11;
            }
         }

         this.achievementCache = var1;
         return var1;
      }
   }

   private boolean hasAchievement(String var1) {
      try {
         return Boolean.parseBoolean(this.achievements().getProperty(var1, "false"));
      } catch (IOException var2) {
         return false;
      }
   }

   private boolean unlockAchievement(String var1) throws IOException {
      Properties var2 = new Properties();
      var2.putAll(this.achievements());
      if (Boolean.parseBoolean(var2.getProperty(var1, "false"))) {
         return false;
      } else {
         var2.setProperty(var1, "true");
         ByteArrayOutputStream var3 = new ByteArrayOutputStream();
         var2.store(var3, "VocabularySpire achievements");
         atomic(new File(this.directory, "achievements.properties"), var3.toByteArray());
         this.achievementCache = var2;
         return true;
      }
   }

   public Set<String> loadNotebookHidden() throws IOException {
      return this.loadNotebookHidden(null);
   }

   // $VF: Could not inline inconsistent finally blocks
   public Set<String> loadNotebookHidden(String var1) throws IOException {
      Properties var2 = new Properties();
      File var3 = new File(this.directory, "notebook-hidden.properties");
      if (var3.exists()) {
         Throwable var4 = null;
         Object var5 = null;

         try {
            FileInputStream var6 = new FileInputStream(var3);

            try {
               var2.load(var6);
            } finally {
               if (var6 != null) {
                  var6.close();
               }
            }
         } catch (Throwable var13) {
            throw var13;
         }
      }

      String var14 = var2.getProperty("scope", "");
      if (var1 != null && !var14.isEmpty() && !var1.equals(var14)) {
         return new HashSet<>();
      } else {
         HashSet var15 = new HashSet();

         for (String var16 : var2.stringPropertyNames()) {
            if (var16.matches("[0-9a-f]{64}\\.[0-9a-f]{64}") && "true".equals(var2.getProperty(var16))) {
               var15.add(var16);
            }
         }

         return var15;
      }
   }

   public void saveNotebookHidden(Set<String> var1) throws IOException {
      this.saveNotebookHidden(var1, null);
   }

   public void saveNotebookHidden(Set<String> var1, String var2) throws IOException {
      Properties var3 = new Properties();
      var3.setProperty("format", var2 == null ? "1" : "2");
      if (var2 != null) {
         var3.setProperty("scope", var2);
      }

      for (String var4 : var1) {
         var3.setProperty(var4, "true");
      }

      ByteArrayOutputStream var6 = new ByteArrayOutputStream();
      var3.store(var6, "Notebook visibility only; mastery records are unchanged");
      atomic(new File(this.directory, "notebook-hidden.properties"), var6.toByteArray());
   }

   public void save() {
      this.roomBaseQuestions = Math.max(1, Math.min(100, this.roomBaseQuestions));
      this.config.setProperty("roomBaseQuestions", Integer.toString(this.roomBaseQuestions));
      this.examInitialFailurePercent = ExamRules.clampInitial(this.examInitialFailurePercent);
      this.config.setProperty("examInitialFailurePercent", Integer.toString(this.examInitialFailurePercent));
      this.config.setProperty("onCard", Boolean.toString(this.cards));
      this.config.setProperty("onRoom", Boolean.toString(this.rooms));
      this.config.setProperty("sequential", Boolean.toString(this.sequential));
      this.config.setProperty("cursor", Integer.toString(this.cursor));
      this.config.setProperty("wordHudX", Integer.toString(this.hudX));
      this.config.setProperty("wordHudY", Integer.toString(this.hudY));
      this.config.setProperty("playGuideX", Integer.toString(this.playGuideX));
      this.config.setProperty("playGuideY", Integer.toString(this.playGuideY));
      this.config.setProperty("nightTheme", Boolean.toString(this.nightTheme));
      this.config.setProperty("englishTestFont", fontSetting(this.englishTestFont));
      this.config.setProperty("guideSeen", Boolean.toString(this.guideSeen));
      this.config.setProperty("reviewMode", Boolean.toString(this.reviewMode));
      this.config.setProperty("gameMode", this.gameMode().name());
      this.config.setProperty("vanillaGuideSeen", Boolean.toString(this.vanillaGuideSeen));
      this.config.setProperty("reviewGuideSeen", Boolean.toString(this.reviewGuideSeen));
      this.config.setProperty("warehouseGuideSeen", Boolean.toString(this.warehouseGuideSeen));
      this.config.setProperty("playGuideFloatVisible", Boolean.toString(this.playGuideFloatVisible));
      this.config.setProperty("firstCET4NoticeSeen", Boolean.toString(this.firstCET4NoticeSeen));
      this.config.setProperty("firstActNoticeSeen", Boolean.toString(this.firstActNoticeSeen));
      this.config.setProperty("firstPressureNoticeSeen", Boolean.toString(this.firstPressureNoticeSeen));
      this.config.setProperty("firstRevivalNoticeSeen", Boolean.toString(this.firstRevivalNoticeSeen));
      this.config.setProperty("updateNoticeVersion", this.updateNoticeVersion);
      this.config.setProperty("rewardEvery", Integer.toString(this.healthRules.rewardEvery));
      this.config.setProperty("rewardHp", Integer.toString(this.healthRules.rewardHp));
      this.config.setProperty("rewardMaxErrors", Integer.toString(this.healthRules.rewardMaxErrors));
      this.config.setProperty("penaltyStart", Integer.toString(this.healthRules.penaltyStart));
      this.config.setProperty("penaltyHp", Integer.toString(this.healthRules.penaltyHp));
      this.config.setProperty("penaltyConsecutive", Boolean.toString(this.healthRules.consecutive));
      this.config.setProperty("penaltyEveryBlock", Boolean.toString(this.healthRules.everyBlock));

      try {
         ByteArrayOutputStream var1 = new ByteArrayOutputStream();
         this.config.store(var1, "VocabularySpire 0.14.0");
         atomic(new File(this.directory, "settings.properties"), var1.toByteArray());
         this.warning = "";
      } catch (IOException var2) {
         this.warning = "设置未能保存：" + var2.getMessage();
      }
   }

   static void atomic(File var0, byte[] var1) throws IOException {
      Path var2 = Files.createTempFile(var0.getParentFile().toPath(), var0.getName(), ".tmp");

      try {
         Files.write(var2, var1);

         try {
            FileMoves.move(var2, var0.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (AtomicMoveNotSupportedException var6) {
            FileMoves.move(var2, var0.toPath(), StandardCopyOption.REPLACE_EXISTING);
         }
      } finally {
         Files.deleteIfExists(var2);
      }
   }
}
