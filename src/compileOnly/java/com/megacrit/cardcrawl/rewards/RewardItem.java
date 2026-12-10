package com.megacrit.cardcrawl.rewards;
public class RewardItem {
    public enum RewardType { GOLD }
    public RewardType type;
    public boolean claimReward() { return false; }
}
