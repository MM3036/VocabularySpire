package vocabularyspire;

import com.megacrit.cardcrawl.events.AbstractImageEvent;

/** A normal question-mark event, not a forced room replacement. */
public final class RootTenEvent extends AbstractImageEvent {
    public static final String ID = "VocabularySpire:RootTen";
    public static final String TITLE = "我不要做一滩根号10";
    private boolean finished;
    public RootTenEvent() {
        super(TITLE, "幕布后的身影举起双手。 NL 你不想再做一滩根号10。 NL NL 一本横格单词本落在你面前。封面上写着：学了才知道。", "vocabularyspire/images/root10.jpg");
        imageEventText.setDialogOption("[收下] 获得遗物：单词本（初始0/5充能），获得" + NotebookState.GOLD_REWARD + "压岁钱");
        imageEventText.setDialogOption("[离开] 下次一定");
        VocabularySpire.attachNotebookEvent(this);
    }
    @Override protected void buttonEffect(int index) {
        if (finished) { openMap(); return; }
        if (index == 0) VocabularySpire.takeNotebook(this);
        else if (index == 1) { finished = true; openMap(); }
    }
    void complete(String message) {
        finished = true; imageEventText.updateBodyText(message);
        imageEventText.clearAllDialogs(); imageEventText.setDialogOption("离开");
    }
    void failed() {
        imageEventText.updateBodyText("单词本暂未领取成功，可能是可用空间不足。原有词库与记录保留。 NL 请检查空间后重试。");
        imageEventText.clearAllDialogs(); imageEventText.setDialogOption("重试领取单词本"); imageEventText.setDialogOption("离开");
    }
}
