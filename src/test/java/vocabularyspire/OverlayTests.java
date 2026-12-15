package vocabularyspire;

import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.GdxNativesLoader;
import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.file.Files;
import java.io.IOException;
import java.util.*;

/** Input integration using real libGDX interfaces, mock input/GL, and no game jar. */
public final class OverlayTests {
    static boolean leftOnly;
    private static boolean down, tapped;
    private static int x, y;
    private static int graphicsWidth = 1920, graphicsHeight = 1080;
    static void resize(int viewportWidth, int viewportHeight, int settingsWidth, int settingsHeight) {
        graphicsWidth = viewportWidth; graphicsHeight = viewportHeight;
        com.megacrit.cardcrawl.core.Settings.WIDTH = settingsWidth;
        com.megacrit.cardcrawl.core.Settings.HEIGHT = settingsHeight;
    }
    private static boolean backPressed;
    private static int checks;
    private static Overlay ui;

    private static Object value(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0f;
        if (type == double.class) return 0d;
        return null;
    }
    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler);
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
    }
    private static Object field(String name) throws Exception {
        Field f = Overlay.class.getDeclaredField(name); f.setAccessible(true); return f.get(ui);
    }
    static boolean tick(boolean held, int px, int py) {
        down = held; x = px; y = graphicsHeight - py;
        return ui.tick();
    }
    static void idle() { tick(false, 0, 0); }
    static void click(int px, int py) {
        tick(true, px, py); tick(false, px, py); idle();
    }
    /** Backend saw both edges before this update, leaving only its per-frame tap flag. */
    static boolean quickClick(int px, int py) {
        tapped = true;
        try { return tick(false, px, py); }
        finally { tapped = false; }
    }
    /** Resolve a visible control, then exercise the real press/release path (not its Runnable). */
    static void clickLabel(String prefix) {
        try {
            idle();
            for (Object b : (java.util.List<?>) field("buttons")) {
                Class<?> type = b.getClass();
                Field label = type.getDeclaredField("label"); label.setAccessible(true);
                if (!((String) label.get(b)).startsWith(prefix)) continue;
                float[] bounds = new float[4]; String[] names = {"x", "y", "w", "h"};
                for (int i = 0; i < 4; i++) { Field f = type.getDeclaredField(names[i]); f.setAccessible(true); bounds[i] = f.getFloat(b); }
                click(Math.round((bounds[0] + bounds[2] / 2) * Gdx.graphics.getWidth() / com.megacrit.cardcrawl.core.Settings.WIDTH),
                        Math.round((bounds[1] + bounds[3] / 2) * Gdx.graphics.getHeight() / com.megacrit.cardcrawl.core.Settings.HEIGHT));
                return;
            }
            throw new AssertionError("Control not found: " + prefix + " in " + field("mode"));
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
    private static boolean mode(String value) throws Exception { return field("mode").toString().equals(value); }
    private static MasteryProgress progress() throws Exception { return (MasteryProgress) field("progress"); }
    private static MasterySession.Review review() throws Exception { return (MasterySession.Review) field("review"); }
    private static void importFile(Path file) throws Exception {
        Method m = Overlay.class.getDeclaredMethod("importFile", java.io.File.class); m.setAccessible(true); m.invoke(ui, file.toFile()); idle();
    }
    private static void remember() { click(960, 335); click(1180, 335); }
    static void use(Overlay overlay) {
        ui = overlay; down = tapped = false; backPressed = false;
        Gdx.input = proxy(Input.class, (p, m, a) -> {
            if (m.getName().equals("isButtonPressed")) return down;
            if (m.getName().equals("isTouched")) return down && !leftOnly;
            if (m.getName().equals("justTouched")) return tapped;
            if (m.getName().equals("getX")) return x;
            if (m.getName().equals("getY")) return y;
            if (m.getName().equals("isKeyJustPressed")) return backPressed;
            return value(m.getReturnType());
        });
        idle();
    }
    static void back() { backPressed = true; idle(); backPressed = false; }

    public static int run() throws Exception {
        GdxNativesLoader.load();
        Gdx.gl = Gdx.gl20 = proxy(GL20.class, (p, m, a) -> {
            if (m.getName().equals("glGenTexture")) return 1;
            return value(m.getReturnType());
        });
        Gdx.app = proxy(Application.class, (p, m, a) -> {
            if (m.getName().equals("getType")) return Application.ApplicationType.Desktop;
            return value(m.getReturnType());
        });
        Gdx.graphics = proxy(Graphics.class, (p, m, a) -> {
            if (m.getName().equals("getWidth")) return graphicsWidth;
            if (m.getName().equals("getHeight")) return graphicsHeight;
            return value(m.getReturnType());
        });
        Gdx.input = proxy(Input.class, (p, m, a) -> {
            if (m.getName().equals("isButtonPressed")) return down;
            if (m.getName().equals("isTouched")) return down && !leftOnly;
            if (m.getName().equals("justTouched")) return tapped;
            if (m.getName().equals("getX")) return x;
            if (m.getName().equals("getY")) return y;
            if (m.getName().equals("isKeyJustPressed")) return backPressed;
            return value(m.getReturnType());
        });
        Path dir = Files.createTempDirectory("vocabularyspire-ui-");
        String oldPickerRequest = System.getProperty("amethyst.in_game_file_picker_request");
        String oldPickerResult = System.getProperty("amethyst.in_game_file_picker_result");
        System.clearProperty("amethyst.in_game_file_picker_request");
        System.clearProperty("amethyst.in_game_file_picker_result");
        try {
            Storage storage = new Storage(dir.toFile());
            List<Word> words = WordLists.parse("a,甲\nb,乙\nc,丙\n");
            storage.install(words); ui = new Overlay(storage, words);
            check(!tick(false, 0, 0), "unopened overlay permits game updates");
            check(tick(true, 50, 50), "HUD press is consumed before the game receives it");
            check(tick(false, 50, 50) && mode("SETTINGS"), "HUD release opens paused settings");
            idle();
            clickLabel("出牌查词：");
            check(!storage.cards && storage.rooms, "card and room switches are independent");
            clickLabel("选择词表文件（系统）");
            check(mode("MESSAGE"), "missing Android bridge offers a message instead of an empty storage browser");
            check(((MasterySession) field("session")).course.totalWords == 3, "missing picker leaves existing course unchanged");
            click(960, 275);
            clickLabel("词表管理 / 章节与进度");
            check(mode("PARTS"), "word-list manager opens"); click(960, 775);
            check(mode("CHAPTERS"), "chapter progress screen opens");
            click(960, 775);
            check(mode("WORDS"), "per-word progress screen opens");
            click(960, 285); click(960, 305); click(960, 305);
            check(mode("SETTINGS"), "progress navigation returns to settings");
            clickLabel("返回游戏");
            check(mode("HIDDEN"), "settings closes");
            check(!tick(false, 0, 0), "game resumes on next frame");
            ui.enqueue("card 1"); ui.enqueue("card 2");
            String firstKey = review().key, firstEnglish = review().word.english;
            check(mode("QUIZ"), "first event opens a random word");
            check(tick(false, 0, 0), "quiz pauses game update");
            click(960, 335);
            check((Boolean) field("revealed") && progress().get(firstKey).streak == 0, "reveal does not grade the word");
            click(1180, 335);
            check(mode("QUIZ") && !review().word.english.equals(firstEnglish) && progress().get(firstKey).streak == 1,
                    "remembered grades exactly once and shows another queued word");
            check(storage.loadProgress().get(firstKey).streak == 1, "remembered choice is saved immediately");
            String secondEnglish = review().word.english, secondKey = review().key;
            clickLabel("本局暂停查词");
            check(mode("HIDDEN") && ui.suspended, "pause button releases game and clears events");
            ui.enqueue("ignored while paused");
            check(mode("HIDDEN"), "suspension suppresses future automatic reviews");
            ui.suspended = false; ui.enqueue("resume"); idle();
            check(((Word) field("current")).english.equals(secondEnglish), "unfinished review resumes without grading or skipping");
            click(960, 335);
            check(tick(true, 1180, 335), "remembered press remains paused");
            check(tick(false, 1180, 335), "remembered release cannot click through into game");
            check(!tick(false, 0, 0) && mode("HIDDEN"), "empty review queue releases next frame");
            check(progress().get(secondKey).streak == 1, "closing choice is recorded once");
            ui.enqueue("held touch");
            tick(true, 960, 335); tick(false, 960, 335);
            check(!(Boolean) field("revealed"), "opening touch cannot reveal a quiz accidentally");
            idle(); click(960, 335);
            String failedKey = review().key;
            int beforeForgotten = progress().get(failedKey).forgotten;
            Path saved = dir.resolve("progress.properties");
            Path backup = dir.resolve("backup.properties");
            Files.move(saved, backup);
            Files.createDirectory(saved); Files.write(saved.resolve("keep"), new byte[] {1});
            click(740, 335);
            check(mode("MESSAGE") && progress().get(failedKey).forgotten == beforeForgotten, "failed save rolls back grading instead of silently losing progress");
            Files.delete(saved.resolve("keep")); Files.delete(saved); Files.move(backup, saved);
            click(960, 275);
            check(mode("QUIZ") && (Boolean) field("revealed"), "failed save can retry the same revealed word");
            click(740, 335);
            check(mode("HIDDEN") && progress().get(failedKey).streak == 0 && progress().get(failedKey).forgotten == beforeForgotten + 1, "forgotten choice resets streak and saves once");

            Path book = dir.resolve("chapters.zip");
            // Isolate the following single-book boundary scenarios from the
            // three-word input fixture above; real imports now append parts.
            Method replace = Overlay.class.getDeclaredMethod("applyCourse", Course.class); replace.setAccessible(true);
            replace.invoke(ui, Course.fromParts(Collections.<CoursePart>emptyList(), null));
            try (java.util.zip.ZipOutputStream zip = new java.util.zip.ZipOutputStream(Files.newOutputStream(book))) {
                zip.putNextEntry(new java.util.zip.ZipEntry("01.csv")); zip.write("one,一\n".getBytes(java.nio.charset.StandardCharsets.UTF_8)); zip.closeEntry();
                zip.putNextEntry(new java.util.zip.ZipEntry("02.csv")); zip.write("two,二\n".getBytes(java.nio.charset.StandardCharsets.UTF_8)); zip.closeEntry();
            }
            importFile(book); check(mode("MESSAGE"), "chapter ZIP imported from game flow"); click(960, 275);
            clickLabel("返回游戏");
            for (int i = 0; i < 2; i++) { ui.enqueue("learn first"); idle(); remember(); }
            ui.enqueue("finish first"); ui.enqueue("pending second chapter"); idle(); remember();
            MasterySession boundary = (MasterySession) field("session");
            check(mode("MESSAGE") && boundary.chapterIndex() == 1, "completed chapter announces automatic advancement: mode=" + field("mode")
                    + ", chapter=" + boundary.chapterIndex() + ", first streak=" + progress().get(boundary.course.chapters.get(0).wordKey(0)).streak + ", message=" + field("message"));
            click(960, 275);
            check(mode("QUIZ") && review().chapterIndex == 1, "queued card event continues into next chapter after announcement");
            remember();
            for (int i = 0; i < 2; i++) { ui.enqueue("learn second"); idle(); remember(); }
            check(mode("MESSAGE") && ((MasterySession) field("session")).finished(), "all mastered book shows completion");
            click(960, 275); ui.enqueue("after completion");
            check(mode("HIDDEN") && !tick(false, 0, 0), "finished book stops automatic quizzes and releases game");
            MasterySession reloaded = new MasterySession(storage.loadCourse(), storage.loadProgress(), new Random(3));
            check(reloaded.finished(), "UI grades persist full book completion across restarts");
            importFile(book); click(960, 275);
            check(((MasterySession) field("session")).finished(), "reimport same book preserves learned words");
            clickLabel("词表管理 / 章节与进度"); click(960, 775); click(1340, 225);
            check(mode("RESET"), "relearning asks before clearing current course streaks");
            click(1180, 300); click(960, 275);
            MasterySession reset = (MasterySession) field("session");
            check(!reset.finished() && reset.chapterIndex() == 0, "relearn returns to first chapter");
            String resetKey = reset.course.chapters.get(0).wordKey(0);
            check(progress().get(resetKey).streak == 0 && progress().get(resetKey).remembered == 3, "relearn keeps lifetime totals");

            click(960, 305); click(960, 305); clickLabel("词表管理"); clickLabel("添加内置165词");
            MasterySession builtin = (MasterySession) field("session");
            check(mode("MESSAGE") && builtin.course.totalWords == 167 && builtin.course.chapters.size() == 10 && builtin.course.parts.size() == 2, "one built-in button appends all eight chapters without replacing the previous part");
            String builtinKey = builtin.course.parts.get(1).chapters.get(0).wordKey(0);
            for (int i = 0; i < 3; i++) progress().answer(builtinKey, true);
            storage.saveProgress(progress());
            click(960, 275); clickLabel("添加内置165词");
            check(progress().get(builtinKey).streak == 3, "reloading built-in course preserves learned words");
            click(960, 275);

            Path request = dir.resolve(".in_game_file_picker_request"), result = dir.resolve(".in_game_file_picker_result");
            Path selected = dir.resolve(".in_game_file_picker_selection");
            System.setProperty("amethyst.in_game_file_picker_request", request.toString());
            System.setProperty("amethyst.in_game_file_picker_result", result.toString());
            ui = new Overlay(storage, storage.loadCourse());
            idle(); click(50, 50); clickLabel("选择词表文件（系统）");
            check(mode("PICKER") && Files.isRegularFile(request), "system button sends native picker request and pauses game");
            String requestId = Files.readAllLines(request, java.nio.charset.StandardCharsets.UTF_8).get(0);
            Files.write(result, (requestId + "\nCANCEL\n\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            Thread.sleep(120); idle();
            check(mode("SETTINGS") && ((MasterySession) field("session")).course.totalWords == 167, "system cancellation restores settings without replacing vocabulary");
            clickLabel("选择词表文件（系统）");
            check(mode("PICKER"), "native picker can reopen after cancellation");
            requestId = Files.readAllLines(request, java.nio.charset.StandardCharsets.UTF_8).get(0);
            Files.copy(book, selected, StandardCopyOption.REPLACE_EXISTING);
            Files.write(result, (requestId + "\nOK\n" + selected.toAbsolutePath() + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            Thread.sleep(120); idle();
            check(mode("MESSAGE") && ((MasterySession) field("session")).course.totalWords == 167 && ((MasterySession) field("session")).course.parts.size() == 2,
                    "native picker recognizes the already imported extensionless ZIP without replacing or duplicating parts");
            check(storage.loadProgress().get(builtinKey).streak == 3, "switching native imports retains previous course records");

            click(960, 275); clickLabel("词表管理"); clickLabel("添加内置165词"); click(960, 275); back(); clickLabel("返回游戏");
            for (int target : new int[] {5, 10, 15}) {
                storage.roomBaseQuestions = target; ui.enterRoom(); idle();
                check(mode("ROOM_CHOICE") && tick(false, 0, 0), "new room always starts with a paused challenge choice");
                backPressed = true; idle(); backPressed = false;
                check(mode("ROOM_CHOICE"), "room challenge choice cannot be skipped with back");
                clickLabel("开始 ");
                RoomChallenge challenge = (RoomChallenge) field("roomChallenge");
                check(mode("QUIZ") && challenge.target() == target && challenge.answered() == 0, "chosen room batch starts at requested size");
                backPressed = true; idle(); backPressed = false;
                check(mode("QUIZ"), "back cannot abandon a running room batch");
                ui.enqueue("late card callback");
                check(((ReviewQueue) field("queue")).size() == 0, "card callbacks do not add extra words to a room batch");
                for (int i = 0; i < target; i++) {
                    check(mode("QUIZ") && challenge.answered() == i, "room challenge advances once per saved choice");
                    remember();
                }
                check(mode("MESSAGE") && challenge.finished(), "room batch completes at its exact target");
                click(960, 275);
                check(mode("HIDDEN") && !tick(false, 0, 0), "room interaction resumes after finishing the batch");
            }
            Course completedCourse = ((MasterySession) field("session")).course;
            for (Chapter chapter : completedCourse.chapters) for (int w = 0; w < chapter.words.size(); w++)
                for (int n = progress().get(chapter.wordKey(w)).streak; n < 3; n++) progress().answer(chapter.wordKey(w), true);
            storage.saveProgress(progress());
            ui = new Overlay(storage, completedCourse);
            storage.roomBaseQuestions = 5; ui.enterRoom(); idle(); clickLabel("开始 ");
            check(mode("QUIZ") && ((MasterySession) field("session")).finished(), "all-mastered book still supports room review challenges");
            String forgottenKnown = review().key;
            click(960, 335); click(740, 335);
            check(progress().get(forgottenKnown).streak == 0 && !((MasterySession) field("session")).finished(), "forgetting a known review returns it to learning");
            for (int i = 0; i < 4; i++) remember();
            check(mode("MESSAGE") && ((RoomChallenge) field("roomChallenge")).finished(), "review batch still completes after a known word is forgotten");
            click(960, 275);
        } finally {
            if (oldPickerRequest == null) System.clearProperty("amethyst.in_game_file_picker_request");
            else System.setProperty("amethyst.in_game_file_picker_request", oldPickerRequest);
            if (oldPickerResult == null) System.clearProperty("amethyst.in_game_file_picker_result");
            else System.setProperty("amethyst.in_game_file_picker_result", oldPickerResult);
            try (java.util.stream.Stream<Path> paths = Files.walk(dir)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> { try { Files.delete(path); } catch (IOException e) { throw new RuntimeException(e); } });
            }
        }
        System.out.println("PASS: " + checks + " input integration checks (mock GL/input; no phone runtime)");
        return checks;
    }
}
