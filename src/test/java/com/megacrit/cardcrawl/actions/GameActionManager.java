package com.megacrit.cardcrawl.actions;
public class GameActionManager {
 public static java.util.ArrayList<com.megacrit.cardcrawl.cards.AbstractCard> cardsPlayedThisTurn=new java.util.ArrayList<com.megacrit.cardcrawl.cards.AbstractCard>();
 public java.util.ArrayList<AbstractGameAction> queue=new java.util.ArrayList<AbstractGameAction>();
 public void addToBottom(AbstractGameAction action) {queue.add(action);}
}
