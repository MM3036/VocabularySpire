package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;

/** The native relic remains the sole visible entry; the pre-update overlay captures LEFT input. */
public final class NotebookRelic extends VocabularyRelic {
    public static final String ID = "VocabularySpire:Notebook";
    public NotebookRelic() { super(ID); counter = 0; }
    @Override public String getUpdatedDescription() {
        return "学了才知道（左键点击）。 NL 消耗 #b1 充能打开单词本，最多 #b5 充能。 NL 背完一组、击败Boss或精英各充能 #b1 ；每赢两场普通战斗充能 #b1 。 NL 跨幕考试后收录最多 #b20 个未通过词，不足留空。 NL 长按词条可仅从本上隐藏，学习记录保留。";
    }
    @Override public AbstractRelic makeCopy() { return new NotebookRelic(); }
}
