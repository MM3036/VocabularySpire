package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;

/** Separate from the chapter relic: the opening choice lasts for this run. */
public final class ChallengeRelic extends VocabularyRelic {
    public static final String PIG = "PIG", SCROLL = "SCROLL";
    public static final String PIG_ID = "VocabularySpire:PigHead", SCROLL_ID = "VocabularySpire:ScoreScroll";
    public static final String PROMPT = "怎么办？怎么办？怎么办？明天怎么办？";
    public static final String PIG_OPTION = "回家吧我比较适合做一头...";
    public static final String PIG_HINT = "猪线 · 容错高，适合刷词 · +10最大生命 · 每战+5再生";
    public static final String SCROLL_OPTION = "我是个鹤，我要鹤立鸡群";
    public static final String SCROLL_HINT = "鹤线 · 局内查词机会多，适合学新词 · 获得抢分卷";
    public final String choice;
    public ChallengeRelic(String choice) {
        super(id(choice)); this.choice = choice;
    }
    public static boolean valid(String choice) { return PIG.equals(choice) || SCROLL.equals(choice); }
    public static String id(String choice) {
        if (PIG.equals(choice)) return PIG_ID;
        if (SCROLL.equals(choice)) return SCROLL_ID;
        throw new IllegalArgumentException("未知挑战路线");
    }
    public static boolean isModeRelic(String id) { return PIG_ID.equals(id) || SCROLL_ID.equals(id); }
    @Override public String getUpdatedDescription() {
        return SCROLL_ID.equals(relicId) ? "鹤线：刀刃之舞增加出牌查词机会，适合边爬塔边学新词。 NL 主动追加 #b+5 并完成：累计 #b5 次获得未升级 #y早有准备 ， #b10 次升级两张赠卡， #b15 次且至少第二幕获得 #y袖剑 。 NL 袖剑后关闭主动追加，本局每房题量为设置的基础数值 #b+5 。"
                : "猪线：容错更高，适合急速刷词。 NL 选择时立即获得 #b10 点最大生命值。 NL 每场战斗开始时获得 #b5 点 #y再生 ：回合结束时恢复对应生命，再生每回合减少 #b1 点。";
    }
    @Override public void atBattleStart() {
        if (PIG.equals(choice)) RelicEffects.power(this, "RegenPower", 5);
    }
    @Override public AbstractRelic makeCopy() { return new ChallengeRelic(choice); }
}
