package vocabularyspire;

import basemod.BaseMod;
import basemod.abstracts.CustomReward;
import com.badlogic.gdx.graphics.*;
import com.google.gson.*;
import com.megacrit.cardcrawl.rewards.RewardItem;
import com.megacrit.cardcrawl.rewards.RewardSave;

/** Ordinary combat reward: optional until clicked, then the exam owns input until settled. */
public final class ExamReward extends CustomReward {
    private static Texture sharedIcon;
    public final String battleKey;
    public ExamReward(String battleKey) {
        super(icon(), "四级考试（20词 · 卡牌攻防抽奖）", ExamRewardType.VOCABULARY_SPIRE_EXAM);
        this.battleKey = battleKey;
    }
    @Override public boolean claimReward() { return VocabularySpire.beginExam(battleKey); }
    public static void register() {
        BaseMod.registerCustomReward(ExamRewardType.VOCABULARY_SPIRE_EXAM, saved -> {
            JsonObject json = new Gson().toJsonTree(saved).getAsJsonObject();
            return new ExamReward(json.get("id").getAsString());
        }, reward -> {
            JsonObject json = new JsonObject();
            json.addProperty("type", ExamRewardType.VOCABULARY_SPIRE_EXAM.toString());
            json.addProperty("id", ((ExamReward) reward).battleKey);
            json.addProperty("amount", 0); json.addProperty("bonusGold", 0);
            return new Gson().fromJson(json, RewardSave.class);
        });
    }
    private static Texture icon() {
        if (sharedIcon == null) {
            Pixmap map = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
            map.setColor(new Color(.95f, .73f, .22f, 1)); map.fillCircle(32, 32, 30);
            map.setColor(new Color(.12f, .19f, .3f, 1)); map.fillRectangle(16, 13, 32, 38);
            map.setColor(Color.WHITE); map.fillRectangle(22, 22, 20, 3); map.fillRectangle(22, 30, 20, 3);
            map.fillRectangle(22, 38, 14, 3);
            sharedIcon = new Texture(map); map.dispose();
        }
        return sharedIcon;
    }
}
