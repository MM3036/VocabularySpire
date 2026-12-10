package vocabularyspire;

final class NativeLessonGame implements LessonGame {
    private final NativeJourneyGame journey;
    private final Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
    NativeLessonGame(NativeJourneyGame journey) throws ClassNotFoundException { this.journey = journey; }
    public Object player() throws Exception { return journey.player(); }
    public String roomKey() throws Exception { return dungeon.getField("actNum").get(null) + ":" + dungeon.getField("floorNum").get(null); }
    public boolean eventRoom() throws Exception {
        Object room = dungeon.getMethod("getCurrRoom").invoke(null);
        for (Class<?> type = room == null ? null : room.getClass(); type != null; type = type.getSuperclass())
            if (type.getName().equals("com.megacrit.cardcrawl.rooms.EventRoom")) return true;
        return false;
    }
    public int hp() throws Exception { return journey.hp(); }
    public int maxHp() throws Exception { return journey.maxHp(); }
    public void giveRelic(String branch) throws Exception {
        if (journey.hasRelic(LessonRelic.id(branch))) return;
        Object player = player();
        Object relics = player.getClass().getField("relics").get(player);
        LessonRelic relic = new LessonRelic(branch);
        relic.getClass().getMethod("instantObtain", Class.forName("com.megacrit.cardcrawl.characters.AbstractPlayer"), int.class, boolean.class)
                .invoke(relic, player, ((java.util.List<?>) relics).size(), true);
        player.getClass().getMethod("reorganizeRelics").invoke(player);
    }
    public void health(int max, int hp) throws Exception {
        journey.maxHp(max);
        Object player = player(); player.getClass().getField("currentHealth").setInt(player, Math.max(0, Math.min(max, hp)));
        try { player.getClass().getMethod("healthBarUpdatedEvent").invoke(player); } catch (NoSuchMethodException ignored) {}
    }
}
