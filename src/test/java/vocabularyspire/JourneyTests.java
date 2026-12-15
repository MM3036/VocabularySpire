package vocabularyspire;

import com.megacrit.cardcrawl.relics.AbstractRelic;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javassist.*;

public final class JourneyTests {
    private static int checks;
    private static void check(boolean ok, String why) { if (!ok) throw new AssertionError(why); checks++; }
    static final class Game implements JourneyGame {
        Object player = new Object(); int max = 80, hp = 80, defeats, victories, revives;
        String battle = "1:5:JawWorm"; boolean heart, failMax, failHp;
        Set<String> relics = new HashSet<String>(); List<String> awards = new ArrayList<String>(); boolean used;
        public Object player() { return player; }
        public String signature() { return "seed:IRONCLAD"; }
        public String battleKey() { return battle; }
        public boolean roomChallengeAllowed() { return true; }
        public boolean hasRelic(String id) { return relics.contains(id); }
        public int learningRelicStage() {int max=-1;for(String id:relics)max=Math.max(max,LearningRelics.stage(id));return max;}
        public void replaceLearningRelic(int stage,boolean used) {
            int count=0;for(String id:relics)if(LearningRelics.stage(id)>=0)count++;
            if(count!=1 || !relics.contains(LearningRelics.id(stage))) {relics.removeIf(id->LearningRelics.stage(id)>=0);relics.add(LearningRelics.id(stage));awards.add(LearningRelics.id(stage));}
            this.used=used;
        }
        public void blessingUsed(boolean value) { used = value; }
        public int maxHp() { return max; }
        public int hp() { return hp; }
        public void hp(int value) throws IOException { if (failHp) throw new IOException("fixture current-health write failure"); hp = Math.max(0, Math.min(max, value)); }
        public void maxHp(int value) throws IOException { if (failMax) throw new IOException("fixture health write failure"); max = value; hp = Math.min(hp, max); }
        public void holdDeath() { hp = 1; }
        public void revive(int hp) { this.hp = hp; revives++; }
        public void defeat() { hp = 0; defeats++; }
        public void victory() { victories++; }
        public boolean heartRoom() { return heart; }
    }
    static Course course(int chapters, int size) {
        ArrayList<Chapter> list = new ArrayList<Chapter>();
        for (int c = 0; c < chapters; c++) {
            ArrayList<Word> words = new ArrayList<Word>();
            for (int w = 0; w < size; w++) words.add(new Word("word_" + c + "_" + w, "释义" + c + "_" + w));
            String name = String.format(Locale.ROOT,"%02d.csv",c+1); list.add(new Chapter(Chapter.hash(name),name,words));
        }
        return new Course(list);
    }
    static void master(MasteryProgress progress, Course course, int chapters) {
        for (int c = 0; c < chapters; c++) for (int w = 0; w < course.chapters.get(c).words.size(); w++)
            for (int n = progress.get(course.chapters.get(c).wordKey(w)).streak; n < 3; n++) progress.answer(course.chapters.get(c).wordKey(w), true);
    }
    private static Overlay ui(Path dir, Course course) throws Exception { Storage storage = new Storage(dir.toFile()); storage.installCourse(course); return new Overlay(storage, course); }
    private static void miss(Overlay ui, JourneyController journey, String key) throws Exception { ui.progress().answer(key, false); ui.storage.saveProgress(ui.progress()); journey.afterGrade(); }
    public static void run() throws Exception {
        System.setProperty("vocabularyspire.test.gameReady", "true");
        for (int total = 1; total <= 200; total++) for (int correct = 0; correct <= total; correct++) {
            int expected = correct == total ? 30 : correct * 10 >= total * 9 ? 20 : correct * 5 >= total * 4 ? 10 : 0;
            check(DeathReview.revivalPercent(correct, total) == expected, "exact score boundary " + correct + "/" + total);
        }
        check(DeathReview.revivalPercent(0, 0) == 0, "empty check cannot count as perfect");
        check(DeathReview.revivalHp(80, 10) == 8 && DeathReview.revivalHp(81, 20) == 16 && DeathReview.revivalHp(1, 30) == 1 && DeathReview.revivalHp(0, 30) == 0, "revival rounding and zero cap");
        check(FailurePenalty.between(0,3) == 0 && FailurePenalty.between(3,4) == 1 && FailurePenalty.between(4,5) == 2 && FailurePenalty.between(5,6) == 3, "fourth/fifth/sixth failures");
        check(FailurePenalty.total(Integer.MAX_VALUE) > Integer.MAX_VALUE, "large history cannot overflow into healing");
        Path root = Files.createTempDirectory("vocabulary-journey-");
        try {
            Course nine = course(9,2); Overlay ui = ui(root.resolve("milestones"),nine); Game game = new Game();
            JourneyRunSave save = new JourneyRunSave(); JourneyController journey = new JourneyController(ui,save,game,new Random(3),true); journey.tick();
            check(game.awards.size()==1 && game.relics.contains(StarterExamRelic.ID), "unlearned course starts with one learning relic");
            for (int stage : ChapterMilestones.STAGES) {
                master(ui.progress(),nine,stage); ui.storage.saveProgress(ui.progress()); journey.tick(); journey.tick();
                check(game.awards.contains(MilestoneRelic.id(stage)) && Collections.frequency(game.awards,MilestoneRelic.id(stage))==1, "chapter milestone awards once: " + stage);
            }
            check(game.awards.size()==5 && game.relics.size()==1, "four upgrades replace the starter, leaving one relic");
            ui.progress().answer(nine.chapters.get(0).wordKey(0),false); journey.afterGrade(); journey.tick();
            check(game.awards.size()==5 && game.relics.contains(MilestoneRelic.id(9)), "later miss does not downgrade or repeatedly award milestone");
            Overlay laterUi = ui(root.resolve("later-chapter"), nine);
            Game laterGame = new Game();
            JourneyController laterJourney = new JourneyController(laterUi, new JourneyRunSave(), laterGame, new Random(4), true);
            laterJourney.tick();
            Chapter laterChapter = nine.chapters.get(4);
            for (int w = 0; w < laterChapter.words.size(); w++) {
                for (int i = 0; i < 3; i++) laterUi.progress().answer(laterChapter.wordKey(w), true);
            }
            laterUi.storage.saveProgress(laterUi.progress());
            laterJourney.tick();
            check(laterGame.learningRelicStage() == 1 && laterGame.relics.size() == 1,
                "finishing the fifth chapter first earns the first-stage relic");
            Course eight=course(8,2); MasteryProgress all=new MasteryProgress(); master(all,eight,8);
            check(!ChapterMilestones.completed(eight,all,9), "eight chapters never unlock ninth-stage relic");
            all.answer(eight.chapters.get(0).wordKey(0),false);
            check(ChapterMilestones.completed(eight,all,7) && !ChapterMilestones.completed(eight,all,8),
                "mastered later chapters count even if an earlier chapter is incomplete");

            Overlay penalties=ui(root.resolve("penalties"),course(1,2)); Game penaltyGame=new Game();
            String key=penalties.course().chapters.get(0).wordKey(0), other=penalties.course().chapters.get(0).wordKey(1);
            for(int n=0;n<5;n++)penalties.progress().answer(key,false);
            penalties.storage.saveProgress(penalties.progress());
            JourneyController penalty=new JourneyController(penalties,new JourneyRunSave(),penaltyGame,new Random(),true); penalty.tick();
            check(penaltyGame.max==80,"old failures are not charged retroactively");
            miss(penalties,penalty,key); check(penaltyGame.max==77,"sixth lifetime miss costs three");
            penalty.afterGrade(); check(penaltyGame.max==77,"same saved grade is not charged twice");
            for(int n=0;n<3;n++)miss(penalties,penalty,other);
            check(penaltyGame.max==77,"different word has independent first three failures");
            miss(penalties,penalty,other); check(penaltyGame.max==76,"other word fourth miss costs one");
            miss(penalties,penalty,other); check(penaltyGame.max==74,"other word fifth miss costs two");
            penaltyGame.failMax=true; miss(penalties,penalty,other);
            check(penalty.error()!=null && penalty.ownsFlow(),"health-application failure stays locked");
            penaltyGame.failMax=false; penalty.retry(); check(penaltyGame.max==71,"retry applies pending absolute cap once");
            penalty.retry(); check(penaltyGame.max==71,"extra retry cannot stack penalty");
            penaltyGame.max=90;penalty.retry();check(penaltyGame.max==90,"old health transaction does not erase later max-HP gain on unrelated retry");

            Overlay local=ui(root.resolve("run-local"),course(1,1)); String localKey=local.course().chapters.get(0).wordKey(0);
            for(int n=0;n<12;n++)local.progress().answer(localKey,false);
            Game localGame=new Game(); JourneyController localJourney=new JourneyController(local,new JourneyRunSave(),localGame,new Random(),false); localJourney.tick();
            for(int n=0;n<3;n++)miss(local,localJourney,localKey);
            check(localGame.max==80,"run-local policy ignores historical failures for threshold");
            miss(local,localJourney,localKey); check(localGame.max==79,"run-local policy fourth new failure costs one");

            // Score outcomes use the same fixed, mastered-only question pool and continue the held combat.
            for(int correct:new int[]{0,79,80,89,90,99,100}) {
                Course book=course(5,20); Overlay bossUI=ui(root.resolve("boss"+correct),book); master(bossUI.progress(),book,5); bossUI.storage.saveProgress(bossUI.progress());
                Game bossGame=new Game(); bossGame.relics.add(MilestoneRelic.id(4)); JourneyRunSave bossSave=new JourneyRunSave();
                JourneyController boss=new JourneyController(bossUI,bossSave,bossGame,new Random(7),true); boss.tick();
                check(boss.interceptDeath() && bossGame.hp==1 && bossGame.defeats==0,"lethal damage is held before native death");
                check(boss.death().questions.size()==100 && bossSave.state().blessingUsed,"all and only mastered words selected; one use consumed");
                Set<String> keys=new HashSet<String>(); for(ExamSession.Question q:boss.death().questions)keys.add(q.key);
                check(keys.size()==100,"death check has no duplicate word entries");
                OverlayTests.use(bossUI); OverlayTests.back(); check(boss.ownsFlow(),"back cannot escape death check");
                for(int q=0;q<100;q++)boss.answerDeath(q<correct);
                int percent=correct==100?30:correct>=90?20:correct>=80?10:0;
                check("RESULT".equals(boss.death().stage) && boss.death().revivalPercent==percent,"revival tier for "+correct);
                check(boss.death().dialogue().equals(percent>0?"哈巴得啦嘛嘿":"回家吧孩子，我就没指望你能考过"),"exact NPC dialogue matches review outcome");
                check(bossGame.defeats==0 && bossGame.revives==0,"native ending waits for result acknowledgement");
                if(correct==79) {
                    OverlayTests.use(bossUI);OverlayTests.click(960,310);
                    check(bossGame.defeats==0,"failed result has no clickable confirmation");
                    boss.tickAt(0);boss.tickAt(JourneyController.FAILURE_DIALOGUE_NANOS);
                } else if(correct==80) {OverlayTests.use(bossUI);OverlayTests.click(960,435);} else boss.finishDeath();
                check(percent==0?bossGame.defeats==1:bossGame.hp==80*percent/100 && bossGame.revives==1,"correct revival/defeat for "+correct);
                check(!boss.interceptDeath(),"second death cannot use blessing again");
                boss.finishDeath(); check(bossGame.defeats+bossGame.revives==1,"result confirmation is idempotent");
            }

            Course small=course(4,2); Overlay resumeUI=ui(root.resolve("resume"),small); master(resumeUI.progress(),small,4); resumeUI.storage.saveProgress(resumeUI.progress());
            Game resumeGame=new Game(); resumeGame.relics.add(MilestoneRelic.id(4)); JourneyRunSave resumeSave=new JourneyRunSave();
            JourneyController first=new JourneyController(resumeUI,resumeSave,resumeGame,new Random(1),true);first.tick();
            JourneyRunSave.State nativeBefore=resumeSave.onSave(); first.interceptDeath(); first.answerDeath(true);first.answerDeath(false);
            String pendingWord=first.death().current().english;
            JourneyRunSave reloaded=new JourneyRunSave();reloaded.onLoad(nativeBefore);Game reloadedGame=new Game();reloadedGame.relics.add(MilestoneRelic.id(4));
            Overlay reloadedUI=new Overlay(resumeUI.storage,small);JourneyController resumed=new JourneyController(reloadedUI,reloaded,reloadedGame,new Random(99),true);resumed.tick();
            check(resumed.death().index==2 && resumed.death().correct==1 && pendingWord.equals(resumed.death().current().english),"older native save resumes exact question order and position");
            check(reloaded.state().blessingUsed && reloadedGame.hp==1,"reloaded check remains consumed and held");
            for(int q=2;q<8;q++)resumed.answerDeath(true);resumed.finishDeath();check(reloadedGame.hp==8,"seven out of eight gives ten percent revival");
            JourneyRunSave completedReload=new JourneyRunSave();completedReload.onLoad(nativeBefore);Game completedGame=new Game();completedGame.relics.add(MilestoneRelic.id(4));
            JourneyController completed=new JourneyController(new Overlay(resumeUI.storage,small),completedReload,completedGame,new Random(),true);completed.tick();
            check(completedGame.hp==8 && completedGame.revives==1 && !completed.interceptDeath(),"DONE journal recovers one revival from old native save");
            completed.tick();check(completedGame.revives==1,"tick cannot duplicate revival");

            // Native save already contains the cap change: a newer unrelated journal must not reapply it.
            JourneyRunSave.State savedCap=penalty.run.onSave();penaltyGame.hp=penaltyGame.max=95;
            JourneyRunSave capReload=new JourneyRunSave();capReload.onLoad(savedCap);
            JourneyController capController=new JourneyController(new Overlay(penalties.storage,penalties.course()),capReload,penaltyGame,new Random(),true);capController.tick();
            check(penaltyGame.max==95,"fresh native snapshot preserves later cap changes");

            Overlay diskUI=ui(root.resolve("result-disk"),small);master(diskUI.progress(),small,4);diskUI.storage.saveProgress(diskUI.progress());
            Game diskGame=new Game();diskGame.relics.add(MilestoneRelic.id(4));JourneyRunSave diskSave=new JourneyRunSave();JourneyController diskBoss=new JourneyController(diskUI,diskSave,diskGame,new Random(),true);diskBoss.tick();diskBoss.interceptDeath();
            for(int q=0;q<8;q++)diskBoss.answerDeath(true);
            Path checkpoint=diskUI.storage.directory.toPath().resolve("journey-"+diskSave.state().runId+".json"), backup=checkpoint.resolveSibling("backup.json");
            Files.move(checkpoint,backup);Files.createDirectory(checkpoint);Files.write(checkpoint.resolve("keep"),new byte[]{1});
            diskBoss.finishDeath();check(diskBoss.error()!=null && diskGame.revives==0,"failed result save does not revive prematurely");
            Files.delete(checkpoint.resolve("keep"));Files.delete(checkpoint);Files.move(backup,checkpoint);diskBoss.retry();
            check(diskGame.hp==24 && diskGame.revives==1 && !diskBoss.ownsFlow(),"retry of committed DONE result revives once and closes UI");

            Overlay fatalUI=ui(root.resolve("zero"),course(1,1)); Game fatalGame=new Game();fatalGame.max=fatalGame.hp=1;fatalGame.relics.add(MilestoneRelic.id(4));
            JourneyController fatal=new JourneyController(fatalUI,new JourneyRunSave(),fatalGame,new Random(),true);fatal.tick();String fatalKey=fatalUI.course().chapters.get(0).wordKey(0);
            for(int n=0;n<4;n++)miss(fatalUI,fatal,fatalKey);
            check(fatalGame.max==0 && fatalGame.defeats==1 && fatal.terminal(),"zero max HP dies immediately despite blessing");
            OverlayTests.use(fatalUI);check(OverlayTests.tick(false,0,0) && fatal.run.state().reportAsked,"forced death asks for the optional report before the native screen");

            Course combinedBook=course(2,20);Overlay combinedUI=ui(root.resolve("combined"),combinedBook);
            for(Chapter chapter:combinedBook.chapters)for(int w=0;w<chapter.words.size();w++)for(int n=0;n<3;n++)combinedUI.progress().answer(chapter.wordKey(w),false);
            master(combinedUI.progress(),combinedBook,1);combinedUI.storage.saveProgress(combinedUI.progress());
            Game combinedGame=new Game();JourneyController combined=new JourneyController(combinedUI,new JourneyRunSave(),combinedGame,new Random(),true);combined.tick();
            ExamTests.Game examGame=new ExamTests.Game();examGame.player=combinedGame.player;examGame.cards.add(ExamTests.card("Strike",6,-1));
            ExamController exam=new ExamController(combinedUI,new ExamRunSave(),examGame,new Random(5));exam.begin(examGame.battle);exam.selectCard(0);exam.selectStat("DAMAGE");exam.tick();
            combinedGame.failMax=true;exam.answer(false);
            check(combined.error()!=null && exam.exam().index==1,"lottery answer pauses on HP transaction failure");
            combinedGame.failMax=false;combined.retry();exam.tick();
            java.lang.reflect.Field meaning=Overlay.class.getDeclaredField("meaningDisplay");meaning.setAccessible(true);
            check(combinedGame.max==79 && exam.exam().index==1 && meaning.get(combinedUI).equals(exam.exam().current().meaning),"retry restores next lottery question/meaning and charges once");
            combinedGame.max=combinedGame.hp=1;exam.answer(false);
            check(combined.terminal() && combinedGame.defeats==1 && "DONE".equals(exam.exam().stage),"zero HP cap interrupts and closes active lottery before card reward");
            OverlayTests.use(combinedUI);check(OverlayTests.tick(false,0,0) && combined.run.state().reportAsked,"forced death leaves the report, not the lottery, open");

            Overlay zeroBossUI=ui(root.resolve("zero-boss"),course(1,1));String zeroKey=zeroBossUI.course().chapters.get(0).wordKey(0);
            for(int n=0;n<3;n++)zeroBossUI.progress().answer(zeroKey,false);master(zeroBossUI.progress(),zeroBossUI.course(),1);zeroBossUI.storage.saveProgress(zeroBossUI.progress());
            Game zeroBossGame=new Game();zeroBossGame.relics.add(MilestoneRelic.id(4));zeroBossGame.max=zeroBossGame.hp=1;
            JourneyController zeroBoss=new JourneyController(zeroBossUI,new JourneyRunSave(),zeroBossGame,new Random(),true);zeroBoss.tick();zeroBoss.interceptDeath();zeroBoss.answerDeath(false);
            OverlayTests.use(zeroBossUI);check(zeroBossGame.max==0 && zeroBossGame.defeats==1 && OverlayTests.tick(false,0,0) && zeroBoss.run.state().reportAsked,"zero cap during death check ends immediately and asks for a report");

            Game victoryGame=new Game();Overlay victoryUI=ui(root.resolve("achievement"),course(1,1));JourneyController victory=new JourneyController(victoryUI,new JourneyRunSave(),victoryGame,new Random(),true);victory.tick();
            victory.heartVictory();check(!victoryUI.storage.hasAchievement(),"non-heart victory cannot award final achievement");
            victoryGame.heart=true;victory.heartVictory();check(victoryUI.storage.hasAchievement() && victory.run.state().heartKilled,"heart victory unlocks persistent mod achievement");
            check(new Storage(victoryUI.storage.directory).hasAchievement(),"achievement survives process restart");
            check(victory.interceptDeath() && victoryGame.victories==1,"after heart kill ending is final victory instead of another check");

            // Native action bridge: exactly one extra draw, and battle-local +3 metallicize / +2 str.
            HookTests.Player nativePlayer=new HookTests.Player();AbstractDungeon.player=nativePlayer;AbstractDungeon.actionManager.queue.clear();
            MilestoneRelic highest=new MilestoneRelic(9);highest.atTurnStart();highest.atBattleStart();
            check(AbstractDungeon.actionManager.queue.size()==3,"one highest-stage relic grants all three native actions once");
            com.megacrit.cardcrawl.actions.common.DrawCardAction draw=(com.megacrit.cardcrawl.actions.common.DrawCardAction)AbstractDungeon.actionManager.queue.get(0);
            check(draw.target==nativePlayer && draw.amount==1,"extra turn draw targets player once");
            com.megacrit.cardcrawl.actions.common.ApplyPowerAction dex=(com.megacrit.cardcrawl.actions.common.ApplyPowerAction)AbstractDungeon.actionManager.queue.get(1);
            com.megacrit.cardcrawl.actions.common.ApplyPowerAction str=(com.megacrit.cardcrawl.actions.common.ApplyPowerAction)AbstractDungeon.actionManager.queue.get(2);
            check(dex.power instanceof com.megacrit.cardcrawl.powers.MetallicizePower && dex.amount==3 && str.power instanceof com.megacrit.cardcrawl.powers.StrengthPower && str.amount==2,"correct native battle powers");
            for(int stage:ChapterMilestones.STAGES)check(!new MilestoneRelic(stage).description.isEmpty(),"native super-constructor can build description before chapter field initialization");
            NativeJourneyGame nativeGame=new NativeJourneyGame(new NativeExamGame());
            com.megacrit.cardcrawl.core.CardCrawlGame.mode="GAMEPLAY";AbstractDungeon.room=new HookTests.Room();
            AbstractDungeon.node=null;check(nativeGame.player()==null,"loaded progress waits for native map node before awarding or touching health");
            AbstractDungeon.node=new Object();check(nativeGame.player()==nativePlayer,"ready room exposes current player");
            nativeGame.maxHp(20);nativeGame.holdDeath();nativeGame.revive(6);
            check(nativePlayer.maxHealth==20 && nativePlayer.currentHealth==6 && !nativePlayer.isDead,"native cap, hold, revival fields");
            nativePlayer.currentBlock=5;nativeGame.defeat();check(nativePlayer.isDead && nativePlayer.currentHealth==0 && nativePlayer.currentBlock==0 && AbstractDungeon.screen==AbstractDungeon.CurrentScreen.DEATH,"native defeat enters real death flow signature");

            ClassPool pool=new ClassPool(true);pool.insertClassPath(new LoaderClassPath(JourneyTests.class.getClassLoader()));
            CtMethod damage=pool.get("com.megacrit.cardcrawl.characters.AbstractPlayer").getDeclaredMethod("damage");
            int[] insert=new DeathGatePatch.LethalBranch().Locate(damage);
            check(insert.length==1 && insert[0]>0,"MTS locator finds lethal isDead field access in bytecode fixture");
        } finally {
            AbstractDungeon.player=null;AbstractDungeon.room=null;AbstractDungeon.node=null;
            try(java.util.stream.Stream<Path> paths=Files.walk(root)) { paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.delete(p);}catch(IOException e){throw new RuntimeException(e);}}); }
        }
        System.out.println("PASS: "+checks+" milestone / revival threshold / death checkpoint / HP / native action checks (fixtures)");
    }
}
