package vocabularyspire;
import com.megacrit.cardcrawl.relics.AbstractRelic;

public final class LessonRelic extends VocabularyRelic {
    public static final String SPA = "SPA", GUIDE = "GUIDE";
    public static final String SPA_ID = "VocabularySpire:SpaExam", GUIDE_ID = "VocabularySpire:ScoreGuide";
    public final String branch;
    public static String id(String branch) { return SPA.equals(branch) ? SPA_ID : GUIDE_ID; }
    public LessonRelic(String branch) { super(id(branch)); this.branch = branch; }
    @Override public String getUpdatedDescription() {
        return GUIDE_ID.equals(relicId) ? "火堆休息后可加练 #b15 词。记住正常记录；未记住不记错、不清零连续记忆、不扣生命上限。"
                : "获得时进行两场各 #b10 词随机考试。合计记住不足 #b10 词，失去当前生命的 #r10% （向下取整）；超过 #b10 词，最大生命 #b+7 且不回血；恰好 #b10 词无奖惩。答题正常记录。";
    }
    @Override public AbstractRelic makeCopy() { return new LessonRelic(branch); }
}
