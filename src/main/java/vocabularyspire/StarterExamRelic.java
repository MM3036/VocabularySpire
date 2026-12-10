package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;

public final class StarterExamRelic extends VocabularyRelic {
    public static final String ID = "VocabularySpire:BeforeExam";
    public static final String NAME = "重生回到考试前...";
    public StarterExamRelic() { super(ID); }
    @Override public String getUpdatedDescription() { return LearningRelics.description(0); }
    @Override public AbstractRelic makeCopy() { return new StarterExamRelic(); }
}
