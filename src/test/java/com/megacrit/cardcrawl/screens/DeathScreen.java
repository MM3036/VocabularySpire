package com.megacrit.cardcrawl.screens;
public class DeathScreen {
 public static int constructed;
 public DeathScreen(com.megacrit.cardcrawl.monsters.MonsterGroup monsters) {
  constructed++;
  com.megacrit.cardcrawl.dungeons.AbstractDungeon.screen=com.megacrit.cardcrawl.dungeons.AbstractDungeon.CurrentScreen.DEATH;
 }
}
