package vocabularyspire;

import com.badlogic.gdx.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.file.Files;
import java.util.*;

/** New death-choice state, durable transitions, legacy saves and proxy input. */
public final class Revival024 {
    static int checks;
    static final List<Fixture> fixtures=new ArrayList<Fixture>();
    static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);checks++;}
    static final class Fixture {
        final Course course; final Storage storage; final Overlay ui;
        final JourneyTests.Game game=new JourneyTests.Game();
        final JourneyRunSave run=new JourneyRunSave(); final JourneyController journey;
        Fixture(int count,boolean mastered)throws Exception {
            course=JourneyTests.course(1,count);
            storage=new Storage(Files.createTempDirectory("vocab024-death-").toFile());
            storage.installCourse(course);ui=new Overlay(storage,course,null,false);
            if(mastered){JourneyTests.master(ui.progress(),course,1);storage.saveProgress(ui.progress());}
            game.relics.add(LearningRelics.id(4));
            journey=new JourneyController(ui,run,game,new Random(6),true);journey.tick();
            check(journey.error()==null,"fixture initializes");fixtures.add(this);
        }
        void intercept() throws Exception {
            check(journey.interceptDeath(),"lethal hit intercepted");
            check(journey.error()==null,"intercept has no error");
            if (Regression022.field(ui,"mode")==Overlay.Mode.MESSAGE) Regression022.call(ui,"continueMessage",new Class<?>[0]);
        }
        Path journal(){return storage.directory.toPath().resolve("journey-"+run.state().runId+".json.journal");}
    }
    static Object button(Overlay ui,String label)throws Exception {
        Regression022.call(ui,"layout",new Class<?>[0]);
        for(Object b:(List<?>)Regression022.field(ui,"buttons"))
            if(((String)Regression022.field(b,"label")).startsWith(label))return b;
        throw new AssertionError("missing button "+label);
    }
    static boolean has(Overlay ui,String label)throws Exception {
        Regression022.call(ui,"layout",new Class<?>[0]);
        for(Object b:(List<?>)Regression022.field(ui,"buttons"))
            if(((String)Regression022.field(b,"label")).startsWith(label))return true;
        return false;
    }
    static JourneyController reload(Fixture f,JourneyRunSave.State nativeState)throws Exception {
        JourneyRunSave restored=new JourneyRunSave();restored.onLoad(nativeState);
        JourneyController j=new JourneyController(f.ui,restored,f.game,new Random(11),true);j.tick();
        check(j.error()==null,"reloaded state settles without error");return j;
    }
    static void states()throws Exception {
        Fixture f=new Fixture(6,true);long revision=f.ui.progress().revision();f.intercept();
        check("CHOICE".equals(f.journey.death().stage),"initial stage is choice");
        check(f.journey.death().index==0 && f.game.hp==1,"choice holds lethal hit without grading");
        check(f.run.state().blessingUsed && f.game.used,"opportunity consumed once");
        check(has(f.ui,"春秋蝉") && has(f.ui,"三气归来") && !has(f.ui,"揭晓中文"),"two choices precede all questions");
        check("自爆回到塔底".equals(Regression022.field(button(f.ui,"春秋蝉"),"subtitle024")),"spring subtitle");
        check("复活赛".equals(Regression022.field(button(f.ui,"三气归来"),"subtitle024")),"return subtitle");
        f.journey.answerDeath(false);f.journey.finishDeath(true);
        check(f.journey.death().index==0 && f.ui.progress().revision()==revision,"choice rejects accidental answer/result calls");
        f.journey.chooseDeath024(false);
        check("DONE".equals(f.journey.death().stage) && f.journey.death().declined,"spring marks explicit decline");
        check(f.game.defeats==1 && f.game.revives==0 && f.run.state().endReason!=null,"spring follows normal defeat settlement");
        check(f.ui.progress().revision()==revision,"spring does not grade any word");
        check(!f.journey.ownsFlow() && Regression022.field(f.ui,"scope")==null,"spring releases death and course locks");
        f.journey.chooseDeath024(false);f.journey.chooseDeath024(true);f.journey.tick();
        check(f.game.defeats==1 && !f.journey.interceptDeath(),"double clicks cannot settle twice or reopen");

        Fixture exam=new Fixture(6,true);exam.intercept();exam.journey.chooseDeath024(true);
        check("QUESTIONS".equals(exam.journey.death().stage) && exam.journey.death().index==0,"return enters exam");
        check(has(exam.ui,"我是佩奇 明年再战") && has(exam.ui,"揭晓中文") && !has(exam.ui,"春秋蝉"),"exam has answer and bottom exit");
        String answered=exam.journey.death().current().key;int before=exam.ui.progress().get(answered).forgotten;
        exam.journey.answerDeath(false);exam.journey.chooseDeath024(true);
        check(exam.journey.death().index==1,"repeat enter cannot reset or grade again");
        exam.journey.chooseDeath024(false);
        check(exam.game.defeats==1 && exam.journey.death().index==1,"mid-exam exit settles once");
        MasteryProgress disk=new Storage(exam.storage.directory).loadProgress();
        check(disk.get(answered).forgotten==before+1,"answered miss remains durable");
        for(int i=1;i<exam.journey.death().questions.size();i++){
            ExamSession.Question q=exam.journey.death().questions.get(i);
            check(q.answer==-1 && disk.get(q.key).forgotten==0,"unanswered words are not graded on exit");
        }
        for(int score:new int[]{0,7,8,9,10}) {
            Fixture scored=new Fixture(10,true);scored.intercept();scored.journey.chooseDeath024(true);
            for(int n=0;n<10;n++)scored.journey.answerDeath(n<score);
            int percent=score==10?30:score==9?20:score==8?10:0;
            check("RESULT".equals(scored.journey.death().stage) && scored.journey.death().revivalPercent==percent,"score tier "+score);
            check(!has(scored.ui,"三气归来") && has(scored.ui,"我是佩奇"),"results do not repeat pre-exam choice");
            if(percent==0){scored.journey.tickAt(1);scored.journey.tickAt(1+JourneyController.FAILURE_DIALOGUE_NANOS);}
            else scored.journey.finishDeath(true);
            check(scored.game.defeats==(percent==0?1:0) && scored.game.revives==(percent==0?0:1),"score settlement "+score);
            scored.journey.chooseDeath024(false);scored.journey.finishDeath(true);
            check(scored.game.defeats+scored.game.revives==1,"completed result is idempotent");
        }
        Fixture passed=new Fixture(2,true);passed.intercept();passed.journey.chooseDeath024(true);
        passed.journey.answerDeath(true);passed.journey.answerDeath(true);passed.journey.chooseDeath024(false);
        check(passed.game.revives==0 && passed.game.defeats==1 && passed.journey.death().declined,"can decline a passed result");
        Fixture empty=new Fixture(2,false);empty.intercept();
        check("CHOICE".equals(empty.journey.death().stage),"empty mastered pool still shows choice");
        empty.journey.chooseDeath024(true);check("RESULT".equals(empty.journey.death().stage),"empty exam cannot soft lock");
        empty.journey.chooseDeath024(false);check(empty.game.defeats==1,"empty exam exits");
    }
    static void saves()throws Exception {
        Fixture f=new Fixture(4,true);f.intercept();JourneyRunSave.State atChoice=f.run.onSave();
        JourneyController restored=reload(f,atChoice);
        check("CHOICE".equals(restored.death().stage) && restored.death().index==0,"choice persists through native save");
        restored.chooseDeath024(true);restored.answerDeath(false);
        JourneyController journal=reload(f,atChoice);
        check("QUESTIONS".equals(journal.death().stage) && journal.death().index==1,"stale native save replays chosen exam and answer");
        check(!has(f.ui,"春秋蝉") && has(f.ui,"我是佩奇"),"reloaded exam has no second choice");
        journal.chooseDeath024(false);check(f.game.defeats==1,"restored exam can be declined");
        Fixture old=new Fixture(3,true);old.intercept();
        JourneyRunSave.State legacy=old.run.copy();legacy.death.stage="QUESTIONS";legacy.death.answer(old.ui.progress(),true);
        old.run.commit(legacy);JourneyRunSave.State nativeLegacy=old.run.onSave();
        JourneyController compatible=reload(old,nativeLegacy);
        check("QUESTIONS".equals(compatible.death().stage) && compatible.death().index==1,"old in-progress exam stays in exam");
        compatible.answerDeath(true);compatible.answerDeath(true);compatible.finishDeath(true);
        check(old.game.revives==1,"legacy exam completes");
        for(boolean enter:new boolean[]{false,true}) {
            Fixture fault=new Fixture(3,true);fault.intercept();
            Path j=fault.journal(),saved=j.resolveSibling(j.getFileName()+".held");
            if(Files.exists(j))Files.move(j,saved);Files.createDirectory(j);
            System.out.println("FAULT INJECTION expected: "+(enter?"enter":"decline")+" choice save unavailable");
            fault.journey.chooseDeath024(enter);
            check(fault.journey.error()!=null && fault.game.defeats==0 && fault.game.revives==0,"failed transition cannot settle game");
            check(has(fault.ui,"重试保存并继续") && !has(fault.ui,"三气归来"),"save error exposes only retry");
            Render024.render(fault.ui,"save-error-"+enter,Paths.get("build/previews"));
            Files.delete(j);if(Files.exists(saved))Files.move(saved,j);fault.journey.retry();
            check(fault.journey.error()==null,"save retry clears error");
            check(enter?"QUESTIONS".equals(fault.journey.death().stage):fault.game.defeats==1,"retry completes pending choice");
            fault.journey.retry();check(fault.game.defeats==(enter?0:1),"retry is idempotent");
        }
    }
    static final class InputState implements InvocationHandler {
        final boolean phone;boolean down,just;int x,y;InputState(boolean p){phone=p;}
        public Object invoke(Object o,Method m,Object[] a){String n=m.getName();
            if(n.equals("getX"))return x;if(n.equals("getY"))return y;
            if(n.equals("isTouched"))return phone&&down;if(n.equals("isButtonPressed"))return !phone&&down;
            if(n.equals("justTouched"))return just;return Regression022.defaultValue(m.getReturnType());}
    }
    static void click(Overlay ui,InputState in,String label)throws Exception {
        in.down=false;in.just=false;ui.tickAt(System.nanoTime());Object b=button(ui,label);
        in.x=Math.round((Float)Regression022.field(b,"x")+(Float)Regression022.field(b,"w")/2);
        in.y=Math.round((Float)Regression022.field(ui,"height")-(Float)Regression022.field(b,"y")-(Float)Regression022.field(b,"h")/2);
        long now=System.nanoTime();in.down=true;in.just=in.phone;ui.tickAt(now);
        in.down=false;in.just=false;ui.tickAt(now+20_000_000L);ui.tickAt(now+40_000_000L);
    }
    static void viewport(boolean phone,int width,int height)throws Exception {
        Class<?> settings=Class.forName("com.megacrit.cardcrawl.core.Settings");
        settings.getField("WIDTH").setInt(null,width);settings.getField("HEIGHT").setInt(null,height);
        Gdx.app=Regression022.proxy(Application.class,(p,m,a)->m.getName().equals("getType")?(phone?Application.ApplicationType.Android:Application.ApplicationType.Desktop):Regression022.defaultValue(m.getReturnType()));
        Gdx.graphics=Regression022.proxy(Graphics.class,(p,m,a)->m.getName().equals("getWidth")?width:m.getName().equals("getHeight")?height:Regression022.defaultValue(m.getReturnType()));
        InputState in=new InputState(phone);Gdx.input=Regression022.proxy(Input.class,in);
        String suffix="-"+width+"x"+height;Fixture f=new Fixture(5,true);f.intercept();
        Render024.render(f.ui,"revival-choice"+suffix,Paths.get("build/previews"));
        click(f.ui,in,"三气归来");check("QUESTIONS".equals(f.journey.death().stage),"input enters exam "+suffix);
        Render024.render(f.ui,"revival-exam"+suffix,Paths.get("build/previews"));
        click(f.ui,in,"揭晓中文");Render024.render(f.ui,"revival-answer"+suffix,Paths.get("build/previews"));
        click(f.ui,in,"记住了");check(f.journey.death().index==1,"input grades once "+suffix);
        click(f.ui,in,"我是佩奇");check(f.game.defeats==1 && !f.journey.ownsFlow(),"input exits exam "+suffix);
        Fixture spring=new Fixture(2,true);spring.intercept();click(spring.ui,in,"春秋蝉");
        check(spring.game.defeats==1 && spring.journey.death().index==0,"input spring declines before exam "+suffix);
        for(String choice:new String[]{"PIG","SCROLL"}){
            Course c=JourneyTests.course(2,3);Storage s=new Storage(Files.createTempDirectory("vocab024-route-").toFile());
            s.installCourse(c);Overlay ui=new Overlay(s,c,null,false);
            try{
                JourneyRunSave save=new JourneyRunSave();save.directory(s.directory);save.reset();
                ChallengeTests.Game game=new ChallengeTests.Game();save.bind(game.player(),"fixture");
                ChallengeController route=new ChallengeController(ui,save,game,new Random(7));route.tick();
                check(route.opening(),"new run route opens "+suffix);
                Render024.render(ui,"opening-"+choice+suffix,Paths.get("build/previews"));
                String pigLabel=(String)Regression022.field(button(ui,"回家吧"),"label");
                String craneLabel=(String)Regression022.field(button(ui,"我是个鹤"),"label");
                String pigHint=(String)Regression022.field(button(ui,"回家吧"),"subtitle024");
                String craneHint=(String)Regression022.field(button(ui,"我是个鹤"),"subtitle024");
                check(pigLabel.startsWith("回家吧") && pigHint.contains("猪线") && pigHint.contains("容错高，适合刷词") && pigHint.contains("+10最大生命"),"pig route explains its reward and forgiving word-study role");
                check(craneLabel.startsWith("我是个鹤") && craneHint.contains("鹤线") && craneHint.contains("局内查词机会多") && craneHint.contains("抢分卷"),"crane route explains its in-run checks and reward");
                click(ui,in,choice.equals("PIG")?"回家吧":"我是个鹤");
                check(choice.equals(save.state().challengeChoice) && !route.ownsFlow(),"route input selects "+choice+suffix);
            }finally{ui.pronunciation.close();}
        }
    }
    public static void main(String[] args)throws Exception {
        Regression022.init();
        try {
            states();saves();viewport(false,1920,1080);viewport(false,1366,768);
            viewport(true,1280,720);viewport(true,2340,1080);
            viewport(false,2560,1600);viewport(true,2800,1260);
            System.out.println("PASS REVIVAL024: "+checks+" state/save/input checks; no game or real input");
            Render024.report();
        }finally {for(Fixture f:fixtures)f.ui.pronunciation.close();}
    }
}
