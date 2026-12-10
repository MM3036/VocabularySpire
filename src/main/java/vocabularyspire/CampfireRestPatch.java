package vocabularyspire;
import com.evacipated.cardcrawl.modthespire.lib.*;

/** Wait until native sleep/healing finishes; smith/dig and other options do not use this effect. */
@SpirePatch(cls = "com.megacrit.cardcrawl.vfx.campfire.CampfireSleepEffect", method = "update")
public final class CampfireRestPatch {
    @SpirePostfixPatch public static void Postfix(Object __instance) { VocabularySpire.afterCampfireSleep(__instance); }
}
