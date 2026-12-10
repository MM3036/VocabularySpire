package vocabularyspire;

import basemod.abstracts.AbstractCardModifier;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.DamageInfo;
import com.megacrit.cardcrawl.monsters.AbstractMonster;

/** Simple serializable fields allow BaseMod to persist this on the master-deck card. */
public final class ExamCardModifier extends AbstractCardModifier {
    public static final String ID = "VocabularySpire:ExamStats";
    public String cardToken;
    public int damageDelta, blockDelta, successes;
    public ExamCardModifier() {}
    @Override public String identifier(AbstractCard card) { return ID; }
    @Override public float modifyBaseDamage(float damage, DamageInfo.DamageType type, AbstractCard card, AbstractMonster target) {
        return damageDelta == 0 ? damage : Math.max(0, damage + damageDelta);
    }
    @Override public float modifyBaseBlock(float block, AbstractCard card) { return blockDelta == 0 ? block : Math.max(0, block + blockDelta); }
    @Override public String modifyDescription(String raw, AbstractCard card) {
        if (damageDelta == 0 && blockDelta == 0) return raw;
        return raw + " NL 四级考试：" + (damageDelta != 0 ? "伤害" + signed(damageDelta) + " " : "")
                + (blockDelta != 0 ? "格挡" + signed(blockDelta) : "");
    }
    @Override public AbstractCardModifier makeCopy() {
        ExamCardModifier copy = new ExamCardModifier(); copy.cardToken = cardToken;
        copy.successes = successes; copy.damageDelta = damageDelta; copy.blockDelta = blockDelta; return copy;
    }
    private static String signed(int n) { return n > 0 ? "+" + n : Integer.toString(n); }
}
