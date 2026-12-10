package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;
import java.util.List;
import basemod.abstracts.AbstractCardModifier;
import basemod.helpers.CardModifierManager;
import com.megacrit.cardcrawl.cards.AbstractCard;

final class NativeChallengeGame implements ChallengeGame {
    private final NativeJourneyGame journey;
    private final Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
    NativeChallengeGame(NativeJourneyGame journey) throws ClassNotFoundException { this.journey = journey; }
    public Object player() throws Exception { return journey.player(); }
    public String roomKey() throws Exception { return dungeon.getField("actNum").get(null) + ":" + dungeon.getField("floorNum").get(null); }
    public int maxHp() throws Exception { return journey.maxHp(); }
    public void maxHp(int value) throws Exception { journey.maxHp(value); }
    public String battleKey() throws Exception { return journey.battleKey(); }
    public boolean hasGuide() throws Exception { return journey.hasRelic(LessonRelic.GUIDE_ID); }
    public boolean hasScroll() throws Exception { return journey.hasRelic(ChallengeRelic.SCROLL_ID); }
    public boolean firstBossPassed() throws Exception { return dungeon.getField("actNum").getInt(null) > 1; }
    public boolean firstBossVictory(Object room) throws Exception {
        if (dungeon.getField("actNum").getInt(null) != 1) return false;
        for (Class<?> type = room == null ? null : room.getClass(); type != null; type = type.getSuperclass())
            if (type.getName().equals("com.megacrit.cardcrawl.rooms.MonsterRoomBoss")) return true;
        return false;
    }
    public boolean hasWristBlade() throws Exception { return journey.hasRelic("WristBlade"); }
    public void giveWristBlade() throws Exception {
        Class<?> type = Class.forName("com.megacrit.cardcrawl.relics.WristBlade");
        String id = (String) type.getField("ID").get(null);
        if (journey.hasRelic(id)) return;
        Object player = player(); AbstractRelic relic = (AbstractRelic) type.getConstructor().newInstance();
        int slot = ((List<?>) player.getClass().getField("relics").get(player)).size();
        relic.getClass().getMethod("instantObtain", Class.forName("com.megacrit.cardcrawl.characters.AbstractPlayer"), int.class, boolean.class)
                .invoke(relic, player, slot, true);
        player.getClass().getMethod("reorganizeRelics").invoke(player);
    }
    @SuppressWarnings("unchecked") public void giveScrollCards(String token, int stage) throws Exception {
        Object player = player(), group = player.getClass().getField("masterDeck").get(player);
        List<AbstractCard> cards = (List<AbstractCard>) group.getClass().getField("group").get(group);
        if (stage == 3) {
            for (AbstractCard card : cards) for (AbstractCardModifier mod : CardModifierManager.getModifiers(card, ScrollGiftMarker.ID)) {
                if (mod instanceof ScrollGiftMarker && token.equals(((ScrollGiftMarker)mod).token) && !card.upgraded) card.getClass().getMethod("upgrade").invoke(card);
            }
            return;
        }
        for (String kind : new String[] {stage == 1 ? "BladeDance" : "Prepared"}) {
            boolean found = false;
            for (AbstractCard card : cards) for (AbstractCardModifier mod : CardModifierManager.getModifiers(card, ScrollGiftMarker.ID)) {
                if (mod instanceof ScrollGiftMarker) { ScrollGiftMarker marker = (ScrollGiftMarker) mod; if (token.equals(marker.token) && kind.equals(marker.slot)) found = true; }
            }
            if (found) continue;
            AbstractCard card = (AbstractCard) Class.forName("com.megacrit.cardcrawl.cards.green." + kind).getConstructor().newInstance();
            ScrollGiftMarker marker = new ScrollGiftMarker(); marker.token = token; marker.slot = kind; CardModifierManager.addModifier(card, marker);
            group.getClass().getMethod("addToTop", AbstractCard.class).invoke(group, card);
        }
    }
    @SuppressWarnings("unchecked") public void applyChoice(String choice) throws Exception {
        Object player = player(); if (player == null) return;
        List<AbstractRelic> relics = (List<AbstractRelic>) player.getClass().getField("relics").get(player);
        int slot = -1; AbstractRelic existing = null; boolean changed = false;
        for (int i = 0; i < relics.size(); i++) {
            AbstractRelic relic = relics.get(i);
            if (!ChallengeRelic.isModeRelic(relic.relicId)) continue;
            if (slot < 0) { slot = i; existing = relic; }
            else { relic.getClass().getMethod("onUnequip").invoke(relic); relics.remove(i--); changed = true; }
        }
        if (existing == null || !ChallengeRelic.id(choice).equals(existing.relicId)) {
            if (existing != null) existing.getClass().getMethod("onUnequip").invoke(existing);
            AbstractRelic replacement = new ChallengeRelic(choice);
            replacement.getClass().getMethod("instantObtain", Class.forName("com.megacrit.cardcrawl.characters.AbstractPlayer"), int.class, boolean.class)
                    .invoke(replacement, player, slot < 0 ? relics.size() : slot, true);
            changed = true;
        }
        if (changed) player.getClass().getMethod("reorganizeRelics").invoke(player);
    }
}
