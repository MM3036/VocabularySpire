package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;

public final class RealmRelic extends VocabularyRelic {
    public static final String ID = "VocabularySpire:Realm";
    public RealmRelic() { super(ID); }
    @Override public String getUpdatedDescription() { return "战斗开始时获得 #b1 层 #y仪式 。"; }
    @Override public void atBattleStart() { RelicEffects.power(this,"RitualPower",1,true); }
    @Override public AbstractRelic makeCopy() { return new RealmRelic(); }
}