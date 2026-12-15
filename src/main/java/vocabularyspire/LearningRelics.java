package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;

/** One slot, with all previously unlocked effects retained by each later form. */
public final class LearningRelics {
    public static final int[] STAGES = {0, 1, 3, 4, 6, 9};
    public static String id(int stage) {
        if (stage == 0) return StarterExamRelic.ID;
        if (stage == 1) return CET4ApprovalRelic.ID;
        return MilestoneRelic.id(stage);
    }
    public static int stage(String id) {
        for (int stage : STAGES) if (id(stage).equals(id)) return stage;
        return -1;
    }
    public static String name(int stage) {
        if (stage == 0) return StarterExamRelic.NAME;
        if (stage == 1) return "四级的认可";
        return MilestoneRelic.name(stage);
    }
    public static AbstractRelic create(int stage) {
        if (stage == 0) return new StarterExamRelic();
        if (stage == 1) return new CET4ApprovalRelic();
        return new MilestoneRelic(stage);
    }
    public static String description(int stage) {
        if (stage == 0) return "普通模式连续记住 #b3 次掌握一词，急速模式本轮答对即可。 NL 本局选词累计掌握 #b1 / #b3 / #b4 / #b6 / #b9 章时进阶。";
        if (stage != 1 && stage != 3 && stage != 4 && stage != 6 && stage != 9) return "";
        String effect = "战后可参加四级考试：抽奖成功使所选攻防 #b+1 ；记住不足 #b10 词且失败时 #r-1 。";
        if (stage >= 3) effect += " NL 每回合多抽 #b1 张牌，含首回合。";
        if (stage >= 4) effect += " NL 每局 #b1 次死亡检查，最多 #b100 个已掌握词。正确率 #b80% / #b90% / 全对时，可按最大生命的 #b10% / #b20% / #b30% 复活。上限为0时无效。";
        if (stage >= 6) effect += " NL 战斗开始时获得 #b3 层 #y金属化 。";
        if (stage >= 9) effect += " NL 战斗开始时获得 #b2 点 #y力量 。";
        return effect;
    }
    public static int stage(Object player) throws Exception {
        if (player == null) return -1;
        int highest = -1;
        for (Object value : (Iterable<?>) player.getClass().getField("relics").get(player))
            if (value instanceof AbstractRelic) highest = Math.max(highest, stage(((AbstractRelic) value).relicId));
        return highest;
    }
    private LearningRelics() {}
}
