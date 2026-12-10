package vocabularyspire;

import com.evacipated.cardcrawl.modthespire.lib.*;
import com.megacrit.cardcrawl.events.AbstractEvent;

/** This factory is used after a question-mark room has resolved to an event, not to a fight/shop. */
@SpirePatch(cls = "com.megacrit.cardcrawl.dungeons.AbstractDungeon", method = "generateEvent",
        paramtypes = {"com.megacrit.cardcrawl.random.Random"})
public final class RootTenSchedulePatch {
    @SpirePrefixPatch public static SpireReturn<AbstractEvent> Prefix() {
        RootTenEvent event = VocabularySpire.scheduledNotebookEvent();
        return event == null ? SpireReturn.<AbstractEvent>Continue() : SpireReturn.<AbstractEvent>Return(event);
    }
}
