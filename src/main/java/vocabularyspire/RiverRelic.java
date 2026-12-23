package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;

public final class RiverRelic extends VocabularyRelic {
    public static final String ID = "VocabularySpire:ReverseRiver";
    public RiverRelic() { super(ID); counter = 1; }
    @Override public String getUpdatedDescription() {
        return "完整掌握 #b13 章后获得，每局仅获得一次。初始 #b1 充能，最多 #b3 。 NL 每场战前抽查 #b10 个已掌握词。全对充能 #b+1 ，错1至3词充能不变，错4词及以上充能 #r-1 。低于0时失去本遗物。 NL 开战时，每点剩余充能给予 #b1 点 #y敏捷 。抽查记学习结果，但无生命奖惩。";
    }
    @Override public AbstractRelic makeCopy() { return new RiverRelic(); }
}
