package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;

public final class MilestoneRelic extends VocabularyRelic {
    public static String id(int chapter) { return "VocabularySpire:Chapter" + chapter; }
    public final int chapter;
    public MilestoneRelic(int chapter) {
        super(id(chapter));
        this.chapter = chapter;
        if (chapter >= 4) counter = 1;
    }
    public static String name(int chapter) {
        switch (chapter) {
            case 3: return "我已启动";
            case 4: return "四级的祝福";
            case 6: return "不败之地";
            case 9: return "稳了";
            default: throw new IllegalArgumentException("未知章节里程碑");
        }
    }
    @Override public String getUpdatedDescription() {
        int stage = chapter;
        if (stage == 0 && relicId != null) for (int known : ChapterMilestones.STAGES) if (id(known).equals(relicId)) stage = known;
        return stage < 1 ? "" : LearningRelics.description(stage);
    }
    @Override public void atTurnStart() { if (chapter >= 3) RelicEffects.draw(this, 1); }
    @Override public void atBattleStart() {
        if (chapter >= 6) RelicEffects.power(this, "MetallicizePower", 3);
        if (chapter >= 9) RelicEffects.power(this, "StrengthPower", 2);
    }
    @Override public AbstractRelic makeCopy() { return new MilestoneRelic(chapter); }
}
