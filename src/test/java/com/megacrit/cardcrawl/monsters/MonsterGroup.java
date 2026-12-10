package com.megacrit.cardcrawl.monsters;
public class MonsterGroup {
 public java.util.ArrayList<Monster> monsters=new java.util.ArrayList<Monster>();
 public static class Monster {public String id; public String type="NORMAL"; public boolean isDead,isDying,isEscaping; public Monster(String id) {this.id=id;}}
}
