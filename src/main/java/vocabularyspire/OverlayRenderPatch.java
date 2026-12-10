package vocabularyspire;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.evacipated.cardcrawl.modthespire.lib.*;
import javassist.CtBehavior;

/** The fade call precedes the optional game cursor, including on touch-only launchers. */
@SpirePatch(cls = "com.megacrit.cardcrawl.core.CardCrawlGame", method = "render")
public final class OverlayRenderPatch {
    // Explicit insertion variable also resolves the game's sb field, without requiring debug parameter names.
    @SpireInsertPatch(locator = BeforeFade.class, localvars = {"sb"})
    public static void Insert(SpriteBatch sb) { VocabularySpire.renderBeforeCursor(sb); }

    public static final class BeforeFade extends SpireInsertLocator {
        @Override public int[] Locate(CtBehavior method) throws Exception {
            return LineFinder.findInOrder(method, new Matcher.MethodCallMatcher(
                    "com.megacrit.cardcrawl.core.CardCrawlGame", "renderBlackFadeScreen"));
        }
    }
}
