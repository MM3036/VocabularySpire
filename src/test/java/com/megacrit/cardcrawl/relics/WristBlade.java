package com.megacrit.cardcrawl.relics;
/** Runtime fixture only; never bundled in the release JAR. */
public final class WristBlade extends AbstractRelic {
    public static final String ID = "WristBlade";
    public WristBlade() { super(ID, "wristBlade.png", RelicTier.SPECIAL, LandingSound.CLINK); }
    public String getUpdatedDescription() { return "native WristBlade fixture"; }
    public AbstractRelic makeCopy() { return new WristBlade(); }
}
