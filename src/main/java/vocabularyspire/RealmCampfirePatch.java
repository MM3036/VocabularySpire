package vocabularyspire;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;

/** On touchscreens the confirmation is processed outside the option's own update. */
@SpirePatch(cls = "com.megacrit.cardcrawl.rooms.CampfireUI", method = "update")
public final class RealmCampfirePatch {
    @SpirePostfixPatch
    public static void Postfix() {
        RealmCampfireOption.restoreCampfire();
    }
}
