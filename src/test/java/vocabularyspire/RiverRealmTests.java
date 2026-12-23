package vocabularyspire;

import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.rooms.*;
import com.megacrit.cardcrawl.relics.AbstractRelic;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption;
import java.io.*;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;

/** Transactions, real Overlay input and native API fixtures; not a phone/game runtime. */
public final class RiverRealmTests {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    static final class Game implements RiverRealmGame {
        final JourneyTests.Game common; boolean campfire,failDex,failRiver; int counter,dex,applications,riverGrants,realmGrants;
        final List<AbstractCard> realmPool=new ArrayList<AbstractCard>(),deck=new ArrayList<AbstractCard>();
        int saves; boolean failSave;
        Game(JourneyTests.Game common){this.common=common;}
        public Object player(){return common.player;}
        public String battleKey(){return common.battle;}
        public boolean hasRelic(String id){return common.relics.contains(id);}
        public void river(boolean owned,int charges)throws IOException{if(failRiver)throw new IOException("fixture inventory failure");if(owned){if(common.relics.add(RiverRelic.ID))riverGrants++;counter=charges;}else common.relics.remove(RiverRelic.ID);}
        public void realm(){if(common.relics.add(RealmRelic.ID))realmGrants++;}
        public void dexterity(int amount)throws IOException{if(failDex)throw new IOException("fixture queue failure");dex+=amount;applications++;}
        public boolean finalCampfire(){return campfire;}
        public List<AbstractCard> realmCards(){return realmPool;}
        public void addRealmCard(AbstractCard card){deck.add(card);}
        public int realmCardCount(String cardId){return (int)deck.stream().filter(card->cardId.equals(card.cardID)).count();}
        public void saveRealmChoice() throws IOException {if(failSave)throw new IOException("fixture native save failure");saves++;}
    }
    static final class Fixture {
        final Storage storage; final Course course; final Overlay ui;
        final JourneyTests.Game common=new JourneyTests.Game();final Game game=new Game(common);
        final JourneyRunSave run=new JourneyRunSave();final JourneyController journey;final RiverRealmController river;
        Fixture(Path path,int chapters,int words,int mastered)throws Exception {
            storage=new Storage(path.toFile());course=JourneyTests.course(chapters,words);storage.installCourse(course);
            storage.healthRules.penaltyStart=1;storage.save();ui=new Overlay(storage,course);
            JourneyTests.master(ui.progress(),course,mastered);storage.saveProgress(ui.progress());
            journey=new JourneyController(ui,run,common,new Random(1),true);journey.tick();
            river=new RiverRealmController(ui,run,game,new Random(12));river.tick();
        }
        Path journal(){return storage.directory.toPath().resolve("journey-"+run.state().runId+".json");}
        void answers(boolean yes){while(!river.review().finished())river.answer(yes);}
        void charges(int charges)throws Exception{JourneyRunSave.State next=run.copy();RiverState.of(next).charges=charges;run.commit(next);river.tick();}
    }
    private static Path block(Path path)throws Exception{Path backup=path.resolveSibling(path.getFileName()+".bak");if(Files.exists(path))Files.move(path,backup);Files.createDirectory(path);Files.write(path.resolve("keep"),new byte[]{1});return backup;}
    private static void unblock(Path path,Path backup)throws Exception{Files.delete(path.resolve("keep"));Files.delete(path);if(Files.exists(backup))Files.move(backup,path);}
    private static Set<String> set(int count){Set<String>s=new HashSet<String>();for(int i=0;i<count;i++)s.add("chapter-"+i);return s;}
    private static void groups(Path root)throws Exception {
        RiverState s=new RiverState();check(!s.update(set(12))&&!s.claimed,"twelve is below river gate");
        check(s.update(set(13))&&s.claimed&&s.owned&&s.charges==1&&s.credited.size()==13,"thirteen grants initial one, not thirteen charges");
        check(!s.update(set(13))&&s.charges==1,"same groups never re-award");
        check(!s.update(set(14))&&s.charges==1,"new chapters do not replenish charges");
        check(!s.update(set(17))&&s.charges==1,"mastering more chapters cannot recharge river");
        s.charges=0;check(!s.update(set(17))&&s.charges==0,"overflow is not banked");
        check(!s.update(set(12))&&!s.update(set(17)),"forget/relearn and remove/reimport cannot re-credit");
        s.owned=false;check(!s.update(set(18))&&!s.owned,"destroyed relic cannot loop into an immediate new grant");
        JourneyRunSave.State old=new com.google.gson.Gson().fromJson("{\"river\":null}",JourneyRunSave.State.class);
        check(RiverState.of(old).charges==0&&!old.river.claimed,"old save null field migrates safely");
        old.river.charges=99;old.river.credited=null;check(RiverState.of(old).charges==3&&old.river.credited!=null,"loaded bounds repaired");
        Course a=JourneyTests.course(7,1),b=Course.single("other.csv",Arrays.asList(new Word("unique","独立")));
        Course multi=a.append(b,"second");MasteryProgress p=new MasteryProgress();JourneyTests.master(p,multi,8);
        check(RiverState.completed(multi,p).size()==8&&RiverState.completed(multi.move(1,0),p).size()==8,"completed groups span all parts and ignore reordering");
        check(RiverState.completed(multi.remove(1),p).size()==7,"only currently imported chapters count toward threshold");
        p.answer(multi.chapters.get(0).wordKey(0),false);check(RiverState.completed(multi,p).size()==7,"historical passed is not current complete mastery");
        Fixture f=new Fixture(root.resolve("groups"),18,1,12);check(!f.river.river().claimed,"controller waits at twelve");
        JourneyTests.master(f.ui.progress(),f.course,13);f.storage.saveProgress(f.ui.progress());f.river.tick();f.river.tick();
        check(f.game.riverGrants==1&&f.game.counter==1,"inventory grants one independent river slot");
        JourneyTests.master(f.ui.progress(),f.course,14);f.storage.saveProgress(f.ui.progress());f.river.tick();check(f.game.counter==1,"controller leaves charge unchanged after later chapter");
        JourneyTests.master(f.ui.progress(),f.course,18);f.river.tick();check(f.game.counter==1,"controller does not charge for additional chapters");
        check(f.common.relics.contains(LearningRelics.id(9))||f.common.learningRelicStage()>=0,"river does not replace learning relic");
    }
    private static void battleAndHealth(Path root)throws Exception {
        for(int charge=0;charge<=3;charge++)for(int wrong:new int[]{0,1,3,4,10}){
            Fixture f=new Fixture(root.resolve("battle-"+charge+"-"+wrong),13,2,13);f.charges(charge);Object room=new Object();f.river.beginBattle(room);
            check(f.river.review().questions.size()==10&&f.river.ownsFlow()&&f.game.applications==0,"ten frozen questions gate actions before result");
            Set<String> keys=new HashSet<String>();for(ExamSession.Question q:f.river.review().questions){keys.add(q.key);check(f.ui.progress().mastered(q.key),"pool contains only currently mastered words");}
            check(keys.size()==10,"review does not repeat a word key");
            f.river.beginBattle(room);check(keys.size()==f.river.review().questions.size(),"duplicate battle callback keeps same pool");
            OverlayTests.use(f.ui);OverlayTests.back();check(f.river.ownsFlow()&&NotebookTests.mode(f.ui).equals("RIVER_CHECK"),"BACK cannot skip battle check");
            for(int i=0;i<10;i++){f.river.answer(i>=wrong);f.journey.tick();}
            int expected=wrong==0?Math.min(3,charge+1):charge-(wrong>=4?1:0);check(f.river.river().charges==expected&&f.river.river().owned==(expected>=0),"all-correct replenishes, 1-3 mistakes hold, 4 or more debit once");
            check(f.common.max==80&&f.common.hp==80&&f.run.state().rewardRemainder==0,"all review grades exempt current/max health and reward counters");
            check(f.game.applications==0&&f.river.ownsFlow(),"result acknowledgement required before buffs");
            f.river.finish();f.river.finish();f.river.beginBattle(room);f.river.tick();
            check(f.game.dex==Math.max(0,expected)&&f.game.applications==(expected>=0?1:0)&&!f.river.ownsFlow(),"remaining charge dexterity applied once, zero-charge relic retained");
            check(f.game.hasRelic(RiverRelic.ID)==(expected>=0),"below zero removes only river from inventory");
        }
        Fixture f=new Fixture(root.resolve("ordinary-after"),13,2,13);f.river.beginBattle(new Object());String key=f.river.review().current().key;
        f.river.answer(false);f.answers(true);f.river.finish();
        check(f.ui.progress().get(key).forgotten==1&&f.ui.progress().get(key).streak==0,"wrong review records cumulative and streak stats");
        f.ui.progress().answer(key,false);f.storage.saveProgress(f.ui.progress());f.journey.afterGrade();
        check(f.common.max==78&&f.ui.progress().get(key).forgotten==2,"next ordinary failure charges its normal second-error tier, not the exempt first error");
        f.journey.afterGrade();check(f.common.max==78,"ordinary penalty remains idempotent after river replay");
        // Size boundaries: less than ten takes all; empty pool does not trap combat.
        for(int count=0;count<=12;count++){
            Fixture tiny=new Fixture(root.resolve("tiny-"+count),1,Math.max(1,count),0);
            Chapter c=tiny.course.chapters.get(0);for(int i=0;i<count;i++)for(int j=0;j<3;j++)tiny.ui.progress().answer(c.wordKey(i),true);
            JourneyRunSave.State next=tiny.run.copy();RiverState.of(next).claimed=RiverState.of(next).owned=true;RiverState.of(next).charges=1;tiny.run.commit(next);tiny.river.tick();tiny.river.beginBattle(new Object());
            check(tiny.river.review().questions.size()==Math.min(10,count),"small mastered pool boundary "+count);
            if(count==0)check(!tiny.river.ownsFlow()&&tiny.game.dex==1,"empty pool resumes battle without a non-answerable screen");
        }
    }
    private static void durability(Path root)throws Exception {
        Fixture f=new Fixture(root.resolve("recovery"),13,2,13);JourneyRunSave.State nativeBefore=f.run.onSave();Object room=new Object();f.river.beginBattle(room);
        String key=f.river.review().current().key;f.river.answer(false);String nextWord=f.river.review().current().english;
        JourneyRunSave loaded=new JourneyRunSave();loaded.onLoad(nativeBefore);JourneyTests.Game common=new JourneyTests.Game();Game game=new Game(common);
        Overlay ui=new Overlay(f.storage,f.course);JourneyController journey=new JourneyController(ui,loaded,common,new Random(),true);journey.tick();
        RiverRealmController river=new RiverRealmController(ui,loaded,game,new Random(99));river.beginBattle(new Object());
        check(river.review().index==1&&nextWord.equals(river.review().current().english)&&ui.progress().get(key).forgotten==1,"stale native save recovers exact journaled answer and question order");
        check(common.max==80&&loaded.state().observation(key).failures==1,"recovery cannot back-charge exempt answers");
        while(!river.review().finished())river.answer(true);river.finish();check(game.dex==1&&river.river().charges==1,"recovered review with one error holds charge");
        JourneyRunSave doneLoad=new JourneyRunSave();doneLoad.onLoad(nativeBefore);JourneyTests.Game doneCommon=new JourneyTests.Game();Game doneGame=new Game(doneCommon);Overlay doneUI=new Overlay(f.storage,f.course);
        JourneyController doneJourney=new JourneyController(doneUI,doneLoad,doneCommon,new Random(),true);doneJourney.tick();RiverRealmController doneRiver=new RiverRealmController(doneUI,doneLoad,doneGame,new Random());doneRiver.beginBattle(new Object());
        check(!doneRiver.ownsFlow()&&doneRiver.review().index==10&&doneRiver.river().charges==1&&doneCommon.max==80,"DONE journal resumes without retest, debit or health penalty");
        Fixture fail=new Fixture(root.resolve("write-fail"),13,2,13);fail.river.beginBattle(new Object());String first=fail.river.review().current().key;
        Path backup=block(fail.journal());fail.river.answer(false);
        check(fail.river.error()!=null&&fail.river.ownsFlow()&&fail.ui.progress().get(first).forgotten==0,"journal-first failure leaves global progress untouched and blocks battle");
        unblock(fail.journal(),backup);fail.river.retry();fail.river.retry();
        check(fail.river.review().index==1&&fail.ui.progress().get(first).forgotten==1&&fail.common.max==80,"failed answer retry commits/replays once and remains health-exempt");
        fail.answers(true);backup=block(fail.journal());fail.river.finish();check(fail.game.applications==0&&fail.river.ownsFlow(),"failed DONE save never grants buff early");
        unblock(fail.journal(),backup);fail.river.retry();fail.river.retry();check(fail.river.error()==null&&!fail.river.ownsFlow()&&fail.game.applications==1,"result write retry applies exactly once");
        Fixture start=new Fixture(root.resolve("start-fail"),13,2,13);backup=block(start.journal());Object originalRoom=new Object();start.river.beginBattle(originalRoom);check(start.river.error()!=null&&RiverState.of(start.run.state()).review==null,"battle-start write failure is recoverable");
        unblock(start.journal(),backup);start.river.retry();check(start.river.review()!=null&&start.river.ownsFlow(),"retry of failed start cannot skip question creation");
        start.answers(true);start.game.failDex=true;start.river.finish();check(start.river.ownsFlow()&&start.game.applications==0,"queue failure holds already-saved DONE result");
        start.game.failDex=false;start.river.retry();start.river.beginBattle(originalRoom);check(start.game.dex==2&&start.game.applications==1&&!start.river.ownsFlow(),"queue retry is exactly once per room and battle");
        Fixture disk=new Fixture(root.resolve("progress-fail"),13,2,13);JourneyRunSave.State diskNative=disk.run.onSave();disk.river.beginBattle(new Object());String diskKey=disk.river.review().current().key;
        Path progressFile=disk.storage.directory.toPath().resolve("progress.properties");backup=block(progressFile);disk.river.answer(false);
        check(disk.river.error()!=null&&RiverState.of(disk.run.state()).review.index==1,"global save failure retains already-journaled exempt answer");
        unblock(progressFile,backup);
        JourneyRunSave diskLoad=new JourneyRunSave();diskLoad.onLoad(diskNative);JourneyTests.Game diskCommon=new JourneyTests.Game();Overlay diskUI=new Overlay(disk.storage,disk.course);
        JourneyController diskJourney=new JourneyController(diskUI,diskLoad,diskCommon,new Random(),true);diskJourney.tick();
        check(diskJourney.error()==null&&diskCommon.max==80&&diskUI.progress().get(diskKey).forgotten==1&&disk.storage.loadProgress().get(diskKey).forgotten==1,"recovery replays exempt grade before health comparison and persists missing global record");
        // A genuinely newer ordinary grade must NOT be exempted by old river replays.
        diskUI.progress().answer(diskKey,false);disk.storage.saveProgress(diskUI.progress());
        JourneyRunSave newer=new JourneyRunSave();newer.onLoad(diskNative);JourneyTests.Game newerCommon=new JourneyTests.Game();Overlay newerUI=new Overlay(disk.storage,disk.course);
        JourneyController newerJourney=new JourneyController(newerUI,newer,newerCommon,new Random(),true);newerJourney.tick();
        check(newerCommon.max==78&&newerUI.progress().get(diskKey).forgotten==2,"old exempt checkpoint preserves newer ordinary error and charges only its own tier");
        newerJourney.tick();check(newerCommon.max==78,"recovery cannot charge newer ordinary grade twice");
        start.common.battle="1:6:Other";start.river.beginBattle(new Object());check(start.river.review().index==0&&start.river.ownsFlow(),"next combat creates a fresh random check");
    }
    private static void staleBuffRetry(Path root)throws Exception {
        // An unrelated inventory retry after leaving combat must never replay its DONE buff,
        // even when the in-memory applied marker was reset by a player/native-save rebind.
        for(int binding=0;binding<3;binding++){
            Fixture f=new Fixture(root.resolve("stale-buff-"+binding),13,2,13);Object room=new Object();
            f.river.beginBattle(room);f.answers(true);f.river.finish();String prior=f.river.review().battleKey;
            check(f.game.dex==2&&f.game.applications==1&&"DONE".equals(f.river.review().stage),"completed combat starts with one recorded buff");
            f.common.battle="1:6:Campfire";
            if(binding==1)f.common.player=new Object();
            if(binding==2){f.run.onLoad(f.run.onSave());f.journey.tick();}
            f.game.failRiver=true;f.river.tick();
            check(f.river.error()!=null&&f.river.ownsFlow()&&prior.equals(f.river.review().battleKey),"later inventory fault retains the old DONE review for retry");
            f.game.failRiver=false;f.river.retry();f.river.retry();
            check(f.river.error()==null&&!f.river.ownsFlow()&&f.game.applications==1&&f.game.dex==2,"noncombat retry cannot replay old-combat dexterity, binding="+binding);
            f.common.battle="1:7:Other";Object nextRoom=new Object();f.river.beginBattle(nextRoom);f.answers(true);f.river.finish();f.river.beginBattle(nextRoom);
            check(f.common.battle.equals(f.river.review().battleKey)&&f.game.applications==2&&f.game.dex==5&&!f.river.ownsFlow(),"next real combat still receives exactly one fresh buff, binding="+binding);
        }
    }
    private static void realmAndNative(Path root)throws Exception {
        Fixture f=new Fixture(root.resolve("realm"),17,1,13);f.game.campfire=false;check(!f.river.enterRealm(),"not available outside final campfire");f.game.campfire=true;
        check(f.river.enterRealm()&&!f.river.river().realm,"entry available before meeting reward gate");
        check(NotebookTests.mode(f.ui).equals("REALM")&&f.river.ownsFlow(),"realm overlay freezes gameplay");
        OverlayTests.use(f.ui);OverlayTests.back();check(!f.river.ownsFlow(),"BACK returns to the same campfire (mode="+NotebookTests.mode(f.ui)+", realmOpen="+f.river.inRealm()+", ownsFlow="+f.river.ownsFlow()+")");
        JourneyTests.master(f.ui.progress(),f.course,15);f.river.tick();f.river.enterRealm();check(!f.river.river().realm,"fifteen completed groups insufficient");f.river.leaveRealm();
        JourneyTests.master(f.ui.progress(),f.course,16);f.river.tick();f.common.relics.remove(RiverRelic.ID);
        for(int i=0;i<50;i++){AbstractCard card=new AbstractCard();card.cardID="realm-"+i;card.name="随机牌"+i;f.game.realmPool.add(card);}
        check(f.river.enterRealm(),"realm reentry accepted");f.river.tick();check(f.river.river().realm&&f.game.realmGrants==1,"saved owned river restores actual inventory before realm award");
        check(f.river.realmCards().size()==50,"realm offers fifty random career cards");
        JourneyRunSave.State beforeChoice=f.run.onSave();
        AbstractCard selected=f.river.realmCards().get(17);f.game.failSave=true;f.river.chooseRealmCard(17);
        check(f.game.deck.size()==1&&f.river.error()!=null,"choice adds to permanent deck before saving");
        f.game.failSave=false;f.river.retry();
        check(f.game.deck.size()==1&&f.game.deck.get(0)==selected&&f.game.saves==1&&f.river.river().realmChoiceSaved&&f.river.realmCards().isEmpty()&&!f.river.ownsFlow(),"retry saves exactly one card and returns to campfire");
        f.run.onLoad(f.run.onSave());f.journey.tick();f.river.tick();
        f.river.enterRealm();check(f.river.realmCards().isEmpty()&&f.river.realmCardChosen(),"after loading, a second choice is unavailable");f.river.leaveRealm();
        f.game.deck.clear();f.run.onLoad(beforeChoice);f.journey.tick();f.river.tick();
        check(f.game.deck.size()==1&&f.game.deck.get(0)==selected&&f.game.saves==2&&f.river.river().realmChoiceSaved,"stale native save restores the journaled card even after settlement");
        f.river.tick();check(f.game.deck.size()==1&&f.game.saves==2,"stale save recovery cannot add the same card twice");
        f.river.leaveRealm();f.river.enterRealm();f.river.tick();check(f.game.realmGrants==1,"realm reentry never awards duplicates");f.river.leaveRealm();
        JourneyRunSave.State next=f.run.copy();RiverState.of(next).owned=false;RiverState.of(next).realm=false;f.run.commit(next);f.river.tick();f.river.enterRealm();check(!f.river.river().realm,"sixteen groups without river cannot obtain realm");f.river.leaveRealm();
        // Real reflection adapter / separate inventory slots / player Ritual constructor.
        com.megacrit.cardcrawl.core.CardCrawlGame.mode="GAMEPLAY";AbstractDungeon.actNum=3;AbstractDungeon.floorNum=48;
        AbstractDungeon.map.clear();for(int i=0;i<15;i++)AbstractDungeon.map.add(new ArrayList<Object>());
        AbstractDungeon.node=new Node(14);RestRoom rest=new RestRoom();AbstractDungeon.room=rest;HookTests.Player player=new HookTests.Player();AbstractDungeon.player=player;
        player.relics.add(new MilestoneRelic(9));player.relics.add(new NotebookRelic());AbstractRelic learning=player.relics.get(0),book=player.relics.get(1);
        NativeRiverRealmGame nativeGame=new NativeRiverRealmGame(new NativeJourneyGame(new NativeExamGame()));
        check(nativeGame.finalCampfire(),"act-three top-row rest recognized");AbstractDungeon.actNum=2;check(!nativeGame.finalCampfire(),"earlier act top-row rest rejected");AbstractDungeon.actNum=3;
        AbstractDungeon.node=new Node(13);check(!nativeGame.finalCampfire(),"earlier act-three rest rejected");AbstractDungeon.node=new Node(14);
        rest.phase=AbstractRoom.RoomPhase.COMPLETE;check(!nativeGame.finalCampfire(),"spent campfire rejected");rest.phase=AbstractRoom.RoomPhase.INCOMPLETE;
        nativeGame.river(true,2);nativeGame.river(true,2);nativeGame.realm();nativeGame.realm();
        check(player.relics.size()==4&&player.relics.get(0)==learning&&player.relics.get(1)==book&&player.getRelic(RiverRelic.ID).counter==2,"two new independent relic slots, no duplicate native obtains");
        AbstractDungeon.actionManager.queue.clear();nativeGame.dexterity(2);player.getRelic(RealmRelic.ID).atBattleStart();
        ApplyPowerAction dex=(ApplyPowerAction)AbstractDungeon.actionManager.queue.get(0),ritual=(ApplyPowerAction)AbstractDungeon.actionManager.queue.get(1);
        check(dex.amount==2&&dex.target==player&&dex.power instanceof com.megacrit.cardcrawl.powers.DexterityPower,"native dex action uses current player");
        check(ritual.amount==1&&ritual.target==player&&ritual.power instanceof com.megacrit.cardcrawl.powers.RitualPower&&((com.megacrit.cardcrawl.powers.RitualPower)ritual.power).player,"native Ritual uses player=true constructor");
        nativeGame.river(false,-1);check(player.relics.size()==3&&!player.hasRelic(RiverRelic.ID)&&player.hasRelic(RealmRelic.ID),"river destruction keeps realm, learning relic and notebook");
        ArrayList<AbstractCampfireOption> options=new ArrayList<AbstractCampfireOption>();learning.addCampfireOption(options);book.addCampfireOption(options);player.getRelic(RealmRelic.ID).addCampfireOption(options);
        check(options.size()==1&&options.get(0) instanceof RealmCampfireOption,"all native relic hooks add one realm option before layout");
        for(boolean before:new boolean[]{false,true}){
            RealmCampfireOption option=(RealmCampfireOption)options.get(0);option.selectionBeforeUse=before;option.clicked=true;option.update();
            check(!rest.campfireUI.somethingSelected&&rest.phase==AbstractRoom.RoomPhase.INCOMPLETE,"realm choice never spends campfire, either callback ordering");
        }
        RealmCampfireOption touchOption=(RealmCampfireOption)options.get(0);
        touchOption.useOption();
        rest.campfireUI.somethingSelected=true;
        touchOption.update();
        RealmCampfirePatch.Postfix();
        check(!rest.campfireUI.somethingSelected,"touchscreen confirm outside the option update never spends campfire");
        AbstractCampfireOption realAction=new AbstractCampfireOption(){public void useOption(){}};realAction.clicked=true;realAction.update();check(rest.campfireUI.somethingSelected,"later ordinary campfire action not vetoed by stale realm flag");
        check("river".equals(RelicArt.symbol(RiverRelic.ID))&&"realm".equals(RelicArt.symbol(RealmRelic.ID)),"new independent art aliases");
    }
    public static final class Node { public int y;Node(int y){this.y=y;} }
    public static void run()throws Exception {
        Path root=Files.createTempDirectory("river-realm-tests-");
        try {groups(root);battleAndHealth(root);durability(root);staleBuffRetry(root);realmAndNative(root);}
        finally {AbstractDungeon.player=null;AbstractDungeon.room=null;AbstractDungeon.node=null;AbstractDungeon.actNum=1;AbstractDungeon.floorNum=1;AbstractDungeon.map.clear();AbstractDungeon.actionManager.queue.clear();OverlayTests.resize(1920,1080,1920,1080);
            try(java.util.stream.Stream<Path> paths=Files.walk(root)){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.delete(p);}catch(IOException e){throw new RuntimeException(e);}});}}
        System.out.println("PASS: "+checks+" river / realm gates, charges, mandatory battle checks, exempt health, journal recovery, retries, independent relic slots and campfire return checks (fixtures)");
    }
}
