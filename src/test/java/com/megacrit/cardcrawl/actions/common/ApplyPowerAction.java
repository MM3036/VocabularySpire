package com.megacrit.cardcrawl.actions.common;
public class ApplyPowerAction extends com.megacrit.cardcrawl.actions.AbstractGameAction {
 public Object target, source, power; public int amount;
 public ApplyPowerAction(Object target,Object source,Object power,int amount) {this.target=target;this.source=source;this.power=power;this.amount=amount;}
}
