package com.megacrit.cardcrawl.rooms;
import com.megacrit.cardcrawl.rewards.RewardItem;
public class AbstractRoom {
    public enum RoomPhase { COMBAT, COMPLETE, INCOMPLETE }
    public RoomPhase phase = RoomPhase.COMPLETE;
    public java.util.ArrayList<RewardItem> rewards = new java.util.ArrayList<RewardItem>();
}
