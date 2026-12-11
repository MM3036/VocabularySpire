package vocabularyspire;

import basemod.abstracts.CustomSavable;

/** Saves the one-per-run award latch using BaseMod's normal game-save integration. */
public final class ApprovalRunSave implements CustomSavable<Boolean> {
    private boolean earned, awaitingPlayer;
    private Object boundPlayer;

    public void reset() { earned = awaitingPlayer = false; boundPlayer = null; }

    public void bind(Object player) {
        if (awaitingPlayer) { boundPlayer = player; awaitingPlayer = false; }
        else if (boundPlayer != player) { boundPlayer = player; earned = false; }
    }
    public boolean earned() { return earned; }
    public void grant() { earned = true; }
    @Override public Boolean onSave() { return earned; }
    @Override public void onLoad(Boolean value) {
        earned = Boolean.TRUE.equals(value); boundPlayer = null; awaitingPlayer = true;
    }
}
