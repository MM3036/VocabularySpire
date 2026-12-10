package vocabularyspire;

import com.evacipated.cardcrawl.modthespire.lib.*;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import javassist.CtBehavior;

/** The lethal branch runs after native revival checks, before death metrics and save deletion. */
@SpirePatch(cls = "com.megacrit.cardcrawl.characters.AbstractPlayer", method = "damage",
        paramtypes = {"com.megacrit.cardcrawl.cards.DamageInfo"})
public final class DeathGatePatch {
    @SpirePrefixPatch public static SpireReturn<Void> Prefix(Object __instance) {
        return VocabularySpire.holdPlayerDamage(__instance) ? SpireReturn.Return(null) : SpireReturn.Continue();
    }
    @SpireInsertPatch(locator = LethalBranch.class)
    public static SpireReturn<Void> Insert(Object __instance) {
        return VocabularySpire.interceptPlayerDeath(__instance) ? SpireReturn.Return(null) : SpireReturn.Continue();
    }
    public static final class LethalBranch extends SpireInsertLocator {
        @Override public int[] Locate(CtBehavior method) throws Exception {
            return LineFinder.findInOrder(method, new Matcher.FieldAccessMatcher(AbstractPlayer.class, "isDead"));
        }
    }
}
