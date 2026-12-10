package com.megacrit.cardcrawl.powers;
/** AbstractCreature-like target: both native player and enemy fixtures are allowed. */
public final class MetallicizePower {
    public final Object owner; public final int amount;
    public MetallicizePower(Object owner,int amount){this.owner=owner;this.amount=amount;}
}
