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
        check(UpdateNotice.CONTENT.contains("重新加入学习") && UpdateNotice.CONTENT.contains("星眸")
            && UpdateNotice.CONTENT.contains("加入当前对局") && UpdateNotice.CONTENT.contains("最低为 6")
            && UpdateNotice.CONTENT.contains("Roboto、Lato、Lora")
            && UpdateNotice.CONTENT.contains("暗夜主题显示问题"), "release notice covers the confirmed 0.16.38 and 0.16.39 changes");
        StarEyeRelic relic = new StarEyeRelic();
        check(StarEyeRelic.ID.equals(relic.relicId), "Star Eye relic is registered with its stable id");
        check(relic.getUpdatedDescription().contains("当前错词压力合计") && relic.getUpdatedDescription().contains("本幕敌方增益"),
            "Star Eye describes both recorded values before a run is active");
        check(GuideContent025.TITLES[GuideContent025.TITLES.length - 1].equals("游玩方式一览"), "teaching entry is present");
        System.out.println("PASS TRIGGER NOTICE: " + checks + " persistent notice and Star Eye checks");
    }
}
