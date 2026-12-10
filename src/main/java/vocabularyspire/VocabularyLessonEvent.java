package vocabularyspire;

import com.megacrit.cardcrawl.events.AbstractImageEvent;

/** A normal BaseMod event: selected only through the game's question-mark event pool. */
public final class VocabularyLessonEvent extends AbstractImageEvent {
    public static final String ID = "VocabularySpire:CrazyLesson";
    public static final String INTRO = "这节课最疯狂的时刻来临了同学们，把背打直了，深呼一口气，同学们开始了";
    private boolean leaveReady, resume;
    public VocabularyLessonEvent() {
        super("我是谁？", INTRO + " NL NL 我是谁？", "vocabularyspire/images/lesson.jpg");
        imageEventText.setDialogOption("爷爷");
        imageEventText.setDialogOption("女神");
        VocabularySpire.attachLesson(this);
    }
    @Override protected void buttonEffect(int index) {
        if (leaveReady) { openMap(); return; }
        if (resume) { VocabularySpire.resumeLesson(this); return; }
        if (index == 0 || index == 1) VocabularySpire.beginLesson(this, index == 0 ? LessonRelic.SPA : LessonRelic.GUIDE);
    }
    public void showPending() {
        resume = true; imageEventText.updateBodyText("考试尚未结束。");
        imageEventText.clearAllDialogs(); imageEventText.setDialogOption("继续考试");
    }
    public void showComplete(String body) {
        leaveReady = true; resume = false; imageEventText.updateBodyText(body.replace("\n", " NL "));
        imageEventText.clearAllDialogs(); imageEventText.setDialogOption("离开");
    }
}
