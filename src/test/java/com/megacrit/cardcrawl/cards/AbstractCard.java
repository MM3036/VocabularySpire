package com.megacrit.cardcrawl.cards;
/** Empty signature fixture only, never included in mod jar. */
public class AbstractCard {
    public int baseDamage = -1, baseBlock = -1;
    public String cantUseMessage;
    public String name = "测试牌", cardID = "fixture", rawDescription = "";
    public java.util.UUID uuid = java.util.UUID.randomUUID();
    public void initializeDescription() {}
    public void applyPowers() {}
    public boolean upgraded;
    public int timesUpgraded;
    public void upgrade() { upgraded = true; timesUpgraded++; }
    static {
        if (!Boolean.getBoolean("vocabularyspire.test.gameReady"))
            throw new IllegalStateException("AbstractCard initialized before game readiness");
        System.setProperty("vocabularyspire.test.cardInitialized", "true");
    }
}
