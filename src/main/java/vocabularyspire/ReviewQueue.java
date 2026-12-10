package vocabularyspire;

import java.util.ArrayDeque;

/** The game and overlay both run on the render thread. Never discard queued uses. */
public final class ReviewQueue {
    private final ArrayDeque<String> reasons = new ArrayDeque<String>();
    public void add(String reason) { reasons.addLast(reason); }
    public String take() { return reasons.pollFirst(); }
    public int size() { return reasons.size(); }
    public void clear() { reasons.clear(); }
}
