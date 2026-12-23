package com.megacrit.cardcrawl.relics;

/** Test fixture only: guards against creating relics before game initialization. */
public abstract class AbstractRelic {
    public static class Hitbox { public float x=300, y=980, width=80, height=80; }
    public final Hitbox hb = new Hitbox();
    public int counter = -1;
    public int flashes;
    public void flash() { flashes++; }
    public void atTurnStart() {}
    public void atBattleStart() {}
    public void addCampfireOption(java.util.ArrayList<com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption> options) {}
    public void onUnequip() {}
    public void onEquip() {}
    public int obtained;
    @SuppressWarnings("unchecked")
    public void instantObtain(com.megacrit.cardcrawl.characters.AbstractPlayer player, int slot, boolean callOnEquip) throws Exception {
        java.util.List<AbstractRelic> relics=(java.util.List<AbstractRelic>)player.getClass().getField("relics").get(player);
        if(slot<relics.size())relics.set(slot,this);else relics.add(this);
        obtained++;
        if(callOnEquip)onEquip();
    }
    static {
        if (!Boolean.getBoolean("vocabularyspire.test.gameReady"))
            throw new IllegalStateException("AbstractRelic initialized before game readiness");
    }
    public enum RelicTier { SPECIAL }
    public enum LandingSound { CLINK }
    public final String relicId;
    public final String name;
    public String description;
    public final java.util.ArrayList<com.megacrit.cardcrawl.helpers.PowerTip> tips = new java.util.ArrayList<>();
    public com.badlogic.gdx.graphics.Texture img, outlineImg, largeImg;
    public String imgUrl;
    public AbstractRelic(String id, String image, RelicTier tier, LandingSound sound) { relicId = id; name = id; description = getUpdatedDescription(); tips.add(new com.megacrit.cardcrawl.helpers.PowerTip(id, description)); }
    public abstract String getUpdatedDescription();
    public abstract AbstractRelic makeCopy();
}
