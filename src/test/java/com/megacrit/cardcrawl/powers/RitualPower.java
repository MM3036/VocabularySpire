package com.megacrit.cardcrawl.powers;
/** Constructor contract only; turn timing is not a native game simulation. */
public final class RitualPower {
    public final Object owner; public final int amount; public final boolean player;
    public RitualPower(Object owner,int amount,boolean player){this.owner=owner;this.amount=amount;this.player=player;}
}
