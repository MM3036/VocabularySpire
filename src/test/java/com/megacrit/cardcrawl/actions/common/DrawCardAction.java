package com.megacrit.cardcrawl.actions.common;
public class DrawCardAction extends com.megacrit.cardcrawl.actions.AbstractGameAction {
 public Object target; public int amount;
 public DrawCardAction(Object target, int amount) { this.target=target; this.amount=amount; }
}
