package vocabularyspire;

import java.nio.file.*;
import java.io.*;
import java.util.*;

public final class LessonTests {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    static final class Game implements LessonGame {
        Object player=new Object();String room="1:6";boolean event=true,failHealth,failGrant;int max=80,hp=53,healthCalls;
        Set<String> relics=new HashSet<String>();
        public Object player(){return player;}
        public String roomKey(){return room;}
        public boolean eventRoom(){return event;}
        public int hp(){return hp;}
        public int maxHp(){return max;}
        public void giveRelic(String branch)throws IOException{if(failGrant)throw new IOException("fixture relic grant");relics.add(branch);}
        public void health(int max,int hp)throws IOException{if(failHealth)throw new IOException("fixture settlement failure");this.max=max;this.hp=hp;healthCalls++;}
    }
    private static Overlay ui(Path path,Course book)throws Exception{Storage storage=new Storage(path.toFile());storage.installCourse(book);return new Overlay(storage,book);}
    private static JourneyRunSave save(Overlay ui)throws Exception{JourneyRunSave run=new JourneyRunSave();run.directory(ui.storage.directory);run.bind(new Object(),"fixture");return run;}
    private static void finishQuestions(LessonController lesson,int correct){for(int q=0;q<20;q++){if(q==10)lesson.secondRound();lesson.answer(q<correct);}}
    public static void run()throws Exception{
        Path root=Files.createTempDirectory("vocabulary-lesson-");
        try{
            Course book=JourneyTests.course(2,20);MasteryProgress progress=new MasteryProgress();JourneyTests.master(progress,book,1);
            Set<Integer> knownCounts=new HashSet<Integer>();Set<String> orders=new HashSet<String>();
            for(int seed=0;seed<40;seed++){
                LessonSession sample=LessonSession.create("room",LessonRelic.SPA,book,new Random(seed));Set<String> keys=new HashSet<String>();int known=0;String order="";
                for(ExamSession.Question q:sample.questions){keys.add(q.key);if(progress.mastered(q.key))known++;order+=q.key;}
                check(sample.questions.size()==20 && keys.size()==20,"unrestricted twenty-word sample is unique when course is large enough");knownCounts.add(known);orders.add(order);
            }
            check(knownCounts.size()>3 && orders.size()>35,"known/unlearned counts are random rather than fixed ten plus ten");
            LessonSession tiny=LessonSession.create("room",LessonRelic.SPA,JourneyTests.course(1,1),new Random());check(tiny.questions.size()==20,"small vocabulary still supports two full rounds");
            for(int score=0;score<=20;score++)for(int hp:new int[]{1,9,10,19,53,99}){
                LessonSession s=new LessonSession();s.correct=score;s.prepare(200,hp,false);
                check(s.afterMax==(score>10?207:200) && s.afterHp==(score<10?hp-hp/10:hp),"combined score and current-HP rounding "+score+" at "+hp);
            }
            for(int correct:new int[]{0,9,10,11,20}){
                Overlay ui=ui(root.resolve("score"+correct),book);JourneyRunSave run=save(ui);Game game=new Game();LessonController lesson=new LessonController(ui,run,game,new Random(9),false);
                VocabularyLessonEvent view=new VocabularyLessonEvent();lesson.begin(view,LessonRelic.SPA);
                check(game.relics.contains(LessonRelic.SPA) && lesson.ownsFlow(),"grandpa route immediately grants SPA relic and begins exam");
                OverlayTests.use(ui);OverlayTests.back();check(lesson.ownsFlow(),"back cannot leave required event exam");
                for(int q=0;q<10;q++){
                    if(correct==10){OverlayTests.click(960,335);OverlayTests.click(1180,335);}else lesson.answer(q<correct);
                }
                check(lesson.session().stage.equals("BREAK") && lesson.session().index==10 && game.healthCalls==0,"first ten-word exam pauses before second without final reward");
                lesson.answer(true);check(lesson.session().index==10,"cannot accidentally answer second round before continue");
                if(correct==10)OverlayTests.click(960,362);else lesson.secondRound();
                for(int q=10;q<20;q++){
                    if(correct==10){OverlayTests.click(960,335);OverlayTests.click(740,335);}else lesson.answer(q<correct);
                }
                check(lesson.session().stage.equals("RESULT") && lesson.session().correct==correct && game.healthCalls==0,"second round settles only into review screen");
                if(correct==10){OverlayTests.use(ui);OverlayTests.click(960,310);}else lesson.finish();
                check(game.max==(correct>10?87:80) && game.hp==(correct<10?48:53),"event reward at "+correct);
                check(view.imageEventText.options.size()==1 && view.imageEventText.options.get(0).equals("离开"),"native event returns to leave option after settlement");
                lesson.finish();lesson.tick();check(game.healthCalls==1,"same result applies exactly once during runtime");
            }

            Overlay goddessUI=ui(root.resolve("guide"),book);JourneyRunSave goddessRun=save(goddessUI);Game goddessGame=new Game();LessonController goddess=new LessonController(goddessUI,goddessRun,goddessGame,new Random(),false);
            VocabularyLessonEvent goddessView=new VocabularyLessonEvent();goddess.begin(goddessView,LessonRelic.GUIDE);goddess.tick();
            check(goddessGame.relics.contains(LessonRelic.GUIDE) && !goddess.ownsFlow() && goddessGame.max==80 && goddessGame.hp==53 && goddessGame.healthCalls==0,"goddess grants manual without an exam or accidental health settlement");
            check(goddessView.imageEventText.body.contains("提分秘籍") && goddessView.imageEventText.options.equals(new ArrayList<String>(Arrays.asList("离开"))),"manual reward updates native event body");
            Game deniedGame=new Game();deniedGame.event=false;Overlay deniedUI=ui(root.resolve("denied"),book);LessonController denied=new LessonController(deniedUI,save(deniedUI),deniedGame,new Random(),false);denied.begin(null,LessonRelic.SPA);
            check(denied.session()==null && deniedGame.relics.isEmpty(),"non-question event room cannot start lesson reward");

            Overlay firstUI=ui(root.resolve("resume"),book);JourneyRunSave firstRun=save(firstUI);Game firstGame=new Game();LessonController first=new LessonController(firstUI,firstRun,firstGame,new Random(3),false);
            JourneyRunSave.State nativeBefore=firstRun.onSave();first.begin(null,LessonRelic.SPA);for(int q=0;q<7;q++)first.answer(q<5);
            String nextWord=first.session().current().key;Map<String,Integer> counts=new HashMap<String,Integer>();for(ExamSession.Question q:first.session().questions)if(q.after!=null)counts.put(q.key,firstUI.progress().get(q.key).remembered);
            JourneyRunSave resumedRun=new JourneyRunSave();resumedRun.directory(firstUI.storage.directory);resumedRun.onLoad(nativeBefore);resumedRun.bind(new Object(),"fixture");Game restoredGame=new Game();Overlay resumedUI=new Overlay(firstUI.storage,book);LessonController restored=new LessonController(resumedUI,resumedRun,restoredGame,new Random(555),false);restored.tick();
            check(restored.session().index==7 && restored.session().correct==5 && restored.session().current().key.equals(nextWord),"reload keeps fixed random sample and exact position");
            for(String key:counts.keySet())check(resumedUI.progress().get(key).remembered==counts.get(key),"replay does not double grade counts");
            while(restored.session().index<20){if(restored.session().stage.equals("BREAK"))restored.secondRound();restored.answer(true);}restored.finish();
            check(restoredGame.max==87 && restoredGame.hp==53,"resumed positive result applies once");
            JourneyRunSave completedRun=new JourneyRunSave();completedRun.directory(firstUI.storage.directory);completedRun.onLoad(nativeBefore);completedRun.bind(new Object(),"fixture");Game completedGame=new Game();LessonController completed=new LessonController(new Overlay(firstUI.storage,book),completedRun,completedGame,new Random(),false);completed.tick();completed.tick();
            check(completedGame.max==87 && completedGame.healthCalls==1,"DONE checkpoint recovers lost max-HP reward without stacking");
            JourneyRunSave.State afterNative=completedRun.onSave();JourneyRunSave fresh=new JourneyRunSave();fresh.directory(firstUI.storage.directory);fresh.onLoad(afterNative);fresh.bind(new Object(),"fixture");Game later=new Game();later.max=95;later.hp=60;new LessonController(new Overlay(firstUI.storage,book),fresh,later,new Random(),false).tick();
            check(later.max==95 && later.hp==60 && later.healthCalls==0,"fresh native save keeps later health gains");

            Overlay failUI=ui(root.resolve("failure"),book);JourneyRunSave failRun=save(failUI);Game failGame=new Game();LessonController failed=new LessonController(failUI,failRun,failGame,new Random(),false);failed.begin(null,LessonRelic.SPA);finishQuestions(failed,9);failGame.failHealth=true;failed.finish();
            check(failed.error()!=null && failed.ownsFlow() && failGame.healthCalls==0,"settlement failure stays locked and retryable");failGame.failHealth=false;failed.retry();
            check(failGame.hp==48 && failGame.healthCalls==1 && !failed.ownsFlow(),"retry applies floor-ten-percent loss once");

            // After-event max-HP penalty must win over the older event reward on stale-native recovery.
            JourneyRunSave.State withLater=completedRun.copy();withLater.health=new JourneyRunSave.HealthChange();withLater.health.battleKey="1:6:x";withLater.health.maxAfter=84;withLater.health.revision=withLater.revision+1;completedRun.commit(withLater);
            JourneyRunSave latest=new JourneyRunSave();latest.directory(firstUI.storage.directory);latest.onLoad(nativeBefore);latest.bind(new Object(),"fixture");Game latestGame=new Game();new LessonController(new Overlay(firstUI.storage,book),latest,latestGame,new Random(),false).tick();
            check(latestGame.max==84 && latestGame.hp==53,"later word penalty is not overwritten by replaying earlier event reward");

            Course fatalBook=JourneyTests.course(1,1);Overlay fatalUI=ui(root.resolve("fatal"),fatalBook);String fatalKey=fatalBook.chapters.get(0).wordKey(0);
            for(int q=0;q<3;q++)fatalUI.progress().answer(fatalKey,false);fatalUI.storage.saveProgress(fatalUI.progress());
            JourneyRunSave fatalRun=save(fatalUI);JourneyTests.Game engine=new JourneyTests.Game();engine.max=engine.hp=1;
            JourneyController journey=new JourneyController(fatalUI,fatalRun,engine,new Random(),true);journey.tick();
            LessonGame fatalGame=new LessonGame(){
                public Object player(){return engine.player;}public String roomKey(){return "1:6";}public boolean eventRoom(){return true;}
                public int hp(){return engine.hp;}public int maxHp(){return engine.max;}public void giveRelic(String branch){}
                public void health(int max,int hp){engine.max=max;engine.hp=hp;}
            };
            LessonController fatal=new LessonController(fatalUI,fatalRun,fatalGame,new Random(),false);fatal.begin(null,LessonRelic.SPA);fatal.answer(false);
            OverlayTests.use(fatalUI);
            check(journey.terminal() && engine.max==0 && engine.defeats==1 && fatal.session().stage.equals("ABORTED"),"ordinary fourth-miss penalty interrupts event exam when max HP reaches zero");
            check(fatalRun.state().reportAsked && !fatal.ownsFlow(),"final death asks once for a report instead of reopening the aborted event exam");
            journey.reportDecision(false);
            check(!OverlayTests.tick(false,0,0),"declining the report returns to death screen without reopening the aborted event exam");
        }finally{try(java.util.stream.Stream<Path> paths=Files.walk(root)){paths.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.delete(p);}catch(Exception e){throw new RuntimeException(e);}});}}
        System.out.println("PASS: "+checks+" question event / unrestricted two-round exam / health result / recovery checks (fixtures)");
    }
}
