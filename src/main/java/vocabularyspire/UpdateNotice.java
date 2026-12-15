package vocabularyspire;

/** The release notes shown the first time an active run is entered after an update. */
final class UpdateNotice {
    static final String VERSION = "0.16.39";
    static final String CONTENT = "0.16.38–0.16.39 更新内容\n\n"
        + "• 新局逐词继承历史学习状态；答错时只把该词重新加入学习，不连带重学同章节其他旧词。\n"
        + "• 新增「星眸」遗物，自动说明本局错词压力和本幕敌方增益。\n"
        + "• 导入词表后，新章节可立即加入当前对局，供后续题目使用。\n"
        + "• 修复学习惩罚降低最大生命后，原生遗物或事件增加上限时的计算；修正补丁目标，避免启动时报错。\n"
        + "• 修复袖剑题量：解锁后仍可调整基础题量；袖剑固定增加 5 题，总题量最低为 6。\n\n"
        + "界面与资源\n"
        + "• 随包加入 Roboto、Lato、Lora 三种英文题面字体及许可文件。\n"
        + "• 「游玩方式一览」支持滚轮、拖动和触屏滑动；可缩成可拖动的悬浮按钮，需要时再次打开。\n"
        + "• 调整生命奖惩与四级考试设置页的尺寸和排布，统一教学正文的字号与行距，并修正部分字体预览、鼠标输入和暗夜主题显示问题。";

    private UpdateNotice() { }

    static boolean shouldShow(Storage storage) {
        return storage != null && !VERSION.equals(storage.updateNoticeVersion);
    }

    static void acknowledge(Storage storage) {
        if (storage == null) return;
        storage.updateNoticeVersion = VERSION;
        storage.save();
    }
}
