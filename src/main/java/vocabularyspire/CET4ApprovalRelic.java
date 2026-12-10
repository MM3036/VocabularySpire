package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;

public final class CET4ApprovalRelic extends VocabularyRelic {
    public static final String ID = "VocabularySpire:CET4Approval";
    public CET4ApprovalRelic() {
        super(ID);
    }
    @Override public String getUpdatedDescription() {
        return LearningRelics.description(1);
    }
    @Override public AbstractRelic makeCopy() { return new CET4ApprovalRelic(); }
}
