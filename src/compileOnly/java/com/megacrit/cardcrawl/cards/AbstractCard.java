package com.megacrit.cardcrawl.cards;
/** Compile-only method parameter signature. Never packaged in the mod jar. */
public abstract class AbstractCard {
    public boolean upgraded;
    public int baseDamage, baseBlock;
    public String name, cardID, rawDescription;
    public java.util.UUID uuid;
    public void initializeDescription() {}
    public void applyPowers() {}
}
