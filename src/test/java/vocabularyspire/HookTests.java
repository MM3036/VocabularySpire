package vocabularyspire;

import basemod.BaseMod;
import basemod.interfaces.*;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.helpers.input.InputHelper;
import com.megacrit.cardcrawl.relics.AbstractRelic;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

/** Actual BaseMod interfaces, fixture game objects; no game runtime is emulated. */
public final class HookTests {
    public static final class Player extends com.megacrit.cardcrawl.characters.AbstractPlayer {
        public int maxHealth = 80, currentHealth = 80, currentBlock;
        public int gold = 99;
        public boolean isDead, isDying;
        public void gainGold(int amount) { if (!hasRelic("Ectoplasm")) gold += amount; }
        public void decreaseMaxHealth(int amount) { maxHealth = Math.max(1, maxHealth - amount); currentHealth = Math.min(currentHealth, maxHealth); }
        public void loseBlock() { currentBlock = 0; }
        public void healthBarUpdatedEvent() {}
        public AbstractRelic getRelic(String id) { for(AbstractRelic relic:relics)if(id.equals(relic.relicId))return relic;return null; }
        public final RelicList relics = new RelicList();
        public int reorganized;
        public void reorganizeRelics() { reorganized++; }
        public String chosenClass = "IRONCLAD";
        public final Deck masterDeck = new Deck();
        public boolean hasRelic(String id) { return getRelic(id)!=null; }
    }
    public static final class PlainRelic extends AbstractRelic {
        public PlainRelic(String id){super(id,"circlet.png",RelicTier.SPECIAL,LandingSound.CLINK);}
        public String getUpdatedDescription(){return "fixture";}
        public AbstractRelic makeCopy(){return new PlainRelic(relicId);}
    }
    public static final class RelicList extends java.util.ArrayList<AbstractRelic> {
        public boolean add(String id) { AbstractRelic template=BaseMod.relics.get(id);return add(template==null?new PlainRelic(id):template.makeCopy()); }
    }
    public static final class Deck {
        public java.util.ArrayList<AbstractCard> group = new java.util.ArrayList<AbstractCard>();
        public int failAt=-1;
        public void addToTop(AbstractCard card){if(failAt>=0 && group.size()>=failAt)throw new IllegalStateException("fixture deck add");group.add(0,card);}
    }
    public static final class Room extends com.megacrit.cardcrawl.rooms.AbstractRoom {
        public int spawned;
        public AbstractRelic relic;
        public void spawnRelicAndObtain(float x, float y, AbstractRelic relic) { spawned++; this.relic = relic; }
    }
    private static int checks;
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        checks++;
    }
    private static Object get(Object object, String name) throws Exception {
        Class<?> type = object == null ? VocabularySpire.class : object.getClass();
        Field field = type.getDeclaredField(name); field.setAccessible(true); return field.get(object);
    }
    private static void selectOpening(Object instance,String choice) throws Exception {
        VocabularySpire.beforeUpdate();
        Overlay scopeUI=(Overlay)get(instance,"overlay");
        if(scopeUI.selectingScope()) { java.util.HashSet<String> ids=new java.util.HashSet<String>(); for(Chapter c:scopeUI.course().chapters)ids.add(c.id); ((JourneyController)get(instance,"journey")).selectScope(ids); }
        ChallengeController challenge=(ChallengeController)get(instance,"challenge");
        if(challenge.opening())challenge.choose(choice);
    }
    private static void recover(Overlay ui, String text) throws Exception {
        // These callback-isolation fixtures intentionally abandon a room;
        // real persisted room flows are exercised in RoomPenaltyTests.
        if (ui.rooms != null) {
            JourneyRunSave.State next = ui.journey.run.copy(); next.roomReview = null; ui.journey.run.commit(next); ui.rooms.reset();
        }
        ui.recover(text);
    }

    private static void vanillaRun(Overlay ui) throws Exception {
        ((EditRelicsSubscriber) BaseMod.subscriber).receiveEditRelics();
        ui.clearRelicNotices();
        java.util.Queue<?> notices = (java.util.Queue<?>) get(ui, "relicNotices");
        check(!BaseMod.relics.isEmpty(), "custom relic registry is populated for notification checks");
        for (AbstractRelic template : BaseMod.relics.values()) {
            if (!(template instanceof VocabularyRelic)) continue;
            int before = notices.size();
            AbstractRelic acquired = template.makeCopy();
            check(notices.size() == before, "relic previews do not queue acquisition notices");
            acquired.onEquip();
            acquired.onEquip();
            check(notices.size() == before + 1 && notices.contains(acquired.name),
                "every custom relic queues exactly one acquisition notice");
        }
        int beforeLoad = notices.size();
        CardCrawlGame.loadingSave = true;
        new RiverRelic().onEquip();
        CardCrawlGame.loadingSave = false;
        check(notices.size() == beforeLoad, "loading a relic does not repeat its acquisition notice");
        ui.clearRelicNotices();
        AbstractDungeon.node = new Object();
        AbstractDungeon.screen = AbstractDungeon.CurrentScreen.NONE;
        CardCrawlGame.mode = "CHAR_SELECT";
        ui.storage.gameMode(GameMode.LEARNING);
        ui.storage.reviewGuideSeen = false;
        Regression022.set(ui, "mode", Overlay.Mode.SETTINGS);
        OverlayTests.use(ui); OverlayTests.clickLabel("刷词模式");
        check(ui.storage.gameMode() == GameMode.REVIEW && ui.progress().reviewMode(), "middle position selects rapid study");
        Regression022.set(ui, "mode", Overlay.Mode.SETTINGS);
        OverlayTests.use(ui); OverlayTests.clickLabel("原版模式");
        check(ui.storage.gameMode() == GameMode.VANILLA && !ui.progress().reviewMode()
            && get(ui, "mode") == Overlay.Mode.MESSAGE && new Storage(ui.storage.directory).vanillaGuideSeen,
            "right position selects vanilla, shows onboarding and saves it");
        ((PreStartGameSubscriber)BaseMod.subscriber).receivePreStartGame();
        Player player = new Player();
        AbstractDungeon.player = player;
        CardCrawlGame.mode = "GAMEPLAY";
        java.util.ArrayList<String> startingRelics = new java.util.ArrayList<>();
        startingRelics.add("Burning Blood");
        ((PostCreateStartingRelicsSubscriber)BaseMod.subscriber).receivePostCreateStartingRelics(
            com.megacrit.cardcrawl.characters.AbstractPlayer.PlayerClass.IRONCLAD, startingRelics);
        check(startingRelics.equals(java.util.Collections.singletonList("Burning Blood"))
            && !ui.selectingScope(), "vanilla starts with native relics and native opening");
        Regression022.set(ui, "mode", Overlay.Mode.SETTINGS);
        OverlayTests.use(ui); OverlayTests.clickLabel("学习模式");
        check(ui.journey.vanilla() && ui.storage.gameMode() == GameMode.VANILLA, "vanilla cannot be switched mid-run");
        AbstractDungeon.actNum = 1;
        AbstractDungeon.floorNum = 2;
        Room first = new Room();
        first.phase = com.megacrit.cardcrawl.rooms.AbstractRoom.RoomPhase.COMBAT;
        AbstractDungeon.room = first;
        ui.storage.rooms = true;
        ui.storage.cards = true;
        ((OnStartBattleSubscriber)BaseMod.subscriber).receiveOnBattleStart(first);
        VocabularySpire.beforeUpdate();
        check(ui.rooms.ownsFlow(), "vanilla opens the normal room challenge (room=" + ui.rooms.review()
            + ", words=" + ui.course().totalWords + ", paused=" + ui.suspended
            + ", overlay=" + get(ui, "mode") + ", initialized=" + ui.journey.run.state().initialized
            + ", roomHookFailed=" + get(get(null, "instance"), "roomHookFailed") + ")");
        ui.rooms.start(2);
        ui.rooms.answer(false);
        ui.rooms.answer(false);
        ui.rooms.closeResult();
        check(player.currentHealth == 80 && player.maxHealth == 80 && ui.journey.run.state().pressure.isEmpty()
            && ui.journey.run.state().runFailures.values().stream().mapToInt(Integer::intValue).sum() == 2,
            "vanilla records wrong answers and preserves current and maximum health");
        ((OnCardUseSubscriber)BaseMod.subscriber).receiveCardUsed(new AbstractCard());
        check(get(ui, "mode") == Overlay.Mode.QUIZ, "vanilla retains card-triggered review");
        ui.recover("vanilla fixture");
        ((PostBattleSubscriber)BaseMod.subscriber).receivePostBattle(first);
        AbstractDungeon.actNum = 4;
        AbstractDungeon.floorNum = 51;
        Room fourth = new Room();
        fourth.phase = com.megacrit.cardcrawl.rooms.AbstractRoom.RoomPhase.COMBAT;
        AbstractDungeon.room = fourth;
        ((OnStartBattleSubscriber)BaseMod.subscriber).receiveOnBattleStart(fourth);
        VocabularySpire.beforeUpdate();
        check(!ui.journey.actPending() && first.rewards.isEmpty()
            && ui.journey.run.state().battlePressure == null && AbstractDungeon.actionManager.queue.isEmpty(),
            "vanilla skips cross-act exam, battle powers and exam rewards");
        check(VocabularySpire.scheduledNotebookEvent() == null
            && !VocabularySpire.interceptPlayerDeath(player)
            && !TurnCardLimitPatch.Prefix(new AbstractCard()).isPresent(),
            "vanilla skips forced events, revival and custom turn limits");
        VocabularySpire.enterRealm();
        check(((PostCampfireSubscriber)BaseMod.subscriber).receivePostCampfire(), "vanilla leaves the campfire action native");
        JourneyRunSave.State save = new com.google.gson.Gson().fromJson(
            new com.google.gson.Gson().toJson(ui.journey.run.onSave()), JourneyRunSave.State.class);
        CardCrawlGame.mode = "CHAR_SELECT";
        Regression022.set(ui, "mode", Overlay.Mode.SETTINGS);
        OverlayTests.use(ui); OverlayTests.clickLabel("学习模式");
        check(ui.storage.gameMode() == GameMode.LEARNING, "outside the run the right position cycles to learning");
        CardCrawlGame.loadingSave = true;
        ((PreStartGameSubscriber)BaseMod.subscriber).receivePreStartGame();
        ui.journey.run.onLoad(save);
        CardCrawlGame.loadingSave = false;
        CardCrawlGame.mode = "GAMEPLAY";
        VocabularySpire.beforeUpdate();
        check(ui.journey.vanilla() && !ui.selectingScope(), "continued vanilla save beats next-run preference");
        VocabularySpire.runEnded("失败或放弃");
        check(ui.journey.run.state().reportAsked && !ui.journey.run.state().missedWords.isEmpty(),
            "vanilla ends with the vocabulary report");
    }

    private static void legacyModeMigration(Path directory) throws Exception {
        Path settings = directory.resolve("settings.properties");
        check(new Storage(directory.toFile()).gameMode() == GameMode.LEARNING,
            "new settings default to learning");
        Files.write(settings, java.util.Collections.singletonList("reviewMode=true"));
        Storage legacy = new Storage(directory.toFile());
        check(legacy.gameMode() == GameMode.REVIEW, "old rapid-study setting migrates to review");
        legacy.save();
        check(new Storage(directory.toFile()).gameMode() == GameMode.REVIEW,
            "migrated mode survives restart");
        Files.write(settings, java.util.Collections.singletonList("reviewMode=false"));
        check(new Storage(directory.toFile()).gameMode() == GameMode.LEARNING,
            "old disabled rapid-study setting migrates to learning");
    }

    private static void regularModeSwitch(Overlay ui) throws Exception {
        CardCrawlGame.mode = "CHAR_SELECT";
        ui.storage.gameMode(GameMode.LEARNING);
        ((PreStartGameSubscriber)BaseMod.subscriber).receivePreStartGame();
        AbstractDungeon.player = new Player();
        CardCrawlGame.mode = "GAMEPLAY";
        ui.storage.reviewGuideSeen = true;
        ui.resumeRun();
        Regression022.set(ui, "mode", Overlay.Mode.SETTINGS);
        OverlayTests.use(ui); OverlayTests.clickLabel("刷词模式");
        check(ui.journey.run.gameMode() == GameMode.REVIEW && ui.progress().reviewMode(),
            "learning switches to review immediately in a run");
        OverlayTests.clickLabel("原版模式");
        check(ui.journey.run.gameMode() == GameMode.REVIEW, "vanilla choice is blocked during a review run");
        OverlayTests.use(ui); OverlayTests.clickLabel("学习模式");
        check(ui.journey.run.gameMode() == GameMode.LEARNING && !ui.progress().reviewMode(),
            "review returns directly to learning during a run");
    }

    private static void notebookGold(Overlay ui) throws Exception {
        CardCrawlGame.mode = "CHAR_SELECT";
        ((PreStartGameSubscriber)BaseMod.subscriber).receivePreStartGame();
        Player player = new Player();
        AbstractDungeon.player = player;
        AbstractDungeon.actNum = 1;
        AbstractDungeon.floorNum = 3;
        AbstractDungeon.room = new com.megacrit.cardcrawl.rooms.EventRoom();
        CardCrawlGame.mode = "GAMEPLAY";
        ui.journey.prepareRoom();
        ui.resumeRun();
        NotebookController notebook = ui.notebook;
        RootTenEvent event = new RootTenEvent();
        JourneyRunSave.State before = ui.journey.run.onSave();
        check(event.imageEventText.options.get(0).contains("获得20压岁钱"), "notebook choice shows the gold reward");
        event.buttonEffect(0);
        check(player.gold == 119 && player.hasRelic(NotebookRelic.ID) && notebook.charges() == 0,
            "notebook grant awards exactly twenty gold and a zero-charge relic");
        check(event.imageEventText.body.contains("获得了20压岁钱"), "result confirms the gold reward");
        event.buttonEffect(0);
        notebook.tick();
        check(player.gold == 119, "repeated button and update do not award more gold");
        JourneyRunSave.State after = ui.journey.run.onSave();
        ui.journey.run.onLoad(after);
        notebook.tick();
        check(player.gold == 119, "native save containing the reward does not re-grant gold");
        Player restored = new Player();
        AbstractDungeon.player = restored;
        ui.journey.run.onLoad(before);
        notebook.tick();
        notebook.tick();
        check(restored.gold == 119 && restored.hasRelic(NotebookRelic.ID),
            "stale native save recovers both journaled rewards once");
    }

    public static void main(String[] args) throws Exception {
        Regression022.init();
        Path directory = Files.createTempDirectory("vocabularyspire-vanilla-");
        String previousDirectory = System.getProperty("user.dir");
        try {
            legacyModeMigration(directory.resolve("legacy-config"));
            System.setProperty("user.dir", directory.toString());
            Storage fixture = new Storage(directory.resolve("VocabularySpire").toFile());
            fixture.installCourse(Regression022.course(23));
            VocabularySpire.initialize();
            ExamRewardType.VOCABULARY_SPIRE_EXAM = com.megacrit.cardcrawl.rewards.RewardItem.RewardType.VOCABULARY_SPIRE_EXAM;
            ((PostInitializeSubscriber) BaseMod.subscriber).receivePostInitialize();
            Overlay ui = (Overlay)get(get(null, "instance"), "overlay");
            try {
                ui.storage.guideSeen = true;
                ui.storage.updateNoticeVersion = UpdateNotice.VERSION;
                vanillaRun(ui);
                regularModeSwitch(ui);
                notebookGold(ui);
            } finally {
                ui.pronunciation.close();
            }
        } finally {
            System.setProperty("user.dir", previousDirectory);
            try (java.util.stream.Stream<Path> paths = Files.walk(directory)) {
                for (Path path : (Iterable<Path>)paths.sorted(Comparator.reverseOrder())::iterator) Files.delete(path);
            }
        }
        System.out.println("PASS: " + checks + " game-mode and notebook reward hook checks");
    }
    private static void actTransitions(Object instance, Overlay ui, PostUpdateSubscriber update, PostBattleSubscriber postBattle) throws Exception {
        ((PreStartGameSubscriber) BaseMod.subscriber).receivePreStartGame();
        AbstractDungeon.player = new Player(); AbstractDungeon.actNum = 1; AbstractDungeon.floorNum = 16;
        AbstractDungeon.room = new Room(); ui.storage.rooms = true;
        selectOpening(instance, ChallengeRelic.PIG);
        JourneyController journey = (JourneyController) get(instance, "journey");
        RoomStudyController rooms = (RoomStudyController) get(instance, "rooms");
        String key = ui.course().chapters.get(0).wordKey(0);
        for (int act = 1; act <= 3; act++) {
            AbstractDungeon.floorNum += 10;
            com.megacrit.cardcrawl.rooms.MonsterRoomBoss boss = new com.megacrit.cardcrawl.rooms.MonsterRoomBoss();
            AbstractDungeon.room = boss; update.receivePostUpdate();
            check(get(ui, "mode") == Overlay.Mode.ROOM_CHOICE, "normal boss entrance still has its room challenge in act " + act);
            rooms.start(1); rooms.answer(true); rooms.closeResult(); postBattle.receivePostBattle(boss);
            AbstractDungeon.floorNum++; AbstractDungeon.room = new com.megacrit.cardcrawl.rooms.TreasureRoomBoss();
            update.receivePostUpdate(); VocabularySpire.beforeUpdate();
            check(!rooms.ownsFlow() && get(ui, "mode") == Overlay.Mode.HIDDEN, "boss treasure opens without a post-boss challenge in act " + act);
            JourneyRunSave.State next = journey.run.copy(); next.roomReview = new RoomChallenge();
            next.roomReview.roomKey = act + ":" + AbstractDungeon.floorNum; next.pressure.put(key, 2); journey.run.commit(next);
            rooms.reset(); ui.enterRoom(); VocabularySpire.beforeUpdate();
            check(!rooms.ownsFlow() && get(ui, "mode") == Overlay.Mode.HIDDEN, "old boss-treasure challenge is neither entered nor resumed in act " + act);
            AbstractDungeon.actNum++; AbstractDungeon.floorNum++; AbstractDungeon.room = new com.megacrit.cardcrawl.rooms.EmptyRoom();
            update.receivePostUpdate(); VocabularySpire.beforeUpdate();
            ActReview review = journey.run.state().actReview;
            check(journey.actPending() && review.act == act + 1 && review.questions.size() == 1 && get(ui, "mode") == Overlay.Mode.ACT_REVIEW,
                    "the act transition opens the single pressure exam for act " + (act + 1));
            journey.answerAct(false); journey.closeActResult();
            next = journey.run.copy(); next.roomReview = new RoomChallenge(); next.roomReview.roomKey = (act + 1) + ":" + AbstractDungeon.floorNum; journey.run.commit(next);
            ui.enterRoom(); update.receivePostUpdate(); VocabularySpire.beforeUpdate(); update.receivePostUpdate(); VocabularySpire.beforeUpdate();
            check(!journey.actPending() && !rooms.ownsFlow() && get(ui, "mode") == Overlay.Mode.HIDDEN && journey.run.state().actReview.index == 1,
                    "new act origin skips fresh and saved challenges without repeating its exam in act " + (act + 1));
            AbstractDungeon.floorNum++; Room combat = new Room(); combat.phase = com.megacrit.cardcrawl.rooms.AbstractRoom.RoomPhase.COMBAT; AbstractDungeon.room = combat;
            ((OnStartBattleSubscriber) BaseMod.subscriber).receiveOnBattleStart(combat); update.receivePostUpdate();
            check(rooms.ownsFlow() && get(ui, "mode") == Overlay.Mode.ROOM_CHOICE, "the first selected combat room retains its normal challenge in act " + (act + 1));
            rooms.start(1); rooms.answer(true); rooms.closeResult(); VocabularySpire.beforeUpdate();
        }
        check(!(Boolean) get(instance, "failed") && journey.error() == null && rooms.error() == null, "all three act transitions keep their native hooks healthy");
    }
    public static final class SleepEffect { public boolean isDone; }
    public static void run() throws Exception {
        Path dir = Files.createTempDirectory("vocabularyspire-hooks-");
        String oldDirectory = System.getProperty("user.dir");
        try {
            System.setProperty("user.dir", dir.toString());
            VocabularySpire.initialize();
            check(BaseMod.subscriber != null, "subscribes to actual BaseMod ISubscriber type");
            check(BaseMod.subscriber.equals(BaseMod.subscriber) && !BaseMod.subscriber.equals(null), "subscriber identity");
            System.setProperty("vocabularyspire.test.gameReady", "true");
            ((EditStringsSubscriber) BaseMod.subscriber).receiveEditStrings();
            ((EditRelicsSubscriber) BaseMod.subscriber).receiveEditRelics();
            check(BaseMod.relicStrings.contains("四级的认可") && BaseMod.relics.containsKey(CET4ApprovalRelic.ID), "relic localized strings and library registration");
            check(BaseMod.relics.get(CET4ApprovalRelic.ID).makeCopy() instanceof CET4ApprovalRelic, "registered relic can be recreated from a normal game save");
            check(BaseMod.saveFields.containsKey("VocabularySpire:approval_earned"), "per-run award latch registered for normal save/load");
            java.util.ArrayList<String> starting=new java.util.ArrayList<String>();starting.add("Burning Blood");
            PostCreateStartingRelicsSubscriber startingHook=(PostCreateStartingRelicsSubscriber)BaseMod.subscriber;
            startingHook.receivePostCreateStartingRelics(com.megacrit.cardcrawl.characters.AbstractPlayer.PlayerClass.IRONCLAD,starting);
            startingHook.receivePostCreateStartingRelics(com.megacrit.cardcrawl.characters.AbstractPlayer.PlayerClass.IRONCLAD,starting);
            check(starting.size()==2 && starting.contains("Burning Blood") && starting.contains(StarterExamRelic.ID),"starting hook adds one learning relic while preserving character starter");
            ExamRewardType.VOCABULARY_SPIRE_EXAM = com.megacrit.cardcrawl.rewards.RewardItem.RewardType.VOCABULARY_SPIRE_EXAM;
            ((PostInitializeSubscriber) BaseMod.subscriber).receivePostInitialize();
            Object instance = get(null, "instance");
            Overlay overlay = (Overlay) get(instance, "overlay");
            overlay.storage.guideSeen = false;
            overlay.storage.save();
            check(overlay != null && !(Boolean) get(instance, "failed"), "post-initialize starts mod");
            CardCrawlGame.mode = "GAMEPLAY";
            AbstractDungeon.player = new Player(); AbstractDungeon.node = new Object(); AbstractDungeon.room = new Object();
            PostUpdateSubscriber update = (PostUpdateSubscriber) BaseMod.subscriber;
            OnCardUseSubscriber card = (OnCardUseSubscriber) BaseMod.subscriber;
            update.receivePostUpdate();
            check(VocabularySpire.beforeUpdate(), "new room pauses central game update");
            check(InputHelper.starts == 1 && InputHelper.ends == 1, "paused frame drains both input phases");
            ReviewQueue queue = (ReviewQueue) get(overlay, "queue");
            update.receivePostUpdate();
            check(queue.size() == 0, "same room is not repeatedly tested");
            card.receiveCardUsed(new AbstractCard()); card.receiveCardUsed(new AbstractCard());
            check(queue.size() == 0 && get(overlay, "mode").toString().equals("ROOM_CHOICE"), "room challenge choice is not bypassed by card callbacks");
            recover(overlay, "test"); overlay.suspended = false;
            card.receiveCardUsed(new AbstractCard()); card.receiveCardUsed(new AbstractCard());
            check(queue.size() == 1 && get(overlay, "mode").toString().equals("QUIZ"), "ordinary card uses still give an active quiz and queued event");
            recover(overlay, "test"); overlay.suspended = false;
            check(!VocabularySpire.beforeUpdate(), "cleared queue restores game updates");
            check(InputHelper.starts == 1 && InputHelper.ends == 1, "unpaused frame leaves normal input lifecycle to game");
            overlay.storage.cards = false; overlay.storage.rooms = true;
            card.receiveCardUsed(new AbstractCard());
            check(!VocabularySpire.beforeUpdate(), "card switch suppresses card-only events");
            AbstractDungeon.room = new Object(); update.receivePostUpdate();
            check(VocabularySpire.beforeUpdate(), "room switch still works with card switch off");
            recover(overlay, "test"); overlay.suspended = false;
            overlay.storage.cards = true; overlay.storage.rooms = false;
            AbstractDungeon.room = new Object(); update.receivePostUpdate();
            check(!VocabularySpire.beforeUpdate(), "room switch suppresses room events");
            card.receiveCardUsed(new AbstractCard());
            check(VocabularySpire.beforeUpdate(), "card switch still works with room switch off");
            check(!(Boolean) get(instance, "failed"), "all exercised callbacks remain healthy");
            recover(overlay, "done");

            MasterySession session = (MasterySession) get(overlay, "session");
            MasteryProgress progress = (MasteryProgress) get(overlay, "progress");
            Chapter first = session.course.chapters.get(0);
            for (int i = 0; i < 19; i++) for (int t = 0; t < 3; t++) progress.answer(first.wordKey(i), true);
            Room awardRoom = new Room(); AbstractDungeon.room = awardRoom; AbstractDungeon.player = new Player();
            update.receivePostUpdate();
            check(awardRoom.spawned == 0, "nineteen first-chapter words do not award relic");
            for (int t = 0; t < 3; t++) progress.answer(first.wordKey(19), true);
            overlay.storage.saveProgress(progress);
            update.receivePostUpdate();
            Player awarded=(Player)AbstractDungeon.player;
            check(awardRoom.spawned==0 && awarded.relics.size()==1 && awarded.hasRelic(CET4ApprovalRelic.ID),"whole first chapter upgrades the same learning slot to recognition");
            update.receivePostUpdate(); update.receivePostUpdate();
            check(awardRoom.spawned==0 && awarded.relics.size()==1,"repeated updates do not add more learning relics");
            ApprovalRunSave run = (ApprovalRunSave) BaseMod.saveFields.get("VocabularySpire:approval_earned");
            check(run.onSaveRaw().getAsBoolean(), "awarded latch serializes through actual CustomSavable default methods");
            Room loadedRoom = new Room(); AbstractDungeon.room = loadedRoom; AbstractDungeon.player = new Player();
            run.onLoadRaw(new com.google.gson.JsonPrimitive(true)); update.receivePostUpdate();
            check(loadedRoom.spawned==0 && ((Player)AbstractDungeon.player).relics.size()==1,"legacy recognition latch restores one evolving relic without extra reward objects");
            Room newRunRoom = new Room(); AbstractDungeon.room = newRunRoom; AbstractDungeon.player = new Player();
            run.onLoadRaw(null); update.receivePostUpdate();
            check(newRunRoom.spawned==0 && ((Player)AbstractDungeon.player).hasRelic(CET4ApprovalRelic.ID),"new run can restore its qualified evolving relic");
            Room alreadyOwnsRoom = new Room(); Player owner = new Player(); owner.relics.add(CET4ApprovalRelic.ID);
            AbstractDungeon.room = alreadyOwnsRoom; AbstractDungeon.player = owner; run.onLoad(null); update.receivePostUpdate();
            check(alreadyOwnsRoom.spawned == 0 && run.earned(), "existing native relic prevents duplicates");
            check(!(Boolean) get(instance, "approvalHookFailed"), "all exercised relic hooks remain healthy");

            // Native reward registration, inherited room fields, deck reflection, and POST_COMBAT saving.
            Course builtin = JourneyTests.course(1, 20);
            java.lang.reflect.Method install = Overlay.class.getDeclaredMethod("applyCourse", Course.class); install.setAccessible(true); install.invoke(overlay, builtin);
            for (int i = 0; i < 20; i++) for (int n = 0; n < 3; n++) progress.answer(builtin.chapters.get(0).wordKey(i), true);
            overlay.storage.saveProgress(progress); recover(overlay, "exam fixture");
            ((PreStartGameSubscriber) BaseMod.subscriber).receivePreStartGame();
            check(get(overlay,"mode")==Overlay.Mode.SCOPE && !overlay.storage.guideSeen,"actual new-run hook skips unread tour and opens scope directly");
            Room battleRoom = new Room(); Player examPlayer = new Player(); examPlayer.relics.add(CET4ApprovalRelic.ID);
            examPlayer.masterDeck.group.add(ExamTests.card("Strike", 6, -1));
            AbstractDungeon.room = battleRoom; AbstractDungeon.player = examPlayer; AbstractDungeon.floorNum = 4;
            selectOpening(instance,ChallengeRelic.PIG);
            PostBattleSubscriber postBattle = (PostBattleSubscriber) BaseMod.subscriber;
            postBattle.receivePostBattle(battleRoom); postBattle.receivePostBattle(battleRoom);
            check(battleRoom.rewards.size() == 1 && battleRoom.rewards.get(0) instanceof ExamReward, "postbattle adds one optional native reward per battle");
            ExamReward reward = (ExamReward) battleRoom.rewards.get(0);
            com.megacrit.cardcrawl.rewards.RewardSave rewardSave = BaseMod.rewardSaves.get(reward.type).onSave(reward);
            ExamReward loadedReward = (ExamReward) BaseMod.rewardLoads.get(reward.type).onLoad(rewardSave);
            check(reward.battleKey.equals(loadedReward.battleKey) && rewardSave.type.equals(reward.type.toString()), "reward serializes battle identity through registered BaseMod callbacks");
            check(!loadedReward.claimReward(), "native reward opens exam without consumption before completion");
            check(VocabularySpire.beforeUpdate(), "exam freezes native update and flushes pending POST_COMBAT snapshot");
            check(com.megacrit.cardcrawl.saveAndContinue.SaveAndContinue.saves > 0
                    && com.megacrit.cardcrawl.saveAndContinue.SaveAndContinue.last.exam.getAsJsonObject().get("exam") != null, "reflection invokes native SaveFile constructor and SaveAndContinue.save with custom state");
            ExamController exams = (ExamController) get(instance, "exams");
            exams.selectCard(0); VocabularySpire.beforeUpdate(); exams.selectStat("DAMAGE"); VocabularySpire.beforeUpdate();
            for (int i = 0; i < 20; i++) exams.answer(true);
            int expected = 6 + ExamRules.outcome(20, exams.exam().roll);
            check(ExamCards.value(examPlayer.masterDeck.group.get(0), "DAMAGE") == expected, "native integration changes selected deck card after exactly twenty answers");
            ExamRunSave examRun = (ExamRunSave) BaseMod.saveFields.get("VocabularySpire:exam_run");
            com.google.gson.JsonElement raw = examRun.onSaveRaw();
            ((PreStartGameSubscriber) BaseMod.subscriber).receivePreStartGame(); selectOpening(instance,ChallengeRelic.PIG); examRun.onLoadRaw(raw);
            VocabularySpire.beforeUpdate();
            check(exams.ownsFlow() && ExamCards.value(examPlayer.masterDeck.group.get(0), "DAMAGE") == expected, "native CustomSavable default methods resume result without applying twice");
            exams.closeResult();
            Room laterBattle = new Room(); AbstractDungeon.room = laterBattle; AbstractDungeon.floorNum++;
            postBattle.receivePostBattle(laterBattle);
            check(laterBattle.rewards.size() == 1, "next battle offers a new exam");
            Player noApproval = new Player(); AbstractDungeon.player = noApproval;
            Room denied = new Room(); postBattle.receivePostBattle(denied);
            check(denied.rewards.isEmpty(), "no exam reward without recognition relic");
            check(!(Boolean) get(instance, "failed"), "native exam integration remains healthy");

            ((PreStartGameSubscriber) BaseMod.subscriber).receivePreStartGame();
            recover(overlay, "native death integration");overlay.suspended=false;
            Player blessed=new Player();blessed.relics.add(MilestoneRelic.id(4));
            AbstractDungeon.player=blessed;AbstractDungeon.room=new Room();AbstractDungeon.floorNum=10;
            selectOpening(instance,ChallengeRelic.PIG);
            JourneyTests.master(progress,builtin,4);overlay.storage.saveProgress(progress);
            VocabularySpire.beforeUpdate();blessed.currentHealth=0;
            int deathsBefore=com.megacrit.cardcrawl.screens.DeathScreen.constructed;
            check(VocabularySpire.interceptPlayerDeath(blessed),"native lethal gate starts vocabulary boss with blessing");
            check(blessed.currentHealth==1 && !blessed.isDead && com.megacrit.cardcrawl.screens.DeathScreen.constructed==deathsBefore,"death UI is held before native death screen/metrics");
            check(VocabularySpire.holdPlayerDamage(blessed) && VocabularySpire.beforeUpdate(),"same-frame follow-up damage and game update remain blocked");
            JourneyController nativeJourney=(JourneyController)get(instance,"journey");
            int total=nativeJourney.death().questions.size();check(total>=80,"native vocabulary boss uses all mastered imported words");
            for(int q=0;q<total;q++)nativeJourney.answerDeath(true);
            nativeJourney.finishDeath();
            check(blessed.currentHealth==blessed.maxHealth*30/100 && !VocabularySpire.interceptPlayerDeath(blessed),"native perfect review restores thirty percent once per run");
            check(!VocabularySpire.holdPlayerDamage(blessed),"damage unblocks after review settlement");

            ((PreStartGameSubscriber)BaseMod.subscriber).receivePreStartGame();
            AbstractDungeon.floorNum=12;Player scrollPlayer=new Player();scrollPlayer.relics.add("Burning Blood");scrollPlayer.relics.add(new StarterExamRelic());
            AbstractDungeon.player=scrollPlayer;AbstractDungeon.room=new Room();overlay.storage.rooms=true;
            VocabularySpire.beforeUpdate();update.receivePostUpdate();
            Overlay scopeUI=(Overlay)get(instance,"overlay");
        if(scopeUI.selectingScope()) { java.util.HashSet<String> ids=new java.util.HashSet<String>(); for(Chapter c:scopeUI.course().chapters)ids.add(c.id); ((JourneyController)get(instance,"journey")).selectScope(ids); }
        ChallengeController challenge=(ChallengeController)get(instance,"challenge");
            VocabularySpire.beforeUpdate();
            check(challenge.opening() && get(overlay,"mode").toString().equals("CHALLENGE"),"opening selection precedes first room challenge");
            challenge.choose(ChallengeRelic.SCROLL);update.receivePostUpdate();
            check(get(overlay,"mode").toString().equals("ROOM_CHOICE"),"first room challenge is preserved after opening choice");
            check(scrollPlayer.hasRelic(ChallengeRelic.SCROLL_ID) && scrollPlayer.hasRelic("Burning Blood") && LearningRelics.stage(scrollPlayer)==0,"mode relic coexists with original and evolving relics");
            check(scrollPlayer.masterDeck.group.size()==1 && !scrollPlayer.masterDeck.group.get(0).upgraded,"scroll starts with one unupgraded Blade Dance");
            scrollPlayer.relics.add(new LessonRelic(LessonRelic.GUIDE));
            recover(overlay, "native rest fixture");overlay.storage.rooms=false;scrollPlayer.currentHealth=10;
            SleepEffect sleep=new SleepEffect();CampfireRestPatch.Postfix(sleep);
            check(challenge.review()==null,"sleep hook waits for native healing to complete");
            scrollPlayer.currentHealth=34;sleep.isDone=true;CampfireRestPatch.Postfix(sleep);
            check(challenge.review()!=null && challenge.review().stage.equals("PROMPT") && scrollPlayer.currentHealth==34,"finished rest offers optional extra words after healing");
            CampfireRestPatch.Postfix(sleep);challenge.startReview();java.util.Properties beforeExtra=progress.properties();
            for(int i=0;i<15;i++)challenge.answer(false);
            check(progress.properties().equals(beforeExtra) && scrollPlayer.currentHealth==34 && scrollPlayer.maxHealth==80,"native protected review leaves all word stats and health unchanged for misses");
            challenge.closeResult();SleepEffect duplicate=new SleepEffect();duplicate.isDone=true;CampfireRestPatch.Postfix(duplicate);
            check(challenge.review().stage.equals("DONE"),"same rest room cannot be replayed for another batch");

            check(BaseMod.events.containsKey(VocabularyLessonEvent.ID) && BaseMod.events.get(VocabularyLessonEvent.ID).eventType==basemod.eventUtil.EventUtils.EventType.NORMAL,"new lesson is registered in normal question-mark event pool");
            ((PreStartGameSubscriber)BaseMod.subscriber).receivePreStartGame();
            AbstractDungeon.actNum=1;AbstractDungeon.floorNum=15;Player goddessPlayer=new Player();goddessPlayer.currentHealth=53;
            AbstractDungeon.player=goddessPlayer;AbstractDungeon.room=new com.megacrit.cardcrawl.rooms.EventRoom();selectOpening(instance,ChallengeRelic.PIG);
            int goddessMaxBefore=goddessPlayer.maxHealth, goddessHpBefore=goddessPlayer.currentHealth;
            check(goddessMaxBefore==90 && goddessHpBefore==53,"pig opening applies its ten max HP before the lesson event");
            VocabularyLessonEvent goddessEvent=new VocabularyLessonEvent();java.lang.reflect.Method eventButton=VocabularyLessonEvent.class.getDeclaredMethod("buttonEffect",int.class);eventButton.setAccessible(true);
            check(goddessEvent.imageEventText.body.contains(VocabularyLessonEvent.INTRO) && goddessEvent.imageEventText.options.size()==2,"native question event presents exact lesson text and two choices");
            eventButton.invoke(goddessEvent,1);VocabularySpire.beforeUpdate();
            check(goddessPlayer.hasRelic(LessonRelic.GUIDE_ID) && goddessPlayer.currentHealth==goddessHpBefore && goddessPlayer.maxHealth==goddessMaxBefore && !overlay.lesson.ownsFlow(),"goddess option grants manual without health mutation or exam");
            eventButton.invoke(goddessEvent,0);check(goddessEvent.mapOpened,"completed native event can leave through map");
            AbstractDungeon.floorNum=16;AbstractDungeon.room=new Room();SleepEffect guideSleep=new SleepEffect();guideSleep.isDone=true;CampfireRestPatch.Postfix(guideSleep);
            check(challenge.review()!=null && challenge.review().stage.equals("PROMPT") && goddessPlayer.hasRelic(ChallengeRelic.PIG_ID),"manual grants protected rest review even on pig route");challenge.declineReview();

            ((PreStartGameSubscriber)BaseMod.subscriber).receivePreStartGame();
            AbstractDungeon.floorNum=20;Player grandpaPlayer=new Player();grandpaPlayer.currentHealth=53;AbstractDungeon.player=grandpaPlayer;AbstractDungeon.room=new com.megacrit.cardcrawl.rooms.EventRoom();selectOpening(instance,ChallengeRelic.PIG);
            int grandpaMaxBefore=grandpaPlayer.maxHealth, grandpaHpBefore=grandpaPlayer.currentHealth;
            VocabularyLessonEvent grandpaEvent=new VocabularyLessonEvent();eventButton.invoke(grandpaEvent,0);
            LessonController nativeLesson=(LessonController)get(instance,"lesson");
            check(grandpaPlayer.hasRelic(LessonRelic.SPA_ID) && nativeLesson.ownsFlow() && VocabularySpire.beforeUpdate(),"grandpa option starts mandatory native event exam immediately");
            for(int q=0;q<10;q++)nativeLesson.answer(true);check(nativeLesson.session().stage.equals("BREAK"),"native first round has exactly ten words");
            nativeLesson.secondRound();for(int q=0;q<10;q++)nativeLesson.answer(false);nativeLesson.finish();
            check(nativeLesson.session().correct==10 && grandpaPlayer.currentHealth==grandpaHpBefore && grandpaPlayer.maxHealth==grandpaMaxBefore,"native combined score of ten has no aggregate reward or penalty");
            check(grandpaEvent.imageEventText.body.contains("不奖不罚") && grandpaEvent.imageEventText.options.size()==1,"native event displays combined result and exit");

            ((PreStartGameSubscriber) BaseMod.subscriber).receivePreStartGame();
            AbstractDungeon.actNum=1;AbstractDungeon.floorNum=17;Player bossScrollPlayer=new Player();AbstractDungeon.player=bossScrollPlayer;
            com.megacrit.cardcrawl.rooms.MonsterRoomBoss firstBoss=new com.megacrit.cardcrawl.rooms.MonsterRoomBoss();AbstractDungeon.room=firstBoss;
            selectOpening(instance,ChallengeRelic.SCROLL);JourneyTests.master(progress,builtin,4);overlay.storage.saveProgress(progress); JourneyRunSave.State qualified=nativeJourney.run.copy();qualified.extraReviews=15;nativeJourney.run.commit(qualified);AbstractDungeon.actNum=2;
            postBattle.receivePostBattle(firstBoss);int withWrist=bossScrollPlayer.relics.size();postBattle.receivePostBattle(firstBoss);
            check(bossScrollPlayer.hasRelic("WristBlade") && bossScrollPlayer.relics.size()==withWrist,"real post-battle hook grants one native WristBlade with fifteen extra reviews in act two");
            check(nativeJourney.run.state().wristBladeDone && bossScrollPlayer.hasRelic(ChallengeRelic.SCROLL_ID),"scroll bonus journal coexists with normal battle rewards");

            actTransitions(instance, overlay, update, postBattle);

            // New notebook uses the actual BaseMod normal-event, inventory and battle subscribers.
            ((PreStartGameSubscriber) BaseMod.subscriber).receivePreStartGame();
            overlay.storage.rooms=false;overlay.storage.healthRules.penaltyHp=0;AbstractDungeon.isScreenUp=false;
            AbstractDungeon.actNum=1;AbstractDungeon.floorNum=30;AbstractDungeon.monsters.monsters.clear();
            Player notebookPlayer=new Player();AbstractDungeon.player=notebookPlayer;AbstractDungeon.room=new com.megacrit.cardcrawl.rooms.EventRoom();
            selectOpening(instance,ChallengeRelic.PIG);recover(overlay,"notebook hook fixture");
            check(BaseMod.relics.get(NotebookRelic.ID).makeCopy() instanceof NotebookRelic && BaseMod.relicStrings.contains("似乎无穷无尽"),"notebook library, flavor and native save recreation");
            check(!BaseMod.events.containsKey(RootTenEvent.ID),"root-ten event uses its single-run scheduler, not the normal random pool");
            RootTenEvent rootTen=new RootTenEvent();java.lang.reflect.Method notebookButton=RootTenEvent.class.getDeclaredMethod("buttonEffect",int.class);notebookButton.setAccessible(true);
            check(rootTen.title.equals("我不要做一滩根号10") && rootTen.image.equals("vocabularyspire/images/root10.jpg") && rootTen.imageEventText.options.size()==2,"exact event title, compressed image and obtain/leave choices");
            notebookButton.invoke(rootTen,0);notebookButton.invoke(rootTen,0);
            NotebookController nativeNotebook=(NotebookController)get(instance,"notebook");
            check(notebookPlayer.hasRelic(NotebookRelic.ID) && nativeNotebook.charges()==0 && rootTen.mapOpened,"event click receives notebook at zero charge; next click leaves through map");
            Room ordinaryA=new Room();AbstractDungeon.room=ordinaryA;AbstractDungeon.floorNum=31;postBattle.receivePostBattle(ordinaryA);postBattle.receivePostBattle(ordinaryA);
            check(nativeNotebook.charges()==0,"ordinary victory counts only once even with repeated native callback");
            Room ordinaryB=new Room();AbstractDungeon.room=ordinaryB;AbstractDungeon.floorNum=32;postBattle.receivePostBattle(ordinaryB);
            check(nativeNotebook.charges()==1,"real post-battle subscriber awards after two ordinary wins");
            com.megacrit.cardcrawl.rooms.MonsterRoomElite elite=new com.megacrit.cardcrawl.rooms.MonsterRoomElite();AbstractDungeon.room=elite;AbstractDungeon.floorNum=33;postBattle.receivePostBattle(elite);
            check(nativeNotebook.charges()==2 && notebookPlayer.getRelic(NotebookRelic.ID).counter==2,"elite victory adds one and refreshes native relic counter");
            OverlayTests.use(overlay);OverlayTests.clickLabel("单词本遗物");
            check(get(overlay,"mode").toString().equals("NOTEBOOK") && nativeNotebook.charges()==1,"actual registered relic hitbox left-click opens notebook and spends one");OverlayTests.back();
            Chapter pc=builtin.chapters.get(0);for(int w=0;w<Math.min(10,pc.words.size());w++)for(int n=0;n<4;n++)progress.answer(pc.wordKey(w),false);
            nativeJourney.afterGrade();
            Room pressureRoom=new Room();pressureRoom.phase=com.megacrit.cardcrawl.rooms.AbstractRoom.RoomPhase.COMBAT;AbstractDungeon.room=pressureRoom;
            AbstractDungeon.monsters.monsters.add(new com.megacrit.cardcrawl.monsters.MonsterGroup.Monster("fixture enemy"));AbstractDungeon.actionManager.queue.clear();
            ((OnStartBattleSubscriber)BaseMod.subscriber).receiveOnBattleStart(pressureRoom);update.receivePostUpdate();
            check(AbstractDungeon.actionManager.queue.size()==4,"real BaseMod on-start-battle subscriber enqueues the four mod contributions once");
            AbstractDungeon.monsters.monsters.clear();AbstractDungeon.actionManager.queue.clear();

            // River battle gate and realm campfire through actual registered subscribers.
            ((PreStartGameSubscriber)BaseMod.subscriber).receivePreStartGame();recover(overlay,"river hook fixture");
            Course riverCourse=JourneyTests.course(17,1);install.invoke(overlay,riverCourse);
            Player riverPlayer=new Player();AbstractDungeon.player=riverPlayer;AbstractDungeon.actNum=3;AbstractDungeon.floorNum=47;AbstractDungeon.room=new Room();AbstractDungeon.node=new RiverRealmTests.Node(13);
            overlay.storage.rooms=false;selectOpening(instance,ChallengeRelic.PIG);
            JourneyTests.master(progress,riverCourse,16);overlay.storage.saveProgress(progress);VocabularySpire.beforeUpdate();
            RiverRealmController nativeRiver=(RiverRealmController)get(instance,"riverRealm");
            check(riverPlayer.hasRelic(RiverRelic.ID)&&riverPlayer.getRelic(RiverRelic.ID).counter==1&&LearningRelics.stage(riverPlayer)==9,"real update awards independent river with one initial charge at >=13 groups");
            check(BaseMod.relics.get(RiverRelic.ID).makeCopy() instanceof RiverRelic&&BaseMod.relics.get(RealmRelic.ID).makeCopy() instanceof RealmRelic&&BaseMod.relicStrings.contains("逆流河是没有尽头的，这是一种绝望"),"new relic library, save recreation and exact flavor");
            Room riverBattle=new Room();riverBattle.phase=com.megacrit.cardcrawl.rooms.AbstractRoom.RoomPhase.COMBAT;AbstractDungeon.room=riverBattle;AbstractDungeon.actionManager.queue.clear();
            ((OnStartBattleSubscriber)BaseMod.subscriber).receiveOnBattleStart(riverBattle);
            check(nativeRiver.ownsFlow()&&VocabularySpire.beforeUpdate()&&nativeRiver.review().questions.size()==10,"on-start subscriber gates native game update for ten-word check");
            int riverMaxBefore=riverPlayer.maxHealth, riverHpBefore=riverPlayer.currentHealth;
            int queuedBefore=AbstractDungeon.actionManager.queue.size();card.receiveCardUsed(new AbstractCard());OverlayTests.use(overlay);OverlayTests.back();
            check(get(overlay,"mode").toString().equals("RIVER_CHECK"),"card events and BACK cannot replace mandatory review");
            while(!nativeRiver.review().finished()){OverlayTests.clickLabel("揭晓中文");OverlayTests.clickLabel("记住了");}
            check(AbstractDungeon.actionManager.queue.size()==queuedBefore&&riverPlayer.maxHealth==riverMaxBefore&&riverPlayer.currentHealth==riverHpBefore,"native review waits for result acknowledgement and leaves health unchanged");
            OverlayTests.clickLabel("结算完毕，开始战斗");
            check(AbstractDungeon.actionManager.queue.size()==queuedBefore+1&&!nativeRiver.ownsFlow(),"result closing release queues one dex action then restores gameplay");
            ((OnStartBattleSubscriber)BaseMod.subscriber).receiveOnBattleStart(riverBattle);VocabularySpire.beforeUpdate();
            check(AbstractDungeon.actionManager.queue.size()==queuedBefore+1,"same native room callback cannot stack dex or re-open review");
            AbstractDungeon.map.clear();for(int i=0;i<15;i++)AbstractDungeon.map.add(new java.util.ArrayList<Object>());
            AbstractDungeon.node=new RiverRealmTests.Node(14);AbstractDungeon.floorNum=48;com.megacrit.cardcrawl.rooms.RestRoom realmRest=new com.megacrit.cardcrawl.rooms.RestRoom();AbstractDungeon.room=realmRest;
            java.util.ArrayList<com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption> fireOptions=new java.util.ArrayList<com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption>();
            for(AbstractRelic relic:riverPlayer.relics)relic.addCampfireOption(fireOptions);
            check(fireOptions.size()==1,"actual native relic inventory adds one final-campfire entrance");
            RealmCampfireOption realmOption=(RealmCampfireOption)fireOptions.get(0);
            for(boolean before:new boolean[]{false,true}){
                realmOption.selectionBeforeUse=before;realmOption.clicked=true;realmOption.update();
                check(VocabularySpire.beforeUpdate()&&get(overlay,"mode").toString().equals("REALM")&&!realmRest.campfireUI.somethingSelected,"realm is modal and does not consume fire for either selection ordering");
                OverlayTests.clickLabel("返回火堆");check(!nativeRiver.ownsFlow()&&!realmRest.campfireUI.somethingSelected,"return preserves the unspent native campfire");
            }
            check(riverPlayer.hasRelic(RealmRelic.ID)&&riverPlayer.hasRelic(RiverRelic.ID)&&LearningRelics.stage(riverPlayer)==9,"sixteen-group reward keeps three independent relics");
            check(((PostCampfireSubscriber)BaseMod.subscriber).receivePostCampfire(),"later genuine fire action has no stale veto");
            AbstractDungeon.map.clear();AbstractDungeon.monsters.monsters.clear();AbstractDungeon.actionManager.queue.clear();

            // A pre-heart victory callback must leave the run alive for the act-four exam.
            ((PreStartGameSubscriber) BaseMod.subscriber).receivePreStartGame();
            Course fourthCourse=JourneyTests.course(1,3);install.invoke(overlay,fourthCourse);
            AbstractDungeon.actNum=3;AbstractDungeon.floorNum=50;AbstractDungeon.node=new Object();AbstractDungeon.screen=AbstractDungeon.CurrentScreen.NONE;AbstractDungeon.isScreenUp=false;
            Player winner=new Player();AbstractDungeon.player=winner;AbstractDungeon.room=new Room();overlay.storage.rooms=false;selectOpening(instance,ChallengeRelic.PIG);
            JourneyRunSave.State pressureBeforeFourth=nativeJourney.run.copy();
            pressureBeforeFourth.pressure.put(fourthCourse.chapters.get(0).wordKey(0),2);pressureBeforeFourth.pressure.put(fourthCourse.chapters.get(0).wordKey(1),3);nativeJourney.run.commit(pressureBeforeFourth);
            HeartVictoryPatch.Postfix();
            check(!nativeJourney.terminal()&&nativeJourney.run.state().endReason==null&&!nativeJourney.run.state().reportAsked,"act-three victory callback cannot end the run or prompt for a report before act four");
            com.evacipated.cardcrawl.modthespire.lib.SpirePatch victoryPatch=HeartVictoryPatch.class.getAnnotation(com.evacipated.cardcrawl.modthespire.lib.SpirePatch.class);
            check("update".equals(victoryPatch.method()),"victory fallback runs when the screen updates rather than during early construction");
            AbstractDungeon.actNum=4;AbstractDungeon.floorNum=51;overlay.storage.rooms=true;
            Room shieldRoom=new Room();shieldRoom.phase=com.megacrit.cardcrawl.rooms.AbstractRoom.RoomPhase.COMBAT;AbstractDungeon.room=shieldRoom;
            AbstractDungeon.monsters.monsters.add(new com.megacrit.cardcrawl.monsters.MonsterGroup.Monster("SpireShield"));
            ((OnStartBattleSubscriber)BaseMod.subscriber).receiveOnBattleStart(shieldRoom);
            check(nativeJourney.actPending()&&nativeJourney.run.state().actReview.act==4&&get(overlay,"mode").toString().equals("ACT_REVIEW")&&AbstractDungeon.actionManager.queue.isEmpty(),"native third-to-fourth battle waits for the cross-act exam before room review or enemy buffs");
            nativeJourney.answerAct(true);nativeJourney.answerAct(true);VocabularySpire.beforeUpdate();
            check(nativeJourney.actPending() && nativeJourney.run.state().actReview.resultPending && AbstractDungeon.actionManager.queue.isEmpty(),"native battle and enemy buffs remain blocked until the cross-act result is acknowledged");
            nativeJourney.closeActResult();VocabularySpire.beforeUpdate();
            RoomStudyController fourthRooms=(RoomStudyController)get(instance,"rooms");
            check(!nativeJourney.actPending()&&fourthRooms.ownsFlow()&&"CHOICE".equals(fourthRooms.review().stage),"act-four cross-act completion proceeds to the room challenge");
            fourthRooms.start(10);for(int i=0;i<10;i++)fourthRooms.answer(i<5);fourthRooms.closeResult();VocabularySpire.beforeUpdate();
            EnemyPressure fourthPressure=(EnemyPressure)get(instance,"enemyPressure");EnemyPressure.Snapshot fourthSnapshot=fourthPressure.snapshot();
            check(fourthSnapshot!=null&&fourthSnapshot.plated==5&&fourthSnapshot.metallicize==5&&fourthSnapshot.regeneration==5&&fourthSnapshot.strength==1&&fourthSnapshot.cardLimit==6,"native act-four battle freezes the completed five-of-ten challenge reductions and six-card limit");
            check(AbstractDungeon.actionManager.queue.size()==4,"act-four enemy powers enqueue after both required reviews");
            for(int i=0;i<4;i++)check(((com.megacrit.cardcrawl.actions.common.ApplyPowerAction)AbstractDungeon.actionManager.queue.get(i)).amount==new int[]{5,5,1,5}[i],"act-four native power action amount "+i);
            JourneyRunSave.State fourthSaved=new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(nativeJourney.run.onSave()),JourneyRunSave.State.class);
            check(fourthSaved.battlePressure.cardLimit==6&&fourthSaved.battlePressure.plated==5,"saved act-four battle snapshot retains the turn limit and reduced powers");
            AbstractCard limitedCard=new AbstractCard();com.megacrit.cardcrawl.actions.GameActionManager.cardsPlayedThisTurn.clear();
            for(int i=0;i<5;i++)com.megacrit.cardcrawl.actions.GameActionManager.cardsPlayedThisTurn.add(new AbstractCard());
            check(!TurnCardLimitPatch.Prefix(limitedCard).isPresent(),"five correct answers permit the sixth card this turn");
            com.megacrit.cardcrawl.actions.GameActionManager.cardsPlayedThisTurn.add(new AbstractCard());
            check(TurnCardLimitPatch.Prefix(limitedCard).isPresent()&&limitedCard.cantUseMessage.contains("6"),"reaching the six-card limit rejects another card with the correct message");
            com.megacrit.cardcrawl.actions.GameActionManager.cardsPlayedThisTurn.clear();
            check(!TurnCardLimitPatch.Prefix(limitedCard).isPresent(),"native next-turn played-card reset permits cards again");
            ((OnStartBattleSubscriber)BaseMod.subscriber).receiveOnBattleStart(shieldRoom);VocabularySpire.beforeUpdate();
            check(!nativeJourney.actPending()&&AbstractDungeon.actionManager.queue.size()==4,"repeated fourth-act battle callback does not recreate the exam or stack powers");
            shieldRoom.phase=com.megacrit.cardcrawl.rooms.AbstractRoom.RoomPhase.COMPLETE;AbstractDungeon.actionManager.queue.clear();AbstractDungeon.monsters.monsters.clear();
            AbstractDungeon.floorNum=55;com.megacrit.cardcrawl.monsters.MonsterGroup.Monster heart=new com.megacrit.cardcrawl.monsters.MonsterGroup.Monster("CorruptHeart");AbstractDungeon.monsters.monsters.add(heart);
            Room heartRoom=new Room();heartRoom.phase=com.megacrit.cardcrawl.rooms.AbstractRoom.RoomPhase.COMBAT;AbstractDungeon.room=heartRoom;
            HeartVictoryPatch.Postfix();
            check(!nativeJourney.terminal()&&!nativeJourney.run.state().reportAsked&&!nativeJourney.run.state().heartKilled,"even in act four a living heart cannot trigger the victory report");
            heart.isDying=true;heartRoom.phase=com.megacrit.cardcrawl.rooms.AbstractRoom.RoomPhase.COMPLETE;
            postBattle.receivePostBattle(heartRoom);
            check(nativeJourney.terminal() && "胜利".equals(nativeJourney.run.state().endReason),"post-heart battle callback ends learning before VictoryScreen callback");
            HeartVictoryPatch.Postfix();
            check(overlay.storage.hasAchievement() && nativeJourney.run.state().heartKilled,"defeated-heart post-battle and victory-update callbacks award the persistent achievement");
            check(heartRoom.rewards.isEmpty(),"heart victory goes to final ending without a new optional exam");
            nativeJourney.reportDecision(false);
            ((OnStartBattleSubscriber)BaseMod.subscriber).receiveOnBattleStart(heartRoom);
            update.receivePostUpdate(); card.receiveCardUsed(new AbstractCard());
            check(!VocabularySpire.beforeUpdate() && get(overlay,"mode").toString().equals("HIDDEN"),"late room, battle and card hooks after declining final report cannot block victory");
            check(!VocabularySpire.beginExam("4:55:CorruptHeart"),"ending rejects a stale optional exam reward");
            winner.currentHealth=0;
            check(VocabularySpire.interceptPlayerDeath(winner) && AbstractDungeon.screen==AbstractDungeon.CurrentScreen.VICTORY && !winner.isDead,"post-heart death route preserves final victory");
            check(!(Boolean)get(instance,"failed"),"milestone/death/victory native integration remains healthy");
        } finally {
            System.setProperty("user.dir", oldDirectory);
            com.megacrit.cardcrawl.actions.GameActionManager.cardsPlayedThisTurn.clear();
            try (java.util.stream.Stream<Path> paths = Files.walk(dir)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> { try { Files.delete(path); } catch (IOException e) { throw new RuntimeException(e); } });
            }
        }
        System.out.println("PASS: " + checks + " hook integration checks (real BaseMod interfaces, game fixtures)");
    }
}
