package com.megacrit.cardcrawl.characters;
public class AbstractPlayer {
 public enum PlayerClass { IRONCLAD }
 static {
  if (!Boolean.getBoolean("vocabularyspire.test.gameReady")) throw new IllegalStateException("AbstractPlayer initialized too early");
  System.setProperty("vocabularyspire.test.playerInitialized","true");
 }
 public boolean isDead;
 public int currentHealth=10;
 public void damage(com.megacrit.cardcrawl.cards.DamageInfo info) {
  currentHealth--;
  if (currentHealth<=0) {
   isDead=true;
  }
 }
}
