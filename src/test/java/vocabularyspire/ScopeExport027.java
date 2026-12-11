package vocabularyspire;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import java.io.File;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import static vocabularyspire.Regression022.check;
import static vocabularyspire.Regression022.field;

public final class ScopeExport027 {
    private static void workflow(boolean phone) throws Exception {
        int width = phone ? 1280 : 1920;
        int height = phone ? 720 : 1080;
        Class<?> settings = Class.forName("com.megacrit.cardcrawl.core.Settings");
        settings.getField("WIDTH").setInt(null, width);
        settings.getField("HEIGHT").setInt(null, height);
        Gdx.app = Regression022.proxy(Application.class, (p, m, a) -> m.getName().equals("getType")
            ? (phone ? Application.ApplicationType.Android : Application.ApplicationType.Desktop) : Regression022.defaultValue(m.getReturnType()));
        Gdx.graphics = Regression022.proxy(Graphics.class, (p, m, a) -> m.getName().equals("getWidth") ? width
            : m.getName().equals("getHeight") ? height : Regression022.defaultValue(m.getReturnType()));
        Revival024.InputState input = new Revival024.InputState(phone);
        Gdx.input = Regression022.proxy(Input.class, input);

        Course first = JourneyTests.course(20, 2);
        Course other = Regression022.course(145);
        Course removed = Course.single("移除", WordLists.parse("removed,已删除"));
        Course added = Course.single("新增", WordLists.parse("new,新内容"));
        Course previous = first.append(other, "第二词表").append(removed, "待删除");
        Course catalog = previous.remove(2).append(added, "新词表");
        CoursePart second = catalog.parts.get(1);
        Set<String> last = ids(previous);
        last.remove(second.chapters.get(7).id);
        Storage storage = new Storage(Files.createTempDirectory("vocab027-").toFile());
        storage.installCourse(catalog);
        storage.saveRunSelection(previous, last);
        MasteryProgress progress = storage.loadProgress();
        JourneyTests.master(progress, first, 20);
        JourneyTests.master(progress, catalog.selected(second.chapters.stream().map(c -> c.id).collect(Collectors.toSet())), 5);
        String partial = second.chapters.get(5).wordKey(0);
        progress.answer(partial, true);
        storage.saveProgress(progress);

        Overlay ui = new Overlay(storage, catalog, null, true);
        JourneyRunSave run = new JourneyRunSave();
        JourneyController journey = new JourneyController(ui, run, new JourneyTests.Game(), new Random(4), true);
        try {
            ui.newRun();
            Set<?> selections = (Set<?>) field(ui, "selectedScope");
            check(selections.size() == 28 && !selections.contains(previous.parts.get(2).chapters.get(0).id), "new chapters are selected and deleted chapters disappear");
            check(selections.contains(catalog.parts.get(2).chapters.get(0).id) && !selections.contains(second.chapters.get(7).id), "last selection and added book");
            Revival024.click(ui, input, "整组取消");
            check(!selections.contains(first.chapters.get(0).id), "whole book toggle");
            Revival024.click(ui, input, "第二词表");
            check(label(ui, "[已选] 第 1 章").contains("已完成 20/20"), "completed chapter visible");
            Revival024.click(ui, input, "下一页");
            check(label(ui, "[已选] 第 6 章").contains("进行中 0/20"), "partial chapter visible with zero mastered words");
            check(label(ui, "[已选] 第 7 章").contains("未开始 0/20"), "untouched chapter visible");
            Revival024.click(ui, input, "[已选] 第 7 章");
            Revival024.click(ui, input, "返回词表");
            Revival024.click(ui, input, "确认 7 章并开始");
            check(!ui.selectingScope() && journey.error() == null && run.state().scopeReady, "new scope commits");
            check(ui.progress().get(partial).streak == 1 && ui.progress().mastered(first.chapters.get(0).wordKey(0)), "partially learned and excluded progress retained");
            check(new Storage(storage.directory).loadRunSelection(catalog).equals(run.state().selectedChapters), "same scope restored after reload");

            ui.progress().answer(partial, false);
            storage.saveProgress(ui.progress());
            check(journey.afterGrade(), "live grade stays playable");
            Regression022.call(ui, "change", new Class<?>[]{Overlay.Mode.class}, Overlay.Mode.TRANSFER);
            Revival024.click(ui, input, "导出词表与学习报告");
            Revival024.click(ui, input, "导出本局报告");
            File report = (File) field(ui, "exportedFile");
            check(report.isFile() && !journey.terminal() && !run.state().reportAnswered, "manual report exports without ending run or resolving death prompt");
            check(new String(Files.readAllBytes(report.toPath()), "UTF-8").contains(",1\r\n"), "manual report contains the run's error count");
            check(CourseIO.read(report).totalWords == ui.course().totalWords, "manual report imports with current scope only");
            Revival024.click(ui, input, "返回导出菜单");
            Revival024.click(ui, input, "导出词表");
            Revival024.click(ui, input, "[未选] 第二词表");
            Revival024.click(ui, input, "[未选] 新词表");
            Revival024.click(ui, input, "导出所选 2 份");
            List<?> files = (List<?>) field(ui, "exportedWordbooks");
            check(files.size() == 2 && field(ui, "mode") == Overlay.Mode.EXPORTED_BOOKS, "two choices generate two files");
            WordbookExport multi = (WordbookExport) files.get(0);
            WordbookExport single = (WordbookExport) files.get(1);
            check(multi.file.getName().endsWith(".zip") && single.file.getName().endsWith(".csv"), "multichapter ZIP and single chapter CSV");
            Course imported = CourseIO.read(multi.file);
            check(imported.chapters.size() == second.chapters.size() && imported.totalWords == second.totalWords, "ZIP retains every chapter, including excluded chapters");
            for (int i = 0; i < imported.chapters.size(); i++) {
                check(WordLists.serialize(imported.chapters.get(i).words).equals(WordLists.serialize(second.chapters.get(i).words)), "full chapter roundtrip in original order");
            }
            check(CourseIO.read(single.file).totalWords == 1, "single CSV roundtrip");
            journey.endRun("最终失败");
            check(field(ui, "mode") == Overlay.Mode.REPORT, "death still offers a report after manual export");
        } finally {
            ui.pronunciation.close();
        }
    }

    private static Set<String> ids(Course course) {
        return course.chapters.stream().map(chapter -> chapter.id).collect(Collectors.toCollection(HashSet::new));
    }

    private static String label(Overlay ui, String prefix) throws Exception {
        return (String) field(Revival024.button(ui, prefix), "label");
    }

    public static void main(String[] args) throws Exception {
        Regression022.init();
        workflow(false);
        workflow(true);
        MasteryProgress progress = new MasteryProgress();
        progress.reviewMode(true);
        Course course = JourneyTests.course(4, 2);
        for (Chapter chapter : course.chapters) {
            for (int i = 0; i < chapter.words.size(); i++) progress.answer(chapter.wordKey(i), chapter != course.chapters.get(0) || i != 0);
        }
        check(progress.completedCount(course.chapters.get(0)) == 2 && !ChapterMilestones.completed(course, progress, 4), "rapid screening a wrong answer cannot unlock revival");
        System.out.println("PASS SCOPE/EXPORT 027: desktop and Android input, history and resume, live report and death prompt, complete multibook import roundtrip");
    }
}
