package vocabularyspire;

import com.evacipated.cardcrawl.modthespire.lib.*;

/** Vanilla final deaths and abandon both construct this screen; held/revivable deaths do not. */
@SpirePatch(cls = "com.megacrit.cardcrawl.screens.DeathScreen", method = SpirePatch.CONSTRUCTOR, paramtypes = {"com.megacrit.cardcrawl.monsters.MonsterGroup"})
public final class RunEndPatch {
    @SpirePostfixPatch public static void Postfix() { VocabularySpire.runEnded("失败或放弃"); }
}
