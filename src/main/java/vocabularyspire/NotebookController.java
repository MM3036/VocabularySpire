package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;
import java.lang.reflect.*;
import java.util.*;

/** Durable charge transactions; local-only visibility preferences never touch mastery. */
final class NotebookController {
    private final Overlay ui;
    private final JourneyRunSave run;
    private final JourneyGame game;
    private final Random random;
    private Set<String> hidden = new HashSet<String>();
    private List<NotebookCatalog.Entry> entries = new ArrayList<NotebookCatalog.Entry>();
    private boolean preferencesLoaded, grantApplied;
    private Boolean arrangementDecision;
    private Object boundPlayer;
    private String boundRun, shownEventRoom;
    private long boundLoad = -1, retryAfter;
    private String hiddenScope;
    private final LinkedHashMap<String, Integer> pendingBattles = new LinkedHashMap<String, Integer>();
    String status = "";

    NotebookController(Overlay ui, JourneyRunSave run, JourneyGame game, Random random) {
        this.ui = ui; this.run = run; this.game = game; this.random = random; ui.notebook = this;
        loadPreferences();
    }
    private boolean loadPreferences() {
        try { hidden = ui.storage.loadNotebookHidden(); preferencesLoaded = true; hiddenScope = null; status = ""; return true; }
        catch (Exception e) { preferencesLoaded = false; status = "隐藏名单未能读取，请检查空间后重试。"; return false; }
    }
    List<NotebookCatalog.Entry> entries() { return Collections.unmodifiableList(entries); }
    int charges() { return NotebookState.of(run.state()).charges; }
    boolean examContents() {
        NotebookState book = NotebookState.of(run.state());
        return book.failedWords != null && !book.ranked;
    }
    private List<NotebookCatalog.Entry> contents() {
        NotebookState book = NotebookState.of(run.state());
        return examContents() ? NotebookCatalog.failed(book.failedWords, ui.course(), ui.progress(), hidden, random)
                : NotebookCatalog.fill(ui.course(), ui.progress(), hidden, random, null);
    }
    int hiddenCount() { return NotebookCatalog.hiddenCount(ui.notebookCourse(), hidden); }
    boolean held() throws Exception { return game.player() != null && game.hasRelic(NotebookRelic.ID); }
    void reset() { arrangementDecision = null; shownEventRoom = null; boundPlayer = null; boundRun = null; boundLoad = -1; hiddenScope = null; grantApplied = false; entries.clear(); pendingBattles.clear(); status = ""; }
    boolean journalAvailable() {
        return !(ui.journey != null && ui.journey.error() != null || ui.rooms != null && ui.rooms.error() != null
                || ui.challenge != null && ui.challenge.error() != null || ui.lesson != null && ui.lesson.error() != null);
    }
    private void prepare() throws Exception {
        if (!journalAvailable()) throw new IllegalStateException("Another learning transaction is awaiting retry");
        if (ui.journey != null) ui.journey.prepareRoom();
        refreshHiddenScope();
        if (boundPlayer != game.player() || !run.state().runId.equals(boundRun) || boundLoad != run.loadGeneration()) {
            boundPlayer = game.player(); boundRun = run.state().runId; boundLoad = run.loadGeneration(); grantApplied = false; shownEventRoom = null;
        }
    }
    /** A hidden list belongs to the installed word files, and is replaced when that course changes. */
    private void refreshHiddenScope() throws Exception {
        String scope = courseScope();
        if (scope.equals(hiddenScope)) return;
        Set<String> next = new HashSet<String>(ui.storage.loadNotebookHidden(scope));
        Set<String> active = new HashSet<String>();
        for (Chapter chapter : ui.notebookCourse().chapters)
            for (int i = 0; i < chapter.words.size(); i++) active.add(chapter.wordKey(i));
        next.retainAll(active);
        ui.storage.saveNotebookHidden(next, scope);
        hidden = next; hiddenScope = scope; entries.clear();
    }
    private String courseScope() {
        StringBuilder value = new StringBuilder("notebook-run-v3:").append(run.state().runId).append(':');
        ArrayList<String> parts = new ArrayList<String>();
        for (CoursePart part : ui.notebookCourse().parts) parts.add(part.fingerprint);
        Collections.sort(parts);
        for (String part : parts) value.append(part).append(';');
        return Chapter.hash(value.toString());
    }
    private AbstractRelic relic() throws Exception {
        Object player = game.player(); if (player == null) return null;
        try {
            for (Object relic : (Iterable<?>) player.getClass().getField("relics").get(player))
                if (relic instanceof AbstractRelic && NotebookRelic.ID.equals(((AbstractRelic) relic).relicId)) return (AbstractRelic) relic;
        } catch (NoSuchFieldException ignored) { /* Pure game-interface fixtures need no native inventory. */ }
        return null;
    }
    private void syncCounter() throws Exception { AbstractRelic relic = relic(); if (relic != null) relic.counter = charges(); }
    @SuppressWarnings("unchecked") private void giveRelic() throws Exception {
        if (held()) return;
        Object player = game.player(); List<?> relics = (List<?>) player.getClass().getField("relics").get(player);
        AbstractRelic relic = new NotebookRelic();
        relic.getClass().getMethod("instantObtain", Class.forName("com.megacrit.cardcrawl.characters.AbstractPlayer"), int.class, boolean.class)
                .invoke(relic, player, relics.size(), true);
        player.getClass().getMethod("reorganizeRelics").invoke(player);
    }
    private void applyGrant(NotebookState book) throws Exception {
        if (grantApplied || !book.acquired) return;
        if (book.grantRevision > run.nativeRevision()) {
            giveRelic();
            if (book.goldReward > 0) {
                Object player = game.player();
                player.getClass().getMethod("gainGold", int.class).invoke(player, book.goldReward);
            }
        }
        grantApplied = true;
    }
    /** Native hitbox in Settings coordinates. No second visible HUD relic or fake right click. */
    float[] hitbox() {
        try {
            if (game.player() == null || !held() || game.hp() <= 0) return null;
            Class<?> dungeon = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon");
            // The map keeps the relic bar available; selection/popup screens still own their clicks.
            if (dungeon.getField("isScreenUp").getBoolean(null)
                    && !"MAP".equals(String.valueOf(dungeon.getField("screen").get(null)))) return null;
            AbstractRelic relic = relic(); if (relic == null) return null;
            Object hb = relic.getClass().getField("hb").get(relic);
            return new float[] {hb.getClass().getField("x").getFloat(hb), hb.getClass().getField("y").getFloat(hb),
                    hb.getClass().getField("width").getFloat(hb), hb.getClass().getField("height").getFloat(hb)};
        } catch (Exception | LinkageError e) { return null; }
    }
    void tick() {
        try {
            if (game.player() == null || ui.selectingScope()) return;
            // Other controllers retain uncommitted snapshots while their retry screens are active.
            if (!journalAvailable()) return;
            prepare();
            NotebookState book = NotebookState.of(run.state());
            applyGrant(book);
            syncCounter();
            if (!pendingBattles.isEmpty() && System.nanoTime() >= retryAfter) flushBattles();
        } catch (Exception | LinkageError e) { warn("单词本充能暂未保存，点击遗物可重试。", e); retryAfter = System.nanoTime() + 1000000000L; }
    }
    RootTenEvent scheduledEvent() {
        try {
            if (game.player() == null) return null;
            prepare(); NotebookState book = NotebookState.of(run.state());
            if (!book.arrangementRolled) {
                JourneyRunSave.State next = run.copy(); NotebookState n = NotebookState.of(next);
                if (arrangementDecision == null) arrangementDecision = random.nextInt(100) < 80;
                n.arrangementRolled = true; n.arranged = arrangementDecision;
                if (n.acquired || n.eventRoom != null) n.encountered = true;
                run.commit(next); book = NotebookState.of(run.state());
            }
            String roomKey = RoomStudyController.roomKey(game.battleKey());
            if (!book.arranged || roomKey.equals(shownEventRoom) || book.encountered && !roomKey.equals(book.eventRoom)) return null;
            JourneyRunSave.State next = run.copy(); NotebookState n = NotebookState.of(next);
            n.encountered = true; n.eventRoom = RoomStudyController.roomKey(game.battleKey()); run.commit(next);
            RootTenEvent event = new RootTenEvent(); shownEventRoom = roomKey; return event;
        } catch (Exception | LinkageError e) { warn("根号10安排尚未保存，下个事件房将重试。", e); return null; }
    }
    void attach(RootTenEvent event) {
        try {
            prepare(); NotebookState book = NotebookState.of(run.state());
            if (!book.encountered) {
                JourneyRunSave.State next = run.copy(); NotebookState n = NotebookState.of(next);
                n.encountered = true; n.eventRoom = RoomStudyController.roomKey(game.battleKey()); run.commit(next); book = NotebookState.of(run.state());
            }
            if (book.acquired && (held() || book.grantRevision <= run.nativeRevision()))
                event.complete("你已经收下过这本单词本。 NL 似乎无穷无尽...");
        } catch (Exception e) { event.failed(); }
    }
    void take(RootTenEvent event) {
        try {
            if (game.player() == null) return;
            prepare();
            if (!NotebookState.of(run.state()).acquired) {
                JourneyRunSave.State next = run.copy(); NotebookState book = NotebookState.of(next);
                book.acquired = true; book.eventRoom = RoomStudyController.roomKey(game.battleKey()); book.grantRevision = next.revision + 1;
                book.goldReward = NotebookState.GOLD_REWARD;
                run.commit(next);
            }
            NotebookState book = NotebookState.of(run.state());
            applyGrant(book);
            String goldMessage = book.goldReward == 0 ? "" : game.hasRelic("Ectoplasm")
                ? " NL 灵外质阻止了压岁钱的金币奖励。" : " NL 你获得了" + book.goldReward + "压岁钱。";
            syncCounter(); event.complete("你获得了遗物：单词本。" + goldMessage + " NL NL 学了才知道（左键点击）。 NL 似乎无穷无尽... NL NL 初始0/5充能。背完一组或赢得战斗积攒充能后，左键点击遗物打开。长按词条可仅从本上隐藏，原有学习记录保留。");
        } catch (Exception | LinkageError e) { warn("单词本暂未领取完成。", e); event.failed(); }
    }
    /** Called INSIDE another controller's run transaction; no nested journal commits. */
    void credit(JourneyRunSave.State next, String token) throws Exception { NotebookState.of(next).group(token, held()); }
    void group(String token) throws Exception {
        if (game.player() == null) return;
        prepare(); if (NotebookState.of(run.state()).credited.contains("group:" + token)) return;
        JourneyRunSave.State next = run.copy(); credit(next, token); run.commit(next); syncCounter();
    }
    void postBattle(Object room) {
        try {
            if (game.player() == null) return;
            pendingBattles.put(game.battleKey(), victoryKind(room));
            if (!journalAvailable()) return;
            prepare(); flushBattles();
        }
        catch (Exception | LinkageError e) { warn("战斗充能暂未保存，将自动重试。", e); retryAfter = System.nanoTime() + 1000000000L; }
    }
    static int victoryKind(Object room) {
        for (Class<?> type = room.getClass(); type != null; type = type.getSuperclass())
            if (type.getSimpleName().equals("MonsterRoomBoss") || type.getSimpleName().equals("MonsterRoomElite")) return 1;
        try {
            Object group = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon").getMethod("getMonsters").invoke(null);
            for (Object monster : (Iterable<?>) group.getClass().getField("monsters").get(group)) {
                String type = String.valueOf(monster.getClass().getField("type").get(monster));
                if ("BOSS".equals(type) || "ELITE".equals(type)) return 1;
            }
        } catch (Exception ignored) {}
        return 0;
    }
    private void flushBattles() throws Exception {
        for (Iterator<Map.Entry<String,Integer>> it = pendingBattles.entrySet().iterator(); it.hasNext();) {
            Map.Entry<String,Integer> battle = it.next(); JourneyRunSave.State next = run.copy();
            if (NotebookState.of(next).victory(battle.getKey(), battle.getValue(), held())) run.commit(next);
            it.remove();
        }
        syncCounter(); status = "";
    }
    void open() {
        if (!ui.canOpenNotebook()) return;
        try {
            prepare(); if (!held()) return;
            flushBattles();
            if (!preferencesLoaded && !loadPreferences()) { ui.notebookLocked(); return; }
            if (charges() == 0) { status = "充能不足：需要1点，当前0/5。背完一组、击败Boss或精英，或再赢普通战斗来充能。"; ui.notebookLocked(); return; }
            List<NotebookCatalog.Entry> nextEntries = contents();
            JourneyRunSave.State next = run.copy(); NotebookState.of(next).spend(); run.commit(next);
            entries = nextEntries; status = ""; ui.showNotebook();
            // A counter repaint failure must not turn a successful debit into a second paid retry.
            try { syncCounter(); } catch (Exception e) { VocabularySpire.log("notebook counter", e); }
        } catch (Exception | LinkageError e) { warn("单词本尚未打开，未成功扣除充能时不会开启。请检查空间后重试。", e); ui.notebookLocked(); }
    }
    boolean hide(NotebookCatalog.Entry entry) {
        if (entry == null || !preferencesLoaded) return false;
        try {
            prepare();
            Set<String> next = new HashSet<String>(hidden); next.add(entry.key);
            List<NotebookCatalog.Entry> nextEntries = NotebookCatalog.fill(ui.course(), ui.progress(), next, random, entries);
            if (examContents()) {
                // Persist the ranking mode before the preference write: a successful hide
                // must never be undone by reloading the forced review list.
                JourneyRunSave.State ranked = run.copy(); NotebookState.of(ranked).ranked = true;
                run.commit(ranked);
            }
            ui.storage.saveNotebookHidden(next, hiddenScope); hidden = next; entries = nextEntries; status = ""; return true;
        } catch (Exception e) { warn("隐藏名单保存失败，词条尚未移除。请检查空间后重试。", e); return false; }
    }
    private void warn(String message, Throwable e) { status = message; ui.notice = message; VocabularySpire.log("notebook", e); }
}
