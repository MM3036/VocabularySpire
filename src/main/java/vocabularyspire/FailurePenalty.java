package vocabularyspire;

/** Integer arithmetic avoids overflow when imported histories contain large counters. */
public final class FailurePenalty {
    public static long total(int misses) { long n = Math.max(0L, (long) misses - 3); return n * (n + 1) / 2; }
    public static long between(int before, int after) { return Math.max(0L, total(after) - total(before)); }
    private FailurePenalty() {}
}
