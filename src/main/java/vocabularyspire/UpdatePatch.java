package vocabularyspire;

import com.evacipated.cardcrawl.modthespire.lib.*;

/** Rendering continues, but the central game update stops while an overlay is open. */
@SpirePatch(cls = "com.megacrit.cardcrawl.core.CardCrawlGame", method = "update")
public final class UpdatePatch {
    @SpirePrefixPatch
    public static SpireReturn<Void> Prefix() {
        return VocabularySpire.beforeUpdate() ? SpireReturn.Return(null) : SpireReturn.Continue();
    }
}
