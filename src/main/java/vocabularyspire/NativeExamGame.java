package vocabularyspire;

import com.megacrit.cardcrawl.cards.AbstractCard;
import java.util.List;

/** Reflection keeps launcher-specific game signatures out of the distributed jar. */
final class NativeExamGame implements ExamGame {
    private final Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
    NativeExamGame() throws ClassNotFoundException {}
    public Object player() throws Exception {
        Object mode = Class.forName("com.megacrit.cardcrawl.core.CardCrawlGame").getField("mode").get(null);
        return "GAMEPLAY".equals(String.valueOf(mode)) ? dungeon.getField("player").get(null) : null;
    }
    public String signature() throws Exception {
        Object seed = Class.forName("com.megacrit.cardcrawl.core.Settings").getField("seed").get(null);
        return String.valueOf(seed) + ":" + player().getClass().getField("chosenClass").get(player());
    }
    public String battleKey() throws Exception {
        return dungeon.getField("actNum").get(null) + ":" + dungeon.getField("floorNum").get(null)
                + ":" + dungeon.getField("lastCombatMetricKey").get(null);
    }
    public boolean postCombat() throws Exception {
        Object room = dungeon.getMethod("getCurrRoom").invoke(null);
        return room != null && "COMPLETE".equals(String.valueOf(room.getClass().getField("phase").get(room)));
    }
    public boolean approved() throws Exception {
        Object player = player();
        return LearningRelics.stage(player) >= 1;
    }
    @SuppressWarnings("unchecked") public List<AbstractCard> deck() throws Exception {
        Object player = player(), group = player.getClass().getField("masterDeck").get(player);
        return (List<AbstractCard>) group.getClass().getField("group").get(group);
    }
    @SuppressWarnings({"rawtypes", "unchecked"}) public void save() throws Exception {
        Class<?> type = Class.forName("com.megacrit.cardcrawl.saveAndContinue.SaveFile$SaveType");
        Object postCombat = Enum.valueOf((Class) type, "POST_COMBAT");
        Class<?> file = Class.forName("com.megacrit.cardcrawl.saveAndContinue.SaveFile");
        Object snapshot = file.getConstructor(type).newInstance(postCombat);
        Class.forName("com.megacrit.cardcrawl.saveAndContinue.SaveAndContinue").getMethod("save", file).invoke(null, snapshot);
    }
}
