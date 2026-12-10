package vocabularyspire;

/** Persisted user choices. Counter changes never reprice already settled answers. */
public final class StudyHealthRules {
    public int rewardEvery = 1, rewardHp = 1, rewardMaxErrors = 1;
    public int penaltyStart = 4, penaltyHp = 1;
    public boolean consecutive, everyBlock;
    public StudyHealthRules copy() {
        StudyHealthRules r = new StudyHealthRules(); r.rewardEvery = rewardEvery; r.rewardHp = rewardHp; r.rewardMaxErrors = rewardMaxErrors;
        r.penaltyStart = penaltyStart; r.penaltyHp = penaltyHp; r.consecutive = consecutive; r.everyBlock = everyBlock; return r;
    }
    public String signature() { return rewardEvery + ":" + rewardHp + ":" + rewardMaxErrors + ":" + penaltyStart + ":" + penaltyHp + ":" + consecutive + ":" + everyBlock; }
    public long lossBetween(int before, int after) {
        long a = units(before), b = units(after);
        long units = Math.max(0, b - a);
        if (penaltyHp <= 0) return 0;
        return units > Integer.MAX_VALUE / penaltyHp ? Integer.MAX_VALUE : units * penaltyHp;
    }
    private long units(int errors) {
        if (everyBlock) return Math.max(0, errors) / Math.max(1, penaltyStart);
        long n = Math.max(0L, (long) errors - penaltyStart + 1);
        return n * (n + 1) / 2;
    }
    public int nextLoss(int errors) { return errors == Integer.MAX_VALUE ? 0 : (int) lossBetween(errors, errors + 1); }
    public String summary() {
        return "每" + rewardEvery + "个首次通过且累计错误≤" + rewardMaxErrors + "的词，最大生命+" + rewardHp
                + "\n" + (consecutive ? "连续" : "累计") + "错误：" + (everyBlock ? "每满" + penaltyStart + "次扣" + penaltyHp + "点上限" : "第" + penaltyStart + "次扣" + penaltyHp + "，之后每错一次递增" + penaltyHp);
    }
}
