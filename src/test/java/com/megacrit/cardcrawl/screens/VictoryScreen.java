package com.megacrit.cardcrawl.screens;
public class VictoryScreen {
 public static int constructed;
 public VictoryScreen(com.megacrit.cardcrawl.monsters.MonsterGroup monsters) {
  constructed++;
  com.megacrit.cardcrawl.dungeons.AbstractDungeon.screen=com.megacrit.cardcrawl.dungeons.AbstractDungeon.CurrentScreen.VICTORY;
 }
}
