package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;
import com.megacrit.cardcrawl.cards.AbstractCard;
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
    @SuppressWarnings({"rawtypes", "unchecked"})
    public List<AbstractCard> realmCards() throws Exception {
        Set<String> classColors = characterColors();
        Collection<?> templates = cardLibraryTemplates(classColors);
        ArrayList<Object> sources = new ArrayList<Object>();
        if (templates != null) sources.addAll(templates);
        if (sources.isEmpty() || sources.size() < 50) {
            try {
                Object deck = player().getClass().getField("masterDeck").get(player());
                Object group = deck.getClass().getField("group").get(deck);
                if (group instanceof Collection<?>) {
                    for (Object card : (Collection<?>)group) if (card instanceof AbstractCard) sources.add(card);
                }
            } catch (LinkageError | Exception ignored) {
            }
        }
        return selectRealmCards(sources, classColors, new Random());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private Collection<?> cardLibraryTemplates(Set<String> classColors) {
        try {
            Class<?> libraryClass = Class.forName("com.megacrit.cardcrawl.helpers.CardLibrary");
            try {
                Object library = libraryClass.getField("cards").get(null);
                if (library instanceof Map && !((Map)library).isEmpty()) return ((Map)library).values();
                if (library instanceof Collection && !((Collection)library).isEmpty()) return (Collection<?>)library;
            } catch (LinkageError | Exception ignored) {
            }
            for (Method method : libraryClass.getMethods()) {
                if (!"getAllCards".equals(method.getName()) || method.getParameterTypes().length != 0
                        || !Modifier.isStatic(method.getModifiers())) continue;
                Object value = method.invoke(null);
                if (value instanceof Collection && !((Collection)value).isEmpty()) return (Collection<?>)value;
            }
            ArrayList<Object> cards = new ArrayList<Object>();
            Class<?> colorType = Class.forName("com.megacrit.cardcrawl.cards.AbstractCard$CardColor");
            for (Method method : libraryClass.getMethods()) {
                if (!"getCardList".equals(method.getName()) || method.getParameterTypes().length != 1
                        || !Modifier.isStatic(method.getModifiers()) || method.getParameterTypes()[0] != colorType) continue;
                for (Object color : colorType.getEnumConstants()) {
                    if (!classColors.contains(String.valueOf(color))) continue;
                    Object value = method.invoke(null, color);
                    if (value instanceof Collection) cards.addAll((Collection)value);
                }
            }
            return cards;
        } catch (LinkageError | Exception ignored) {
            return Collections.emptyList();
        }
    }

    static List<AbstractCard> selectRealmCards(Collection<?> templates, Set<String> classColors, Random random) throws Exception {
        LinkedHashMap<String, AbstractCard> unique = new LinkedHashMap<String, AbstractCard>();
        if (templates != null) {
            for (Object value : templates) {
                if (!(value instanceof AbstractCard)) continue;
                Object color = value.getClass().getField("color").get(value);
                if (classColors == null || !classColors.contains(String.valueOf(color))) continue;
                String rarity = String.valueOf(value.getClass().getField("rarity").get(value));
                String type = String.valueOf(value.getClass().getField("type").get(value));
                if (!Arrays.asList("BASIC", "COMMON", "UNCOMMON", "RARE").contains(rarity)
                        || !Arrays.asList("ATTACK", "SKILL", "POWER").contains(type)) continue;
                Object copy = value.getClass().getMethod("makeCopy").invoke(value);
                if (!(copy instanceof AbstractCard)) continue;
                // Some copies omit the atlas region even though the library template has loaded it.
                AbstractCard template = (AbstractCard)value;
                AbstractCard display = (AbstractCard)copy;
                if (display.portrait == null) display.portrait = template.portrait;
                display.isLocked = false;
                display.isSeen = true;
                display.unfadeOut();
                String id;
                try {
                    id = String.valueOf(value.getClass().getField("cardID").get(value));
                } catch (LinkageError | Exception ignored) {
                    id = value.getClass().getName() + ":" + String.valueOf(value.getClass().getField("name").get(value));
                }
                unique.put(String.valueOf(color) + ":" + id, (AbstractCard)copy);
            }
        }
        ArrayList<AbstractCard> result = new ArrayList<AbstractCard>(unique.values());
        Collections.shuffle(result, random == null ? new Random() : random);
        return result.size() > 50 ? new ArrayList<AbstractCard>(result.subList(0, 50)) : result;
    }

    @SuppressWarnings("rawtypes")
    private Set<String> characterColors() {
        Set<String> colors = new LinkedHashSet<String>(Arrays.asList("RED", "GREEN", "BLUE", "PURPLE"));
        try {
            Object manager = Class.forName("com.megacrit.cardcrawl.core.CardCrawlGame").getField("characterManager").get(null);
            Object characters = manager.getClass().getMethod("getAllCharacters").invoke(manager);
            if (characters instanceof Iterable<?>) {
                for (Object character : (Iterable<?>)characters) {
                    Object color = character.getClass().getMethod("getCardColor").invoke(character);
                    if (color != null) colors.add(String.valueOf(color));
                }
            }
        } catch (LinkageError | Exception ignored) {
        }
        return colors;
    }
    public void addRealmCard(AbstractCard card) throws Exception {
        if (card == null) throw new IllegalArgumentException("元境卡牌为空");
        Object deck = player().getClass().getField("masterDeck").get(player());
        deck.getClass().getMethod("addToTop", AbstractCard.class).invoke(deck, card);
    }
    public int realmCardCount(String cardId) throws Exception {
        Object deck = player().getClass().getField("masterDeck").get(player());
        int count = 0;
        for (Object value : (Iterable<?>)deck.getClass().getField("group").get(deck)) {
            if (value instanceof AbstractCard && cardId.equals(((AbstractCard)value).cardID)) count++;
        }
        return count;
    }
    public AbstractCard realmCard(String cardId) throws Exception {
        Class<?> library = Class.forName("com.megacrit.cardcrawl.helpers.CardLibrary");
        AbstractCard card = (AbstractCard)library.getMethod("getCard", String.class).invoke(null, cardId);
        if (card == null) throw new IllegalStateException("无法读取元境卡牌 " + cardId);
        return card.makeCopy();
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void saveRealmChoice() throws Exception {
        Class<?> type = Class.forName("com.megacrit.cardcrawl.saveAndContinue.SaveFile$SaveType");
        Object enterRoom = Enum.valueOf((Class)type, "ENTER_ROOM");
        Class<?> file = Class.forName("com.megacrit.cardcrawl.saveAndContinue.SaveFile");
        Object snapshot = file.getConstructor(type).newInstance(enterRoom);
        Class<?> saves = Class.forName("com.megacrit.cardcrawl.saveAndContinue.SaveAndContinue");
        saves.getMethod("save", file).invoke(null, snapshot);
        // The desktop game enqueues its save asynchronously. Verify the actual
        // autosave before marking the journaled card choice as settled.
        Field chosenClass = player().getClass().getField("chosenClass");
        Method read = saves.getMethod("loadSaveString", chosenClass.getType());
        Object character = chosenClass.get(player());
        com.google.gson.Gson json = new com.google.gson.Gson();
        com.google.gson.JsonElement expectedCards = json.toJsonTree(file.getField("cards").get(snapshot));
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(3);
        do {
            try {
                com.google.gson.JsonObject written = json.fromJson((String)read.invoke(null, character), com.google.gson.JsonObject.class);
                if (written != null && expectedCards.equals(written.get("cards"))
                    && written.get("seed").getAsLong() == file.getField("seed").getLong(snapshot)
                    && written.get("floor_num").getAsInt() == file.getField("floor_num").getInt(snapshot)) return;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // An older save or an in-flight write can be visible briefly.
            }
            Thread.sleep(25);
        } while (System.nanoTime() < deadline);
        throw new java.io.IOException("元境卡牌尚未写入游戏存档，请重试");
    }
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
