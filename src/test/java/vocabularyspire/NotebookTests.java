package vocabularyspire;

import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.rooms.AbstractRoom;
import com.megacrit.cardcrawl.actions.common.ApplyPowerAction;
import com.megacrit.cardcrawl.monsters.MonsterGroup.Monster;

/** Actual controller transactions/input; game inventory and power actions are fixtures, not a game runtime. */
public final class NotebookTests {
    private static int checks;
    private static void check(boolean ok,String why) { if(!ok)throw new AssertionError(why);checks++; }
    static Object field(Object o,String name)throws Exception {Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    static String mode(Overlay ui)throws Exception{return field(ui,"mode").toString();}
    private static Set<String> keys(List<NotebookCatalog.Entry> entries){Set<String> keys=new HashSet<String>();for(NotebookCatalog.Entry e:entries)keys.add(e.key);return keys;}
    private static final class Fixture {
        final Storage storage;final Course course;final Overlay ui;final JourneyTests.Game game=new JourneyTests.Game();
        final JourneyRunSave run=new JourneyRunSave();final JourneyController journey;final NotebookController book;
        Fixture(Path path,int chapters,int words)throws Exception {
            storage=new Storage(path.toFile());course=JourneyTests.course(chapters,words);storage.installCourse(course);
            storage.healthRules.penaltyHp=storage.healthRules.rewardHp=0;ui=new Overlay(storage,course);
            journey=new JourneyController(ui,run,game,new Random(6),true);journey.tick();
            game.relics.add(NotebookRelic.ID);book=new NotebookController(ui,run,game,new Random(8));
        }
        void charge(int amount)throws Exception {JourneyRunSave.State next=run.copy();NotebookState.of(next).charges=amount;run.commit(next);}
        Path journal(){return storage.directory.toPath().resolve("journey-"+run.state().runId+".json");}
    }
    private static Path block(Path path)throws Exception {
        Path backup=path.resolveSibling(path.getFileName()+".backup");if(Files.exists(path))Files.move(path,backup);
        Files.createDirectory(path);Files.write(path.resolve("blocked"),new byte[]{1});return backup;
    }
    private static void unblock(Path path,Path backup)throws Exception {Files.delete(path.resolve("blocked"));Files.delete(path);if(Files.exists(backup))Files.move(backup,path);}
    static void hold(Overlay ui,int x,int y,long duration)throws Exception {
        OverlayTests.use(ui);OverlayTests.tick(true,x,y);Field at=Overlay.class.getDeclaredField("pressAt");at.setAccessible(true);
        ui.tickAt(at.getLong(ui)+duration);OverlayTests.tick(false,x,y);OverlayTests.idle();
    }
    private static void stateAndCatalog(Path root)throws Exception {
        NotebookState b=new NotebookState();check(!b.spend() && b.charges==0,"zero charge cannot be spent");
        b.group("not-held",false);b.group("not-held",true);check(b.charges==0,"no retrospective credit from before relic acquisition");
        for(int i=0;i<10;i++)b.group("batch"+i,true);
        check(b.charges==5 && !b.group("batch9",true),"group cap and duplicate token");
        for(int i=0;i<5;i++)check(b.spend(),"spend one available charge");
        check(!b.spend() && b.charges==0,"never negative");
        b.victory("first",0,true);b.victory("first",0,true);check(b.normalWins==1 && b.charges==0,"one ordinary win and duplicate do not charge");
        b.victory("boss",1,true);check(b.normalWins==1 && b.charges==1,"boss gives one without consuming ordinary remainder");
        b.victory("second",0,true);check(b.normalWins==0 && b.charges==2,"two ordinary wins give one charge");
        b.charges=5;b.normalWins=1;b.victory("cap",0,true);b.spend();b.victory("post-cap",0,true);
        check(b.charges==4 && b.normalWins==1,"overflow discarded, not banked beyond five");
        JourneyRunSave.State old=new com.google.gson.Gson().fromJson("{\"runId\":\"old\",\"notebook\":null}",JourneyRunSave.State.class);
        check(NotebookState.of(old).charges==0 && old.notebook.credited.isEmpty(),"explicit null old field migrates to initial zero");
        old.notebook.charges=999;old.notebook.normalWins=-1;old.notebook.credited=null;
        check(NotebookState.of(old).charges==5 && old.notebook.normalWins==0 && old.notebook.credited!=null,"loaded bounds repaired");
        Course c=JourneyTests.course(1,35);Chapter ch=c.chapters.get(0);MasteryProgress p=new MasteryProgress();
        for(int w=0;w<25;w++)for(int n=0;n<25-w;n++)p.answer(ch.wordKey(w),false);
        for(int n=0;n<3;n++)p.answer(ch.wordKey(1),true);
        Properties before=p.properties();long revision=p.revision();Set<String> hidden=new HashSet<String>();
        List<NotebookCatalog.Entry> entries=NotebookCatalog.fill(c,p,hidden,new Random(2),null);
        check(entries.size()==16 && keys(entries).size()==16,"top sixteen unique words");
        for(int i=0;i<16;i++)check(entries.get(i).key.equals(ch.wordKey(i)) && entries.get(i).errors==25-i,"numeric descending ranks, not string sorting");
        hidden.add(entries.get(2).key);List<NotebookCatalog.Entry> next=NotebookCatalog.fill(c,p,hidden,new Random(3),entries);
        check(next.size()==16 && next.get(2).key.equals(ch.wordKey(3)) && next.get(15).key.equals(ch.wordKey(16)),"hidden ranked word replaced by next ranked candidate");
        check(p.properties().equals(before) && p.revision()==revision && p.mastered(ch.wordKey(1)),"catalog and hiding never mutate mastery or error history");
        for(int i=0;i<25;i++)hidden.add(ch.wordKey(i));
        entries=NotebookCatalog.fill(c,p,hidden,new Random(5),next);
        check(entries.size()==10 && keys(entries).size()==10 && Collections.disjoint(keys(entries),hidden),"random fallback excludes every hidden word and leaves shortfall blank");
        String removed=entries.get(3).key;hidden.add(removed);next=NotebookCatalog.fill(c,p,hidden,new Random(50),entries);
        check(next.size()==9 && keys(next).contains(entries.get(2).key) && !keys(next).contains(removed),"random filler stays stable when hiding one row");
        for(int i=25;i<35;i++)hidden.add(ch.wordKey(i));
        check(NotebookCatalog.fill(c,p,hidden,new Random(),next).isEmpty(),"all hidden yields no accidental repeats");
        for(int size=0;size<=25;size++) {
            Course tiny=size==0?Course.fromParts(Collections.<CoursePart>emptyList(),null):JourneyTests.course(1,size);
            List<NotebookCatalog.Entry> list=NotebookCatalog.fill(tiny,new MasteryProgress(),Collections.<String>emptySet(),new Random(size),null);
            check(list.size()==Math.min(16,size) && keys(list).size()==list.size(),"fallback size and uniqueness at "+size);
        }
        MasteryProgress ties=new MasteryProgress();for(int i=0;i<25;i++)ties.answer(ch.wordKey(i),false);
        entries=NotebookCatalog.fill(c,ties,Collections.<String>emptySet(),new Random(),null);
        for(int i=0;i<16;i++)check(entries.get(i).key.equals(ch.wordKey(i)),"stable course-order tie "+i);
        ArrayList<ExamSession.Question> legacy=new ArrayList<ExamSession.Question>();
        for(int i=0;i<20;i++) { ExamSession.Question q=new ExamSession.Question();q.key=ch.wordKey(i);q.english=ch.words.get(i).english;q.meaning=ch.words.get(i).meaning;legacy.add(q); }
        entries=NotebookCatalog.failed(legacy,p);
        check(entries.size()==16 && entries.get(15).key.equals(ch.wordKey(15)) && legacy.size()==20,"old twenty-word saves force the first sixteen without truncating candidates");
        ArrayList<ExamSession.Question> shortReview=new ArrayList<ExamSession.Question>();
        for(int i=0;i<2;i++) { ExamSession.Question q=new ExamSession.Question();q.key=ch.wordKey(i);q.english=ch.words.get(i).english;q.meaning=ch.words.get(i).meaning;shortReview.add(q); }
        List<NotebookCatalog.Entry> filled=NotebookCatalog.failed(shortReview,c,p,Collections.<String>emptySet(),new Random(9));
        check(filled.size()==16 && keys(filled).size()==16 && filled.get(0).key.equals(ch.wordKey(0)) && filled.get(1).key.equals(ch.wordKey(1)) && filled.get(2).key.equals(ch.wordKey(2)) && shortReview.size()==2,"short cross-act failure list keeps failed words first and adds unique ranked filler without changing saved failures");
        Set<String> hiddenFill=new HashSet<String>();hiddenFill.add(ch.wordKey(0));hiddenFill.add(ch.wordKey(2));
        filled=NotebookCatalog.failed(shortReview,c,p,hiddenFill,new Random(9));
        check(filled.size()==16 && keys(filled).size()==16 && filled.get(0).key.equals(ch.wordKey(0)) && filled.get(2).key.equals(ch.wordKey(3)) && !keys(filled).contains(ch.wordKey(2)),"automatic filler excludes hidden words while forced failures remain");
    }
    private static void durabilityAndVisibility(Path root)throws Exception {
        Fixture f=new Fixture(root.resolve("durable"),2,20);f.charge(2);
        f.book.open();check(mode(f.ui).equals("NOTEBOOK") && f.book.charges()==1 && f.book.entries().size()==16,"opening debits exactly one after successful journal write");
        String key=f.book.entries().get(0).key;for(int n=0;n<4;n++)f.ui.progress().answer(key,false);for(int n=0;n<3;n++)f.ui.progress().answer(key,true);f.storage.saveProgress(f.ui.progress());
        Properties before=f.ui.progress().properties();int pressure=f.ui.progress().countErrorsAtLeast(4);
        check(f.book.hide(f.book.entries().get(0)),"hide commits separate visibility preference");
        check(f.book.charges()==1 && f.book.hiddenCount()==1 && f.storage.loadNotebookHidden().contains(key),"hide costs no extra charge and persists");
        check(f.ui.progress().properties().equals(before) && f.storage.loadProgress().properties().equals(before) && f.ui.progress().countErrorsAtLeast(4)==pressure,"all counters, mastery and pressure preserved after hiding");
        OverlayTests.use(f.ui);OverlayTests.back();JourneyRunSave.State nativeSnapshot=f.run.onSave();f.book.group("later");
        JourneyRunSave reload=new JourneyRunSave();reload.directory(f.storage.directory);reload.onLoad(nativeSnapshot);reload.bind(new Object(),f.game.signature());
        check(NotebookState.of(reload.state()).charges==2,"newer run journal preserves spent/earned charges over stale native snapshot");
        Overlay again=new Overlay(f.storage,f.course);NotebookController book=new NotebookController(again,reload,f.game,new Random(11));book.open();
        check(book.charges()==1 && !keys(book.entries()).contains(key) && again.progress().mastered(key),"restart reloads hidden list without resetting learning");
        OverlayTests.use(again);OverlayTests.back();Path backup=block(f.storage.directory.toPath().resolve("notebook-hidden.properties"));
        int count=book.entries().size();String visible=book.entries().get(0).key;
        check(!book.hide(book.entries().get(0)) && keys(book.entries()).contains(visible) && book.entries().size()==count,"failed visibility write leaves row visible and retryable");
        unblock(f.storage.directory.toPath().resolve("notebook-hidden.properties"),backup);
        check(book.hide(book.entries().get(0)),"successful retry hides same row");
        OverlayTests.use(again);OverlayTests.back();int charges=book.charges();backup=block(f.journal());book.open();
        check(mode(again).equals("NOTEBOOK_LOCKED") && book.charges()==charges,"failed debit cannot open or consume a charge");
        unblock(f.journal(),backup);book.open();check(mode(again).equals("NOTEBOOK") && book.charges()==charges-1,"paid-open retry debits only once");
        OverlayTests.use(again);OverlayTests.back();book.open();check(mode(again).equals("NOTEBOOK_LOCKED") && book.charges()==0,"empty charge shows non-debiting locked page");
        Fixture pending=new Fixture(root.resolve("pending-battle"),1,2);pending.book.postBattle(new AbstractRoom());
        check(NotebookState.of(pending.run.state()).normalWins==1,"first victory remainder journaled");
        pending.game.battle="1:6:Worm";backup=block(pending.journal());pending.book.postBattle(new AbstractRoom());
        check(pending.book.charges()==0,"failed battle journal never pre-awards");unblock(pending.journal(),backup);
        pending.book.tick();check(pending.book.charges()==0,"retry backoff respected");
        Field retry=NotebookController.class.getDeclaredField("retryAfter");retry.setAccessible(true);retry.setLong(pending.book,0);pending.book.tick();pending.book.postBattle(new AbstractRoom());
        check(pending.book.charges()==1 && NotebookState.of(pending.run.state()).normalWins==0,"pending battle retries exactly once");
        check(NotebookController.victoryKind(new com.megacrit.cardcrawl.rooms.MonsterRoomBoss())==1 && NotebookController.victoryKind(new com.megacrit.cardcrawl.rooms.MonsterRoomElite())==1,"native boss and elite rooms classified");
    }
    private static void hiddenScopeResets(Path root)throws Exception {
        Fixture f=new Fixture(root.resolve("scope"),1,20);String retained=f.course.chapters.get(0).wordKey(0);
        for(int i=0;i<12;i++)f.ui.progress().answer(retained,false);f.storage.saveProgress(f.ui.progress());
        f.charge(1);f.book.open();check(f.book.entries().get(0).key.equals(retained),"scope fixture ranks a retained word first");
        check(f.book.hide(f.book.entries().get(0)) && f.book.hiddenCount()==1,"first run stores its hidden word");

        // Adding a separate installed word file changes the catalog scope, while
        // the original word remains active. Its visibility must start clean.
        Course expanded=JourneyTests.course(1,21);f.storage.installCourse(expanded);
        Overlay expandedUi=new Overlay(f.storage,expanded);
        JourneyController expandedJourney=new JourneyController(expandedUi,f.run,f.game,new Random(6),true);expandedJourney.tick();
        NotebookController expandedBook=new NotebookController(expandedUi,f.run,f.game,new Random(8));expandedBook.tick();
        check(expandedBook.hiddenCount()==0,"changed installed word files clear prior hidden words even when a word remains active");

        // Switching back must not revive a stale hidden set from the old file set.
        f.storage.installCourse(f.course);Overlay restoredUi=new Overlay(f.storage,f.course);
        JourneyController restoredJourney=new JourneyController(restoredUi,f.run,f.game,new Random(6),true);restoredJourney.tick();
        NotebookController restoredBook=new NotebookController(restoredUi,f.run,f.game,new Random(8));restoredBook.tick();
        check(restoredBook.hiddenCount()==0,"switching course files back does not restore obsolete hidden entries");
        JourneyRunSave.State charged=f.run.copy();NotebookState.of(charged).charges=1;f.run.commit(charged);
        restoredBook.open();check(restoredBook.hide(restoredBook.entries().stream().filter(e->e.key.equals(retained)).findFirst().get())
                && restoredBook.hiddenCount()==1,"visibility can be used normally after a course switch");

        JourneyRunSave nextRun=new JourneyRunSave();nextRun.directory(f.storage.directory);
        JourneyController nextJourney=new JourneyController(restoredUi,nextRun,f.game,new Random(9),true);nextJourney.tick();
        NotebookController nextBook=new NotebookController(restoredUi,nextRun,f.game,new Random(10));nextBook.tick();
        check(!nextRun.state().runId.equals(f.run.state().runId) && nextBook.hiddenCount()==0,
                "a new game run starts with a clean hidden list while retaining the installed course");
    }
    private static void groupRoutes(Path root)throws Exception {
        Fixture room=new Fixture(root.resolve("room"),2,20);RoomStudyController rooms=new RoomStudyController(room.ui,room.run,room.journey,room.game,new Random());rooms.enter();rooms.start(5);
        for(int i=0;i<4;i++)rooms.answer(true);check(room.book.charges()==0,"incomplete room batch earns nothing");rooms.answer(true);
        check(room.book.charges()==1,"completed room batch earns one");rooms.retry();rooms.tick();rooms.closeResult();check(room.book.charges()==1,"room result and retry cannot duplicate group");
        Fixture lesson=new Fixture(root.resolve("lesson"),2,20);LessonTests.Game lg=new LessonTests.Game();lg.player=lesson.game.player;
        LessonController lc=new LessonController(lesson.ui,lesson.run,lg,new Random(3),false);lc.begin(null,LessonRelic.SPA);
        for(int i=0;i<10;i++)lc.answer(true);check(lesson.book.charges()==1,"first lesson ten-word group charges once");lc.retry();lc.secondRound();
        for(int i=0;i<10;i++)lc.answer(true);lc.finish();lc.retry();check(lesson.book.charges()==2,"second lesson group charges once, result not a third");
        Fixture rest=new Fixture(root.resolve("rest"),1,20);ChallengeTests.Game cg=new ChallengeTests.Game();cg.player=rest.game.player;cg.guide=true;
        ChallengeController cc=new ChallengeController(rest.ui,rest.run,cg,new Random());cc.rested(new Object());cc.declineReview();check(rest.book.charges()==0,"declined review earns no charge");
        cg.room="1:2";cc.rested(new Object());cc.startReview();for(int i=0;i<15;i++)cc.answer(false);cc.retry();cc.closeResult();check(rest.book.charges()==1,"full protected rest group charges once even if answers wrong");
        Fixture death=new Fixture(root.resolve("death"),5,1);JourneyTests.master(death.ui.progress(),death.course,5);death.storage.saveProgress(death.ui.progress());death.journey.tick();
        check(death.journey.interceptDeath(),"death review started");while(!death.journey.death().finished())death.journey.answerDeath(true);
        check(death.book.charges()==1,"completed death review earns a group charge");death.journey.finishDeath();check(death.book.charges()==1,"death result confirmation no extra credit");
        Fixture exam=new Fixture(root.resolve("exam"),2,10);JourneyTests.master(exam.ui.progress(),exam.course,1);exam.storage.saveProgress(exam.ui.progress());exam.ui.refreshLearning();
        ExamTests.Game eg=new ExamTests.Game();eg.player=exam.game.player;eg.cards.add(ExamTests.card("Strike",6,-1));ExamController ec=new ExamController(exam.ui,new ExamRunSave(),eg,new Random());
        check(!ec.begin(eg.battle) && ec.ownsFlow(),"card exam starts");ec.selectCard(0);ec.selectStat("DAMAGE");for(int i=0;i<19;i++)ec.answer(true);
        check(exam.book.charges()==0,"nineteen exam answers do not finish a group");ec.answer(true);ec.closeResult();ec.retry();check(exam.book.charges()==1,"full twenty-word exam exactly one charge");
        eg.battle="1:8:Other";ec.begin(eg.battle);ec.selectCard(0);ec.selectStat("DAMAGE");ec.answer(true);ec.stopForDeath();ec.retry();check(exam.book.charges()==1,"aborted DONE exam must not earn group credit");
        Fixture chapter=new Fixture(root.resolve("chapter"),1,1);String k=chapter.course.chapters.get(0).wordKey(0);for(int i=0;i<2;i++)chapter.ui.progress().answer(k,true);chapter.storage.saveProgress(chapter.ui.progress());chapter.ui.refreshLearning();
        OverlayTests.use(chapter.ui);chapter.ui.enqueue("ordinary");OverlayTests.idle();OverlayTests.click(960,335);OverlayTests.click(1180,335);check(chapter.book.charges()==1,"ordinary chapter completion earns one charge");
    }
    private static void nativeInputAndEvent(Path root)throws Exception {
        Course course=JourneyTests.course(1,24);Storage storage=new Storage(root.resolve("native").toFile());storage.installCourse(course);storage.healthRules.penaltyHp=0;Overlay ui=new Overlay(storage,course);
        HookTests.Player player=new HookTests.Player();AbstractDungeon.player=player;AbstractDungeon.node=new Object();AbstractDungeon.room=new com.megacrit.cardcrawl.rooms.EventRoom();AbstractDungeon.isScreenUp=false;
        com.megacrit.cardcrawl.core.CardCrawlGame.mode="GAMEPLAY";
        JourneyRunSave run=new JourneyRunSave();NativeJourneyGame game=new NativeJourneyGame(new NativeExamGame());JourneyController journey=new JourneyController(ui,run,game,new Random(),true);journey.tick();
        NotebookController book=new NotebookController(ui,run,game,new Random(2));RootTenEvent event=new RootTenEvent();book.take(event);book.take(event);
        int count=0;for(com.megacrit.cardcrawl.relics.AbstractRelic r:player.relics)if(NotebookRelic.ID.equals(r.relicId))count++;
        check(count==1 && book.charges()==0 && event.imageEventText.options.equals(Arrays.asList("离开")),"event obtains one native notebook at initial zero and keeps only leave");
        JourneyRunSave.State beforeGrant=run.onSave();book.group("native");book.group("native2");book.tick();check(player.getRelic(NotebookRelic.ID).counter==2,"native counter shows saved charge");
        float[] hb=book.hitbox();check(hb!=null && hb[2]>0,"uses native relic hitbox");
        OverlayTests.leftOnly=true;
        for(int[] size:new int[][]{{1920,1080,1920,1080},{1280,720,1920,1080},{2400,1080,2400,1080}}) {
            OverlayTests.resize(size[0],size[1],size[2],size[3]);OverlayTests.use(ui);
            JourneyRunSave.State next=run.copy();NotebookState.of(next).charges=2;run.commit(next);
            hb=book.hitbox();int x=Math.round((hb[0]+hb[2]/2)*size[0]/size[2]),y=Math.round((hb[1]+hb[3]/2)*size[1]/size[3]);
            check(OverlayTests.tick(true,x,y),"native left press consumed before gameplay");check(OverlayTests.tick(false,x,y) && mode(ui).equals("NOTEBOOK"),"native left release opens at scaled coordinates");OverlayTests.idle();
            check(book.charges()==1,"one charge per native open");NotebookCatalog.Entry top=book.entries().get(0);Properties before=ui.progress().properties();
            OverlayTests.clickLabel(top.word.english);check(mode(ui).equals("NOTEBOOK_WORD") && book.charges()==1,"short tap opens meaning without debit or hide");OverlayTests.back();
            @SuppressWarnings("unchecked") List<Object> buttons=(List<Object>)field(ui,"buttons");OverlayTests.idle();buttons=(List<Object>)field(ui,"buttons");Object row=buttons.get(0);
            int rx=Math.round(((Float)field(row,"x")+(Float)field(row,"w")/2)*size[0]/size[2]);int ry=Math.round(((Float)field(row,"y")+(Float)field(row,"h")/2)*size[1]/size[3]);
            hold(ui,rx,ry,Overlay.NOTEBOOK_HOLD_NANOS-1);check(mode(ui).equals("NOTEBOOK_WORD"),"hold shorter than threshold is only a tap");OverlayTests.back();
            hold(ui,rx,ry,Overlay.NOTEBOOK_HOLD_NANOS);check(mode(ui).equals("NOTEBOOK_HIDE"),"650ms hold requires explicit confirmation");OverlayTests.clickLabel("取消");check(keys(book.entries()).contains(top.key),"cancel keeps original row");
            hold(ui,rx,ry,Overlay.NOTEBOOK_HOLD_NANOS+1);OverlayTests.clickLabel("确认仅从本上隐藏");check(mode(ui).equals("NOTEBOOK") && !keys(book.entries()).contains(top.key) && book.entries().size()==Math.min(16,24-book.hiddenCount()),"confirm hides and fills next entry");
            check(ui.progress().properties().equals(before) && book.charges()==1,"native hold flow preserves statistics and charge");OverlayTests.back();
        }
        // The screenshot's map is a native screen, but its top relic bar remains clickable.
        AbstractDungeon.isScreenUp=true;AbstractDungeon.screen=AbstractDungeon.CurrentScreen.MAP;
        OverlayTests.resize(1280,720,1920,1080);OverlayTests.use(ui);
        JourneyRunSave.State charged=run.copy();NotebookState.of(charged).charges=2;run.commit(charged);
        hb=book.hitbox();check(hb!=null,"map retains native notebook hitbox");
        int mx=Math.round((hb[0]+hb[2]/2)*1280/1920),my=Math.round((hb[1]+hb[3]/2)*720/1080);
        check(OverlayTests.tick(true,mx,my) && OverlayTests.tick(false,mx,my) && mode(ui).equals("NOTEBOOK") && book.charges()==1,"map left press/release opens and debits once");
        OverlayTests.idle();OverlayTests.back();OverlayTests.idle();
        check(mode(ui).equals("HIDDEN") && AbstractDungeon.isScreenUp && AbstractDungeon.screen==AbstractDungeon.CurrentScreen.MAP,"closing notebook returns to the same map");
        check(OverlayTests.quickClick(mx,my) && mode(ui).equals("NOTEBOOK") && book.charges()==0,"same-update mouse tap opens from map and debits once");
        OverlayTests.idle();check(mode(ui).equals("NOTEBOOK") && book.charges()==0,"tap does not replay on the next frame");OverlayTests.back();OverlayTests.idle();
        check(OverlayTests.quickClick(mx,my) && mode(ui).equals("NOTEBOOK_LOCKED") && book.charges()==0,"zero-charge map tap displays the reason instead of doing nothing");OverlayTests.back();OverlayTests.idle();
        AbstractDungeon.screen=AbstractDungeon.CurrentScreen.GRID;check(book.hitbox()==null,"native selection popup prevents stealing relic click");
        check(!OverlayTests.quickClick(mx,my) && mode(ui).equals("HIDDEN"),"popup click stays with native game");
        AbstractDungeon.isScreenUp=false;AbstractDungeon.screen=AbstractDungeon.CurrentScreen.NONE;
        OverlayTests.leftOnly=false;OverlayTests.resize(1920,1080,1920,1080);
        // Older native inventory lacks the event reward: newer durable grant recovers once.
        JourneyRunSave restored=new JourneyRunSave();restored.directory(storage.directory);JourneyRunSave.State old=beforeGrant;old.notebook=new NotebookState();old.revision=0;restored.onLoad(old);
        HookTests.Player missing=new HookTests.Player();AbstractDungeon.player=missing;Overlay again=new Overlay(storage,course);JourneyController jc=new JourneyController(again,restored,game,new Random(),true);jc.tick();NotebookController recovered=new NotebookController(again,restored,game,new Random());recovered.tick();recovered.tick();
        check(missing.hasRelic(NotebookRelic.ID) && Collections.frequency(Arrays.asList(missing.relics.stream().map(r->r.relicId).toArray()),NotebookRelic.ID)==1,"stale native inventory recovers journaled notebook once");
    }
    private static Map<String,Integer> pressure(MasteryProgress p, Course c) { Map<String,Integer> r = new HashMap<String,Integer>(); for(Chapter ch:c.chapters)for(int i=0;i<ch.words.size();i++)r.put(ch.wordKey(i),p.get(ch.wordKey(i)).forgotten);return r;}
    private static void enemyPressure(Path root)throws Exception {
        Fixture f=new Fixture(root.resolve("pressure"),1,40);Chapter c=f.course.chapters.get(0);
        for(int w=0;w<40;w++)for(int n=0;n<(w<10?4:w<20?3:w<30?2:1);n++)f.ui.progress().answer(c.wordKey(w),false);
        f.journey.afterGrade();
        EnemyPressure.Snapshot s=new EnemyPressure.Snapshot(f.course, f.run.state().pressure, 1, 0, false);
        check(s.atTwo==30 && s.atThree==20 && s.atFour==10 && s.plated==10 && s.metallicize==8 && s.regeneration==2 && s.strength==1,"run thresholds 30/20/10 plus act-one base -> 10/8/2/1");
        for(int n=0;n<=39;n++) {
            MasteryProgress p=new MasteryProgress();for(int w=0;w<n;w++)for(int e=0;e<4;e++)p.answer(c.wordKey(w),false);s=new EnemyPressure.Snapshot(f.course, pressure(p,f.course), 0, 0, false);
            check(s.plated==Math.min(8,2*(n/6)) && s.metallicize==Math.min(8,2*(n/6)) && s.strength==Math.min(2,n/6),"six-word boundary and caps at "+n);
        }
        MasteryProgress.Record archived=new MasteryProgress.Record();archived.forgotten=4;f.ui.progress().restore(Chapter.hash("archived")+"."+Chapter.hash("word"),archived);
        check(f.ui.progress().countErrorsAtLeast(4)==11,"archived durable record still counted");
        AbstractDungeon.actNum=1;AbstractDungeon.floorNum=5;
        AbstractRoom room=new AbstractRoom();room.phase=AbstractRoom.RoomPhase.COMBAT;AbstractDungeon.room=room;AbstractDungeon.player=new HookTests.Player();AbstractDungeon.actionManager.queue.clear();AbstractDungeon.monsters.monsters.clear();
        Monster first=new Monster("first"),second=new Monster("second"),dead=new Monster("dead");dead.isDead=true;AbstractDungeon.monsters.monsters.add(first);AbstractDungeon.monsters.monsters.add(second);AbstractDungeon.monsters.monsters.add(dead);
        EnemyPressure pressure=new EnemyPressure(f.ui);pressure.start(room);check(AbstractDungeon.actionManager.queue.size()==8,"four native powers enqueued for each living enemy only");
        for(int i=0;i<8;i++) {ApplyPowerAction a=(ApplyPowerAction)AbstractDungeon.actionManager.queue.get(i);check(a.target==(i<4?first:second) && a.amount==new int[]{10,8,1,2}[i%4],"correct native enemy target and amount");}
        pressure.start(room);pressure.tick();check(AbstractDungeon.actionManager.queue.size()==8,"repeated start/update cannot stack same powers");
        for(int w=30;w<40;w++)for(int n=0;n<3;n++)f.ui.progress().answer(c.wordKey(w),false);
        f.journey.afterGrade();
        Monster summon=new Monster("summon");AbstractDungeon.monsters.monsters.add(summon);pressure.tick();check(AbstractDungeon.actionManager.queue.size()==12 && ((ApplyPowerAction)AbstractDungeon.actionManager.queue.get(8)).amount==10,"new summon inherits frozen battle snapshot, not newly increased totals");
        room.phase=AbstractRoom.RoomPhase.COMPLETE;Monster later=new Monster("later");AbstractDungeon.monsters.monsters.add(later);pressure.tick();check(AbstractDungeon.actionManager.queue.size()==12,"no powers after combat ends");
        AbstractDungeon.floorNum++;
        AbstractRoom next=new AbstractRoom();next.phase=AbstractRoom.RoomPhase.COMBAT;AbstractDungeon.room=next;AbstractDungeon.monsters.monsters.clear();AbstractDungeon.monsters.monsters.add(first);pressure.start(next);
        check(AbstractDungeon.actionManager.queue.size()==16 && ((ApplyPowerAction)AbstractDungeon.actionManager.queue.get(12)).amount==10,"next battle takes fresh snapshot and allows fresh powers");pressure.reset();
    }
    public static void run()throws Exception {
        Path root=Files.createTempDirectory("notebook-tests-");
        try {stateAndCatalog(root);durabilityAndVisibility(root);hiddenScopeResets(root);groupRoutes(root);nativeInputAndEvent(root);enemyPressure(root);}
        finally {AbstractDungeon.player=null;AbstractDungeon.node=null;AbstractDungeon.room=null;AbstractDungeon.monsters.monsters.clear();AbstractDungeon.actionManager.queue.clear();AbstractDungeon.isScreenUp=false;AbstractDungeon.screen=AbstractDungeon.CurrentScreen.NONE;OverlayTests.leftOnly=false;OverlayTests.resize(1920,1080,1920,1080);
            try(java.util.stream.Stream<Path> paths=Files.walk(root)){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.delete(p);}catch(IOException e){throw new RuntimeException(e);}});}}
        System.out.println("PASS: "+checks+" notebook ranking / visibility-only hiding / native left click / long hold / durable charges / all group routes / enemy pressure checks (fixtures)");
    }
}
