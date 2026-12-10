package vocabularyspire;

import java.util.*;

/** Number of answered reviews in the current room; misses count as answered, not mastered. */
public final class RoomChallenge {
    private int target, answered, mistakes;
    public String roomKey, stage = "CHOICE";
    public ExamSession.Question current;
    public ArrayList<ExamSession.Question> grades = new ArrayList<ExamSession.Question>();
    public int hpAfter;
    public boolean extraSelected, extraCredited;
    public int baseTarget;
    public StudyHealthRules healthRules;
    public long effectRevision;

    public void start(int target) {
        if (target < 1 || target > 105) throw new IllegalArgumentException("题量须为1～105");
        baseTarget = target; this.target = target + (extraSelected ? 5 : 0); answered = mistakes = 0; stage = "QUESTIONS";
    }
    public void answerSaved() {
        answerSaved(true);
    }
    public void answerSaved(boolean remembered) {
        if (!active()) throw new IllegalStateException("当前没有未完成的房间挑战");
        answered++;
        if (!remembered) mistakes++;
    }
    public void limitTo(int count) { target = Math.max(answered, Math.min(target, count)); }
    public boolean active() { return target > 0 && answered < target; }
    public boolean finished() { return target > 0 && answered == target; }
    public int target() { return target; }
    public int answered() { return answered; }
    public int mistakes() { return mistakes; }
    public int correct() { return answered - mistakes; }
    public int hpLoss() { return (mistakes + 2) / 3; }
    public void copyFrom(RoomChallenge other) {
        target = other.target; answered = other.answered; mistakes = other.mistakes;
        baseTarget = other.baseTarget; extraSelected = other.extraSelected; extraCredited = other.extraCredited; healthRules = other.healthRules;
        roomKey = other.roomKey; stage = other.stage; current = other.current;
        grades = new ArrayList<ExamSession.Question>(other.grades); hpAfter = other.hpAfter; effectRevision = other.effectRevision;
    }
    public void clear() { target = answered = mistakes = baseTarget = 0; extraSelected = extraCredited = false; healthRules = null; }
}
