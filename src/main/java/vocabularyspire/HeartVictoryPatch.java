package vocabularyspire;
import com.evacipated.cardcrawl.modthespire.lib.*;
/** Victory screens may exist before the heart fight; the controller confirms a defeated heart. */
@SpirePatch(cls = "com.megacrit.cardcrawl.screens.VictoryScreen", method = "update")
public final class HeartVictoryPatch {
    @SpirePostfixPatch public static void Postfix() { VocabularySpire.heartVictory(); }
}
