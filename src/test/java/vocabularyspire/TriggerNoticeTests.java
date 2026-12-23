package vocabularyspire;

import java.nio.file.Files;

/** Regression checks for persistent first-trigger notices and the Star Eye relic. */
public final class TriggerNoticeTests {
    private static int checks;
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); checks++; }

    public static void main(String[] args) throws Exception {
        Regression022.init();
        Storage storage = new Storage(Files.createTempDirectory("vocab029-notice-").toFile());
        check(!storage.firstCET4NoticeSeen && !storage.firstActNoticeSeen && !storage.firstPressureNoticeSeen && !storage.firstRevivalNoticeSeen,
            "first-trigger flags default to unseen");
        storage.firstCET4NoticeSeen = storage.firstActNoticeSeen = storage.firstPressureNoticeSeen = storage.firstRevivalNoticeSeen = true;
        storage.save();
        Storage reloaded = new Storage(storage.directory);
        check(reloaded.firstCET4NoticeSeen && reloaded.firstActNoticeSeen && reloaded.firstPressureNoticeSeen && reloaded.firstRevivalNoticeSeen,
            "first-trigger flags persist");
        check(UpdateNotice.shouldShow(reloaded), "a fresh installation has not acknowledged the current release notice");
        UpdateNotice.acknowledge(reloaded);
        check(!UpdateNotice.shouldShow(new Storage(storage.directory)), "acknowledging the current notice persists across restart");
        String firstPage = UpdateNotice.CONTENT;
        check(firstPage.contains("原版模式") && firstPage.contains("小骨龙") && firstPage.contains("第5次")
            && firstPage.contains("私人仓库") && firstPage.contains("获得遗物的提示"),
            "first entry page introduces all four new features together");
        check(UpdateNotice.CONTENT.contains("跨局继续") && UpdateNotice.CONTENT.contains("元境")
            && UpdateNotice.CONTENT.contains("第四幕出牌限制"), "release notice covers 0.16.40 changes");
        storage.updateNoticeVersion = "0.16.40";
        Course course = Regression022.course(40);
        storage.installCourse(course);
        Overlay ui = new Overlay(storage, course, null, false);
        try {
            ui.showUpdateNotice();
            Render024.render(ui, "first-update-notice-1920x1080", java.nio.file.Paths.get("build/previews"));
            java.util.List<?> buttons = (java.util.List<?>) Regression022.field(ui, "buttons");
            check(buttons.size() == 1 && "继续".equals(Regression022.field(buttons.get(0), "label")),
                "the full notice is displayed on a single page");
        } finally {
            ui.pronunciation.close();
        }
        StarEyeRelic relic = new StarEyeRelic();
        check(StarEyeRelic.ID.equals(relic.relicId), "Star Eye relic is registered with its stable id");
        check(relic.getUpdatedDescription().contains("当前错词压力合计") && relic.getUpdatedDescription().contains("本幕敌方增益"),
            "Star Eye describes both recorded values before a run is active");
        check(GuideContent025.TITLES[GuideContent025.TITLES.length - 1].equals("游玩方式一览"), "teaching entry is present");
        System.out.println("PASS TRIGGER NOTICE: " + checks + " persistent notice and Star Eye checks");
    }
}
