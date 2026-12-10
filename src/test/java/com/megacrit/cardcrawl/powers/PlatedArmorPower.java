package com.megacrit.cardcrawl.powers;
/** Constructor uses a typed monster fixture, so reflective matching must respect signatures. */
public final class PlatedArmorPower {
    public final com.megacrit.cardcrawl.monsters.MonsterGroup.Monster owner; public final int amount;
    public PlatedArmorPower(com.megacrit.cardcrawl.monsters.MonsterGroup.Monster owner,int amount){this.owner=owner;this.amount=amount;}
}