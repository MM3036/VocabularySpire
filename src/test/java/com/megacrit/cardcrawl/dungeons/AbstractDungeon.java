package com.megacrit.cardcrawl.dungeons;
public final class AbstractDungeon {
    public static Object player, node, room;
    public static java.util.ArrayList<java.util.ArrayList<Object>> map = new java.util.ArrayList<java.util.ArrayList<Object>>();
    public static Object deathScreen, victoryScreen;
    public static boolean isScreenUp;
    public enum CurrentScreen { NONE, MAP, GRID, DEATH, VICTORY }
    public static CurrentScreen screen=CurrentScreen.NONE;
    public static com.megacrit.cardcrawl.actions.GameActionManager actionManager=new com.megacrit.cardcrawl.actions.GameActionManager();
    public static com.megacrit.cardcrawl.monsters.MonsterGroup monsters=new com.megacrit.cardcrawl.monsters.MonsterGroup();
    public static com.megacrit.cardcrawl.monsters.MonsterGroup getMonsters() {return monsters;}
    public static int actNum = 1, floorNum = 1;
    public static String lastCombatMetricKey = "JawWorm";
    public static Object getCurrMapNode() { return node; }
    public static Object getCurrRoom() { return room; }
}
