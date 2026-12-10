package com.megacrit.cardcrawl.powers;
/** Constructor/queue fixture only; native end-of-turn behaviour belongs to the game. */
public class RegenPower {
    public Object owner; public int amount;
    public RegenPower(Object owner, int amount) { this.owner = owner; this.amount = amount; }
}
