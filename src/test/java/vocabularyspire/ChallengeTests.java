package vocabularyspire;

import java.nio.file.*;
import java.util.*;
import java.io.*;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.relics.AbstractRelic;

public final class ChallengeTests {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    static final class Game implements ChallengeGame {
        Object player=new Object();String room="1:0",choice;boolean failChoice,guide,failHealth,failAfterHealth;int grants,max=80,hp=80,healthWrites;
        public int maxHp(){return max;}
        public void maxHp(int value)throws IOException{if(failHealth)throw new IOException("fixture max HP");max=value;healthWrites++;if(failAfterHealth)throw new IOException("fixture after max HP");}
        public String battleKey(){return room+":fixture";}
        Set<String> gifts=new HashSet<String>();
        public Object player(){return player;}
        public String roomKey(){return room;}
        public boolean hasGuide(){return guide;}
        public void applyChoice(String choice)throws IOException{if(failChoice)throw new IOException("fixture mode grant");if(!choice.equals(this.choice)){this.choice=choice;grants++;}}
        public void giveScrollCards(String token, int stage){gifts.add(token+":DANCE");gifts.add(token+":PREPARED");}
        public boolean firstBossPassed(){return false;}
        public boolean firstBossVictory(Object room){return false;}
        public boolean hasScroll(){return ChallengeRelic.SCROLL.equals(choice);}
        public void giveWristBlade(){throw new AssertionError("unqualified test run attempted a WristBlade grant");}
    }
    private static Overlay ui(Path path,Course course)throws Exception{Storage s=new Storage(path.toFile());s.installCourse(course);return new Overlay(s,course);}
    private static JourneyRunSave run(Overlay ui,boolean fresh)throws Exception{JourneyRunSave r=new JourneyRunSave();r.directory(ui.storage.directory);if(fresh)r.reset();r.bind(new Object(),"fixture");return r;}
    private static String mode(Overlay ui)throws Exception{java.lang.reflect.Field f=Overlay.class.getDeclaredField("mode");f.setAccessible(true);return f.get(ui).toString();}
    private static void answerUI(boolean yes){OverlayTests.click(960,335);OverlayTests.click(yes?1180:740,335);}
    public static void run()throws Exception{
        Path root=Files.createTempDirectory("vocabulary-challenge-");
        try{
            Course book=JourneyTests.course(2,20);Overlay ui=ui(root.resolve("opening"),book);Game game=new Game();JourneyRunSave save=run(ui,true);
            ChallengeController controller=new ChallengeController(ui,save,game,new Random(4));OverlayTests.use(ui);ui.enterRoom();controller.tick();
            check(controller.opening() && mode(ui).equals("CHALLENGE") && OverlayTests.tick(false,0,0),"new run opens paused two-choice screen");
            OverlayTests.back();check(controller.opening(),"back cannot skip opening choice");
            OverlayTests.click(960,665);
            check(ChallengeRelic.PIG.equals(save.state().challengeChoice) && !controller.ownsFlow() && game.grants==1,"first UI option grants pig once and continues");
            controller.choose(ChallengeRelic.SCROLL);controller.tick();check(game.grants==1 && ChallengeRelic.PIG.equals(game.choice),"opening cannot be reselected");
            controller.rested(new Object());check(controller.review()==null,"pig provides no rest review effect");
            Overlay old=ui(root.resolve("legacy"),book);JourneyRunSave oldSave=run(old,false);Game oldGame=new Game();ChallengeController legacy=new ChallengeController(old,oldSave,oldGame,new Random());legacy.tick();
            check(!legacy.opening() && !legacy.ownsFlow(),"existing pre-challenge saves do not get a mid-run opening prompt");

            Overlay scrollUI=ui(root.resolve("scroll"),book);Game scrollGame=new Game();JourneyRunSave scrollSave=run(scrollUI,true);ChallengeController scroll=new ChallengeController(scrollUI,scrollSave,scrollGame,new Random(7));
            OverlayTests.use(scrollUI);scroll.tick();OverlayTests.idle();OverlayTests.click(960,535);
            check(ChallengeRelic.SCROLL.equals(scrollGame.choice) && scrollGame.grants==1,"second UI option grants score scroll");
            check(scrollGame.gifts.size()==2,"scroll gives one pair of upgraded-card gifts");
            scroll.rested(new Object());check(scroll.review()==null,"scroll no longer gives protected campfire reviews");
            scrollGame.guide=true;
            JourneyRunSave.State nativeStart=scrollSave.onSave();
            Chapter first=book.chapters.get(0);for(int w=0;w<20;w++){
                MasteryProgress.Record record=scrollUI.progress().get(first.wordKey(w));record.streak=2;record.remembered=6;record.forgotten=8;scrollUI.progress().restore(first.wordKey(w),record);
            }
            scrollUI.storage.saveProgress(scrollUI.progress());Properties before=scrollUI.progress().properties();
            scrollGame.room="1:3";Object effect=new Object();scroll.rested(effect);
            check(mode(scrollUI).equals("CHALLENGE") && scroll.review().stage.equals("PROMPT"),"rest offers optional review");
            OverlayTests.use(scrollUI);OverlayTests.click(1180,385);
            check(!scroll.ownsFlow() && scroll.review().stage.equals("DONE") && scrollUI.progress().properties().equals(before),"declining changes no word records");
            scroll.rested(effect);scroll.rested(new Object());check(scroll.review().stage.equals("DONE"),"duplicate completion and room replay do not create extra batch");
            scrollGame.room="1:7";scroll.rested(new Object());OverlayTests.use(scrollUI);OverlayTests.click(740,385);
            check(scroll.review().stage.equals("QUESTIONS"),"accept button begins extra fifteen questions");
            OverlayTests.back();check(scroll.review().stage.equals("QUESTIONS"),"accepted review cannot be skipped by back");
            String firstPrompt=scroll.review().current.key;answerUI(false);
            check(scroll.review().answered==1 && scrollUI.progress().get(firstPrompt).streak==2 && scrollUI.progress().get(firstPrompt).forgotten==8,"protected miss preserves existing streak and failure history");
            for(int n=1;n<15;n++)answerUI(false);
            check(scroll.review().stage.equals("RESULT") && scroll.review().successes.isEmpty() && scrollUI.progress().properties().equals(before),"fifteen misses create no per-word failure records");
            OverlayTests.click(960,310);check(!scroll.ownsFlow(),"extra batch acknowledgement returns to game");

            scrollGame.room="1:10";scroll.rested(new Object());scroll.startReview();
            String passed=scroll.review().current.key;int remembered=scrollUI.progress().get(passed).remembered;scroll.answer(true);
            check(scrollUI.progress().get(passed).streak==3 && scrollUI.progress().get(passed).remembered==remembered+1 && scrollUI.progress().get(passed).forgotten==8,"protected correct answer saves ordinary mastery without altering failure count");
            for(int n=1;n<15;n++)scroll.answer(n%2==0);
            check(scroll.review().correct==8 && scroll.review().answered==15,"mixed batch counts exactly fifteen choices");
            for(Chapter chapter:book.chapters)for(int w=0;w<chapter.words.size();w++)check(scrollUI.progress().get(chapter.wordKey(w)).forgotten==(chapter==first?8:0),"mixed extra review never adds failures");
            scroll.closeResult();

            // Old native save + newer checkpoint: choice and exact question resume, successes are not doubled.
            scrollGame.room="1:15";scroll.rested(new Object());scroll.startReview();scroll.answer(true);scroll.answer(false);
            int answered=scroll.review().answered,correct=scroll.review().correct;String pending=scroll.review().current.key;
            Map<String,Integer> rememberedSnapshot=new HashMap<String,Integer>();for(ProtectedRestReview.Success s:scroll.review().successes)rememberedSnapshot.put(s.key,scrollUI.progress().get(s.key).remembered);
            JourneyRunSave reload=new JourneyRunSave();reload.directory(scrollUI.storage.directory);reload.onLoad(nativeStart);reload.bind(new Object(),"fixture");
            Game reloadedGame=new Game();reloadedGame.guide=true;reloadedGame.room="1:15";Overlay reloadedUI=new Overlay(scrollUI.storage,book);ChallengeController resumed=new ChallengeController(reloadedUI,reload,reloadedGame,new Random(999));resumed.tick();
            check(resumed.review().answered==answered && resumed.review().correct==correct && resumed.review().current.key.equals(pending),"resume restores exact review position and pending question");
            check(ChallengeRelic.SCROLL.equals(reloadedGame.choice) && reloadedGame.grants==1,"native inventory can recover opening relic from journal");
            for(String key:rememberedSnapshot.keySet())check(reloadedUI.progress().get(key).remembered==rememberedSnapshot.get(key),"replay does not double correct totals");
            resumed.tick();check(reloadedGame.grants==1,"tick does not regrant selected relic");

            // Correct-only review still advances to the next chapter after completing a small first chapter.
            Course shortBook=JourneyTests.course(2,1);Overlay shortUI=ui(root.resolve("short"),shortBook);Game shortGame=new Game();JourneyRunSave shortSave=run(shortUI,true);ChallengeController shortReview=new ChallengeController(shortUI,shortSave,shortGame,new Random());shortReview.tick();shortReview.choose(ChallengeRelic.SCROLL);
            for(int n=0;n<2;n++)shortUI.progress().answer(shortBook.chapters.get(0).wordKey(0),true);shortUI.storage.saveProgress(shortUI.progress());
            shortGame.guide=true;
            shortGame.room="1:2";shortReview.rested(new Object());shortReview.startReview();shortReview.answer(true);
            check(shortUI.progress().mastered(shortBook.chapters.get(0).wordKey(0)) && shortReview.review().current.key.equals(shortBook.chapters.get(1).wordKey(0)),"success can complete current chapter and continue next");
            for(int n=1;n<15;n++)shortReview.answer(true);
            check(shortReview.review().correct==15,"completed course still supplies protected review words");

            // Save failures stay locked; retry resumes and records the success once.
            Path progress=shortUI.storage.directory.toPath().resolve("progress.properties"),backup=progress.resolveSibling("backup");shortReview.closeResult();shortGame.room="1:6";shortReview.rested(new Object());shortReview.startReview();
            String failing=shortReview.review().current.key;int oldRemembered=shortUI.progress().get(failing).remembered;
            Files.move(progress,backup);Files.createDirectory(progress);Files.write(progress.resolve("keep"),new byte[]{1});shortReview.answer(true);
            check(shortReview.error()!=null && shortReview.ownsFlow() && shortReview.review().answered==1,"failed grade save keeps checkpoint and freezes review");
            shortReview.answer(true);check(shortReview.review().answered==1,"save failure cannot grade another word");
            Files.delete(progress.resolve("keep"));Files.delete(progress);Files.move(backup,progress);shortReview.retry();
            check(shortReview.error()==null && shortUI.storage.loadProgress().get(failing).remembered==oldRemembered+1,"retry writes one correct grade");
            shortReview.retry();check(shortUI.progress().get(failing).remembered==oldRemembered+1,"extra retry cannot increase count");

            Overlay grantUI=ui(root.resolve("grant-fail"),book);Game grantGame=new Game();JourneyRunSave grantSave=run(grantUI,true);ChallengeController grant=new ChallengeController(grantUI,grantSave,grantGame,new Random());grant.tick();grantGame.failChoice=true;grant.choose(ChallengeRelic.SCROLL);
            check(grant.error()!=null && grant.ownsFlow(),"relic grant failure cannot bypass opening choice");grantGame.failChoice=false;grant.retry();check(!grant.ownsFlow() && grantGame.grants==1,"grant retry applies selected relic once");

            // Protection affects only this extra review; ordinary misses still count and cost max HP.
            Course sharedBook=JourneyTests.course(1,1);Overlay sharedUI=ui(root.resolve("shared"),sharedBook);
            String sharedKey=sharedBook.chapters.get(0).wordKey(0);
            for(int i=0;i<3;i++)sharedUI.progress().answer(sharedKey,false);
            for(int i=0;i<2;i++)sharedUI.progress().answer(sharedKey,true);
            sharedUI.storage.saveProgress(sharedUI.progress());
            JourneyRunSave sharedSave=new JourneyRunSave();sharedSave.directory(sharedUI.storage.directory);sharedSave.reset();
            JourneyTests.Game engine=new JourneyTests.Game();JourneyController sharedJourney=new JourneyController(sharedUI,sharedSave,engine,new Random(),true);sharedJourney.tick();
            Game sharedGame=new Game();sharedGame.player=engine.player;ChallengeController shared=new ChallengeController(sharedUI,sharedSave,sharedGame,new Random());shared.tick();shared.choose(ChallengeRelic.SCROLL);
            sharedGame.guide=true;
            sharedGame.room="1:2";shared.rested(new Object());shared.startReview();shared.answer(false);
            check(sharedUI.progress().get(sharedKey).streak==2 && sharedUI.progress().get(sharedKey).forgotten==3 && engine.max==80,"protected miss does not charge fourth-failure HP penalty");
            shared.answer(true);
            check(sharedUI.progress().mastered(sharedKey) && sharedSave.state().relicStage==1 && engine.max==80,"protected success can evolve learning relic without HP loss");
            for(int i=2;i<15;i++)shared.answer(false);shared.closeResult();
            sharedUI.progress().answer(sharedKey,false);sharedUI.storage.saveProgress(sharedUI.progress());sharedJourney.afterGrade();
            check(sharedUI.progress().get(sharedKey).forgotten==4 && sharedUI.progress().get(sharedKey).streak==0 && engine.max==79,"ordinary miss after extra review still records fourth failure and deducts one max HP");
            sharedUI.enterRoom();sharedSave.reset();shared.reset();sharedUI.newRun();
            check(mode(sharedUI).equals("SCOPE") && shared.opening(),"new run clears old room UI and resets opening selection");

            // Native slot adapter preserves both original starter and the evolving learning relic.
            CardCrawlGame.mode="GAMEPLAY";AbstractDungeon.node=new Object();AbstractDungeon.room=new HookTests.Room();HookTests.Player player=new HookTests.Player();AbstractDungeon.player=player;
            player.relics.add("Burning Blood");player.relics.add(new MilestoneRelic(6));
            NativeChallengeGame nativeGame=new NativeChallengeGame(new NativeJourneyGame(new NativeExamGame()));nativeGame.applyChoice(ChallengeRelic.SCROLL);nativeGame.applyChoice(ChallengeRelic.SCROLL);
            check(player.relics.size()==3 && player.hasRelic("Burning Blood") && LearningRelics.stage(player)==6 && player.hasRelic(ChallengeRelic.SCROLL_ID) && !nativeGame.hasGuide(),"native scroll occupies its own slot and no longer grants guide effect");
            new NativeJourneyGame(new NativeExamGame()).replaceLearningRelic(9,true);check(player.hasRelic(ChallengeRelic.SCROLL_ID) && player.relics.size()==3,"chapter evolution preserves challenge relic");
            nativeGame.applyChoice(ChallengeRelic.PIG);check(!nativeGame.hasGuide() && player.hasRelic(ChallengeRelic.PIG_ID) && player.relics.size()==3,"native mode replacement preserves unrelated relics");
            AbstractDungeon.actionManager.queue.clear();AbstractRelic pig=new ChallengeRelic(ChallengeRelic.PIG);pig.atTurnStart();
            check(AbstractDungeon.actionManager.queue.isEmpty(),"pig does not refresh regeneration at turn start");
            pig.atBattleStart();
            com.megacrit.cardcrawl.actions.common.ApplyPowerAction regen=(com.megacrit.cardcrawl.actions.common.ApplyPowerAction)AbstractDungeon.actionManager.queue.get(0);
            check(AbstractDungeon.actionManager.queue.size()==1 && regen.power instanceof com.megacrit.cardcrawl.powers.RegenPower && regen.amount==5 && regen.target==player && regen.source==player,"pig queues five native player RegenPower at battle start");
            pig.atTurnStart();check(AbstractDungeon.actionManager.queue.size()==1,"later turns never regrant the power");
            AbstractDungeon.actionManager.queue.clear();pig.makeCopy().atBattleStart();check(AbstractDungeon.actionManager.queue.size()==1,"next battle and saved relic copies grant regeneration again");
            AbstractDungeon.actionManager.queue.clear();new ChallengeRelic(ChallengeRelic.SCROLL).atBattleStart();check(AbstractDungeon.actionManager.queue.isEmpty(),"scroll does not grant pig regeneration");
        }finally{
            AbstractDungeon.player=null;AbstractDungeon.node=null;AbstractDungeon.room=null;
            try(java.util.stream.Stream<Path> paths=Files.walk(root)){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.delete(p);}catch(Exception e){throw new RuntimeException(e);}});}
        }
        System.out.println("PASS: "+checks+" opening choice / protected fifteen-word rest / save recovery checks (fixtures)");
    }
}
