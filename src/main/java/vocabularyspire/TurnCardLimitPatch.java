package vocabularyspire;

import com.evacipated.cardcrawl.modthespire.lib.*;

/** Use the native per-turn played-card list, which the game resets at the next turn. */
@SpirePatch(cls = "com.megacrit.cardcrawl.cards.AbstractCard", method = "canUse",
        paramtypes = {"com.megacrit.cardcrawl.characters.AbstractPlayer", "com.megacrit.cardcrawl.monsters.AbstractMonster"})
public final class TurnCardLimitPatch {
    @SpirePrefixPatch public static SpireReturn<Boolean> Prefix(Object __instance) {
        return VocabularySpire.cardLimitReached(__instance) ? SpireReturn.Return(false) : SpireReturn.<Boolean>Continue();
    }
}
