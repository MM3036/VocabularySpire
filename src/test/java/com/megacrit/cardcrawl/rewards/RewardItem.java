package com.megacrit.cardcrawl.rewards;
public class RewardItem {
    static {
        if (!Boolean.getBoolean("vocabularyspire.test.gameReady")) throw new IllegalStateException("RewardItem initialized too early");
        System.setProperty("vocabularyspire.test.rewardInitialized", "true");
    }
    public enum RewardType { GOLD, VOCABULARY_SPIRE_EXAM }
    public RewardType type;
    public String text;
    public boolean isDone;
    public boolean claimReward() { return false; }
}
