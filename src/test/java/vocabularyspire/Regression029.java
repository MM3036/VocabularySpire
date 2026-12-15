package vocabularyspire;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.Collections;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public final class Regression029 {
   private static void check(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }

   private static void bundledFont(String name) throws Exception {
      try (InputStream input = Regression029.class.getResourceAsStream("/vocabularyspire/fonts/" + name)) {
         check(input != null, "font bundled: " + name);
         byte[] signature = new byte[4];
         check(input.read(signature) == 4 && signature[0] == 0 && signature[1] == 1,
            "valid TrueType font: " + name);
      }
   }

   private static void fonts() throws Exception {
      bundledFont("Roboto.ttf");
      bundledFont("Lato-Regular.ttf");
      bundledFont("Lora.ttf");
      for (String license : new String[]{"OFL-ROBOTO.txt", "OFL-LATO.txt", "OFL-LORA.txt"}) {
         check(Regression029.class.getResource("/vocabularyspire/fonts/" + license) != null, "font license bundled: " + license);
      }
      check("LATO".equals(OverlayFonts.next("ROBOTO")) && "LORA".equals(OverlayFonts.next("LATO"))
         && "ROBOTO".equals(OverlayFonts.next("LORA")), "font picker cycles through the three bundled faces");

      Storage storage = new Storage(Files.createTempDirectory("vocab029-font-").toFile());
      storage.englishTestFont = "LORA";
      storage.save();
      check("LORA".equals(new Storage(storage.directory).englishTestFont), "selected font persists across reload");

      try (InputStream input = Regression029.class.getResourceAsStream("/检测用词表.csv")) {
         check(input != null, "downloadable detection word list is available");
         String csv = WordLists.read(input);
         check(WordLists.parse(csv).size() == 23, "detection word list parses as UTF-8 CSV");
         java.nio.file.Path file = Files.createTempFile("vocab029-wordlist-", ".csv");
         try {
            Files.write(file, csv.getBytes(StandardCharsets.UTF_8));
            check(CourseIO.read(file.toFile()).totalWords == 23, "detection word list can be imported directly");
         } finally {
            Files.deleteIfExists(file);
         }
      }
   }

   private static void importedChapterJoinsCurrentRun() throws Exception {
      Regression022.init();
      Course existing = Course.single("已有词表", Collections.singletonList(new Word("retain", "保留")));
      Storage storage = new Storage(Files.createTempDirectory("vocab029-import-").toFile());
      storage.installCourse(existing);
      Overlay ui = new Overlay(storage, existing, null, true);
      JourneyRunSave run = new JourneyRunSave();
      JourneyTests.Game game = new JourneyTests.Game();
      JourneyController journey = new JourneyController(ui, run, game, new Random(9), true);
      try {
         ui.newRun();
         journey.selectScope(Collections.singleton(existing.chapters.get(0).id));
         journey.tick();

         Field sessionField = Overlay.class.getDeclaredField("session");
         sessionField.setAccessible(true);
         MasterySession session = (MasterySession)sessionField.get(ui);
         MasterySession.Review pending = session.select();

         Course addition = Course.single("当局导入", Collections.singletonList(new Word("immediate", "立即")));
         Course updated = ui.notebookCourse().append(addition, "当局导入");
         storage.installCourse(updated);
         Method accept = Overlay.class.getDeclaredMethod("acceptCatalog", Course.class);
         accept.setAccessible(true);
         accept.invoke(ui, updated);

         check(session.select() == pending, "import preserves the question already in progress");
         check(session.course.chapters.size() == 2, "import appends its chapter to the active study session");
         check(run.state().selectedChapters.contains(updated.chapters.get(1).id), "import persists the new chapter in this run");
         check(storage.loadRunSelection(updated).contains(updated.chapters.get(1).id), "new chapter is included in the next run's saved selection");

         String oldKey = pending.key;
         for (int i = 0; i < 3; i++) {
            MasterySession.Review active = session.select();
            check(active != null && oldKey.equals(active.key), "the outstanding old chapter remains active until completed");
            MasteryProgress.Record before = ui.progress().get(oldKey);
            ui.progress().answer(oldKey, true);
            storage.saveProgress(ui.progress());
            check(journey.afterGrade(oldKey, before, ui.progress().get(oldKey)), "answer settles during current run");
            session.answerSaved();
         }
         MasterySession.Review next = session.select();
         check(next != null && next.chapter.id.equals(updated.chapters.get(1).id), "imported words are offered after current chapter completion");
      } finally {
         ui.pronunciation.close();
      }
   }

   public static void main(String[] args) throws Exception {
      fonts();
      importedChapterJoinsCurrentRun();
      System.out.println("PASS REGRESSION 029: bundled English fonts, saved preference, uninterrupted current-run wordbook imports");
   }
}
