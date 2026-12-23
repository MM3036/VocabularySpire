package vocabularyspire;

import java.util.ArrayList;
import com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption;

/** Added through the native relic hook before CampfireUI lays out its option grid. */
public final class RealmCampfireOption extends AbstractCampfireOption {
    private static boolean selected;
    public RealmCampfireOption() {
        label = "元境"; description = "知之为知之，不知为不知。\n进入与返回均不消耗火堆行动。";
        img = RelicArt.texture("realm-campfire"); usable = true;
    }
    static void add(ArrayList<AbstractCampfireOption> options) {
        try {
            if (!NativeRiverRealmGame.atFinalCampfire()) return;
            for (AbstractCampfireOption option : options) if (option instanceof RealmCampfireOption) return;
            options.add(new RealmCampfireOption());
        } catch (Exception | LinkageError e) { VocabularySpire.log("realm campfire option",e); }
    }
    @Override public void useOption() { selected = true; VocabularySpire.enterRealm(); }
    // The BaseMod hook normally vetoes the native selection. Also restore it at
    // the end of this option's update: independent of before/after useOption
    // ordering, and never leave a stale one-shot veto for a later real action.
    @Override public void update() {
        try { super.update(); }
        finally { restoreCampfire(); }
    }
    static void restoreCampfire() {
        if (!selected) return;
        selected = false;
        VocabularySpire.clearRealmSelection();
        try {
            Object room = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon").getMethod("getCurrRoom").invoke(null);
            Object campfire = room.getClass().getField("campfireUI").get(room);
            campfire.getClass().getField("somethingSelected").setBoolean(campfire,false);
        } catch (Exception | LinkageError e) { VocabularySpire.log("realm keep campfire",e); }
    }
}
