package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;

/** Records the current word pressure and the enemy pressure for the current act. */
public final class StarEyeRelic extends VocabularyRelic {
    public static final String ID = "VocabularySpire:StarEye";
    public static final String NAME = "星眸";

    public StarEyeRelic() { super(ID); }

    @Override public String getUpdatedDescription() { return VocabularySpire.starEyeDescription(); }

    void refreshDescription() {
        String updated = getUpdatedDescription();
        if (updated.equals(this.description)) return;
        this.description = updated;
        // The native hover panel renders the first PowerTip, not the description field.
        if (!this.tips.isEmpty()) this.tips.get(0).body = updated;
    }

    @Override public AbstractRelic makeCopy() { return new StarEyeRelic(); }
}
