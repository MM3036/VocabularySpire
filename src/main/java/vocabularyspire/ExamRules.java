package vocabularyspire;

/** Probability rules for the optional post-combat CET4 card exam only. */
public final class ExamRules {
    public static final int DEFAULT_INITIAL_FAILURE_PERCENT = 90;
    public static int clampInitial(int value) { return Math.max(0, Math.min(100, value)); }
    public static int failurePercent(int correct) {
        return failurePercent(correct, DEFAULT_INITIAL_FAILURE_PERCENT);
    }
    public static int failurePercent(int correct, int initialFailurePercent) {
        if (correct < 0 || correct > 20) throw new IllegalArgumentException("考试共20题");
        return Math.max(0, clampInitial(initialFailurePercent)
                - 2 * Math.min(correct, 15) - 3 * Math.max(0, correct - 15));
    }
    public static int outcome(int correct, int roll) {
        return outcome(correct, roll, DEFAULT_INITIAL_FAILURE_PERCENT);
    }
    public static int outcome(int correct, int roll, int initialFailurePercent) {
        if (roll < 0 || roll >= 100) throw new IllegalArgumentException("抽奖值无效");
        return roll >= failurePercent(correct, initialFailurePercent) ? 1 : correct < 10 ? -1 : 0;
    }
    private ExamRules() {}
}
