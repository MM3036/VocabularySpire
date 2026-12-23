package vocabularyspire;

/** The release notes shown the first time an active run is entered after an update. */
final class UpdateNotice {
    static final String VERSION = "0.16.41";
    static final String CONTENT = "• 原版模式：开局前在学习设置选择，保留进房挑战、出牌查词和词表工具，答题只记录进度与错词，游戏按原版规则结算。\n"
        + "• 小骨龙：同一词本局第5次答错自动收录，学习设置可查看跨局收藏、删除或导出。\n"
        + "• 私人仓库：词表详情可复制或移入仓库，支持重命名、删除、重新导入和导出；局内可排序或删除词表。\n"
        + "• 获得遗物的提示：首次获得模组遗物时，屏幕上方短暂显示遗物名称。\n"
        + "• 急速刷词跨局继续检测，本局奖励仅计算本局学习成果。\n"
        + "• 元境选牌立即加入主牌组并保存，返回原火堆；调整背景及卡牌布局。\n"
        + "• 功能引导新增各幕敌方基础增益、第四幕出牌限制及错词总结说明，完善错词压力规则。\n"
        + "• 已删除或归档词表产生的本局错词仍可总结。";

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
