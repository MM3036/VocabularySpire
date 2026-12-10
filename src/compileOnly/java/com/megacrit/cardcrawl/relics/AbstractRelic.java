package com.megacrit.cardcrawl.relics;
/** Compile-only API signature; never included in the deliverable jar. */
public abstract class AbstractRelic {
    public int counter = -1;
    public String relicId;
    public com.badlogic.gdx.graphics.Texture img, outlineImg, largeImg;
    public String imgUrl;
    public enum RelicTier { SPECIAL }
    public enum LandingSound { CLINK }
    public AbstractRelic(String id, String image, RelicTier tier, LandingSound sound) {}
    public abstract String getUpdatedDescription();
    public abstract AbstractRelic makeCopy();
    public void atTurnStart() {}
    public void atBattleStart() {}
    public void addCampfireOption(java.util.ArrayList<com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption> options) {}
}
