package com.megacrit.cardcrawl.cards;
/** Empty signature fixture only, never included in mod jar. */
public class AbstractCard {
    public int baseDamage = -1, baseBlock = -1;
    public String cantUseMessage;
    public String name = "测试牌", cardID = "fixture", rawDescription = "";
    public String color = "RED";
    public String rarity = "COMMON", type = "ATTACK";
    public boolean isLocked, isSeen;
    public float transparency, targetTransparency;
    public void unfadeOut() { transparency = targetTransparency = 1; }
    public void render(com.badlogic.gdx.graphics.g2d.SpriteBatch batch) {}
    public com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion portrait;
    public java.util.UUID uuid = java.util.UUID.randomUUID();
    public void initializeDescription() {}
    public void applyPowers() {}
    public boolean upgraded;
    public int timesUpgraded;
    public void upgrade() { upgraded = true; timesUpgraded++; }
    public AbstractCard makeCopy() {
        AbstractCard copy = new AbstractCard();
        copy.name = name; copy.cardID = cardID; copy.color = color; copy.rarity = rarity; copy.type = type;
        return copy;
    }
    static {
        if (!Boolean.getBoolean("vocabularyspire.test.gameReady"))
            throw new IllegalStateException("AbstractCard initialized before game readiness");
        System.setProperty("vocabularyspire.test.cardInitialized", "true");
    }
}
