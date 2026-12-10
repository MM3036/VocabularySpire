package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;
import java.lang.reflect.*;
import java.util.*;

final class NativeRiverRealmGame implements RiverRealmGame {
    private final NativeJourneyGame common;
    NativeRiverRealmGame(NativeJourneyGame common) { this.common = common; }
    public Object player() throws Exception { return common.player(); }
    public String battleKey() throws Exception { return common.battleKey(); }
    public boolean hasRelic(String id) throws Exception { return common.hasRelic(id); }
    @SuppressWarnings("unchecked") private List<AbstractRelic> relics() throws Exception { return (List<AbstractRelic>)player().getClass().getField("relics").get(player()); }
    private AbstractRelic find(String id) throws Exception { for (AbstractRelic r : relics()) if (id.equals(r.relicId)) return r; return null; }
    private void obtain(AbstractRelic relic) throws Exception {
        Object p = player(); relic.getClass().getMethod("instantObtain",Class.forName("com.megacrit.cardcrawl.characters.AbstractPlayer"),int.class,boolean.class).invoke(relic,p,relics().size(),true);
        p.getClass().getMethod("reorganizeRelics").invoke(p);
    }
    public void river(boolean owned, int charges) throws Exception {
        AbstractRelic relic = find(RiverRelic.ID);
        if (!owned) {
            if (relic != null) { relic.getClass().getMethod("onUnequip").invoke(relic); relics().remove(relic); player().getClass().getMethod("reorganizeRelics").invoke(player()); }
        } else {
            if (relic == null) { obtain(new RiverRelic()); relic = find(RiverRelic.ID); }
            relic.counter = charges;
        }
    }
    public void realm() throws Exception { if (!hasRelic(RealmRelic.ID)) obtain(new RealmRelic()); }
    public void dexterity(int amount) throws Exception {
        if (amount <= 0) return;
        RelicEffects.powerChecked(find(RiverRelic.ID),"DexterityPower",amount,false);
    }
    public boolean finalCampfire() throws Exception { return atFinalCampfire(); }
    static boolean atFinalCampfire() throws Exception {
        Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
        if (dungeon.getField("actNum").getInt(null) != 3) return false;
        Object room = dungeon.getMethod("getCurrRoom").invoke(null);
        if (room == null || !isRestRoom(room.getClass())) return false;
        if ("COMPLETE".equals(String.valueOf(room.getClass().getField("phase").get(room)))) return false;
        Object node = dungeon.getMethod("getCurrMapNode").invoke(null);
        Object map = dungeon.getField("map").get(null);
        if (node == null || !(map instanceof List<?>) || ((List<?>)map).isEmpty()) return false;
        return node.getClass().getField("y").getInt(node) == ((List<?>)map).size() - 1;
    }
    private static boolean isRestRoom(Class<?> c) {
        for (; c != null; c = c.getSuperclass()) if ("com.megacrit.cardcrawl.rooms.RestRoom".equals(c.getName())) return true;
        return false;
    }
}