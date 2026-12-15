package vocabularyspire;

import com.badlogic.gdx.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.file.Files;
import java.util.*;

/** Input is delivered only to disposable libGDX proxies, never to a real window. */
final class UiFlows022 {
    private static int checks;
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);checks++;}
    private static final class InputState implements InvocationHandler {
        final boolean phone; boolean down,just;int x,y;
        InputState(boolean phone){this.phone=phone;}
        public Object invoke(Object p,Method m,Object[] args){
            String n=m.getName();
            if(n.equals("getX"))return x;if(n.equals("getY"))return y;
            if(n.equals("isTouched"))return phone&&down;
            if(n.equals("isButtonPressed"))return !phone&&down;
            if(n.equals("justTouched"))return just;
            return Regression022.defaultValue(m.getReturnType());
        }
    }
    private static Object button(Overlay ui,String prefix)throws Exception{
        for(Object b:(List<?>)Regression022.field(ui,"buttons"))
            if(((String)Regression022.field(b,"label")).startsWith(prefix))return b;
        throw new AssertionError("missing button: "+prefix+" in "+Regression022.field(ui,"mode"));
    }
    private static void click(Overlay ui,InputState input,String label)throws Exception {
        input.down=false;input.just=false;ui.tickAt(System.nanoTime());
        Object b=button(ui,label);check((Boolean)Regression022.field(b,"enabled"),"button enabled: "+label);
        input.x=Math.round((Float)Regression022.field(b,"x")+(Float)Regression022.field(b,"w")/2);
        input.y=Math.round((Float)Regression022.field(ui,"height")-(Float)Regression022.field(b,"y")-(Float)Regression022.field(b,"h")/2);
        long now=System.nanoTime();input.down=true;input.just=input.phone;ui.tickAt(now);
        input.down=false;input.just=false;ui.tickAt(now+20_000_000L);ui.tickAt(now+40_000_000L);
    }
    private static void scenario(boolean phone)throws Exception{
        int width=phone?1280:1920,height=phone?720:1080;
        Class<?> settings=Class.forName("com.megacrit.cardcrawl.core.Settings");
        settings.getField("WIDTH").setInt(null,width);settings.getField("HEIGHT").setInt(null,height);
        Gdx.app=Regression022.proxy(Application.class,(p,m,a)->m.getName().equals("getType")?(phone?Application.ApplicationType.Android:Application.ApplicationType.Desktop):Regression022.defaultValue(m.getReturnType()));
        Gdx.graphics=Regression022.proxy(Graphics.class,(p,m,a)->m.getName().equals("getWidth")?width:m.getName().equals("getHeight")?height:Regression022.defaultValue(m.getReturnType()));
        InputState input=new InputState(phone);Gdx.input=Regression022.proxy(Input.class,input);
        Course c=Regression022.course(6);Storage storage=new Storage(Files.createTempDirectory("vocab022-ui-").toFile());storage.installCourse(c);
        Overlay ui=new Overlay(storage,c,null,!phone);
        ScreeningLibrary.Group group=new ScreeningLibrary.Group("ui022","测试专项",c.chapters);
        Regression022.set(ui,"screeningGroup",group);
        Regression022.call(ui,"chooseScreeningSource",new Class<?>[]{int.class},-1);
        try{
            click(ui,input,"开始刷全部");click(ui,input,"在当前界面刷词");
            ScreeningBatch batch=(ScreeningBatch)Regression022.field(ui,"screeningBatch");
            click(ui,input,"揭晓中文");click(ui,input,"记住了");
            check(batch.answered()==1,"one press/release grades exactly once");
            check(ReviewHistory022.get(storage).count(group.source(-1))==1,"UI answer updates source counter");
            click(ui,input,"揭晓中文");click(ui,input,"没有记住");
            check(batch.answered()==2&&batch.missedCount()==1,"both answer buttons advance without duplicate grading");
            click(ui,input,"保存并退出");
            Regression022.call(ui,"chooseScreeningSource",new Class<?>[]{int.class},-1);
            click(ui,input,"继续本批");
            batch=(ScreeningBatch)Regression022.field(ui,"screeningBatch");
            check(batch.answered()==2,"pause/reopen resumes durable batch");
            while(!batch.finished()){click(ui,input,"揭晓中文");click(ui,input,"记住了");}
            check(Regression022.field(ui,"mode")==Overlay.Mode.SCREEN_COMPLETE,"final grade opens result page");
            ui.tick();check(!(Boolean)Regression022.field(button(ui,"选择下一批"),"enabled"),"no next batch after all words reviewed");
            check(Patch022.status(storage,group.source(-1)).contains("6 / 6"),"readable reviewed/total counter");
            click(ui,input,"从本专项开头重刷");
            check(ReviewHistory022.get(storage).count(group.source(-1))==0,"restart button resets selected source");
            click(ui,input,"自定义词数");
            for(String digit:new String[]{"1","2","3","4","5","6","7","8","9","清空","0","退格"})button(ui,digit);
            check(((List<?>)Regression022.field(ui,"buttons")).size()==14,"redesigned number pad has 12 keys and two separate actions");
            Object one=button(ui,"1"),two=button(ui,"2"),four=button(ui,"4"),clear=button(ui,"清空"),backspace=button(ui,"退格");
            check((Float)Regression022.field(two,"x")>(Float)Regression022.field(one,"x"),"keypad columns have increasing positions");
            check((Float)Regression022.field(four,"y")<(Float)Regression022.field(one,"y"),"keypad rows have decreasing positions");
            Object start=button(ui,"输入词数后开始"),back=button(ui,"返回选择");
            check((Float)Regression022.field(back,"x")>(Float)Regression022.field(start,"x")+(Float)Regression022.field(start,"w"),"start and back actions are separate and evenly spaced");
            click(ui,input,"2");click(ui,input,"0");click(ui,input,"0");
            check((Integer)Regression022.call(ui,"requestedScreeningSize",new Class<?>[0])==200,"custom keypad accepts three-digit amounts");
            check(((String)Regression022.field(button(ui,"开始刷 6 词"),"label")).equals("开始刷 6 词"),"custom amount is capped to remaining words");
            click(ui,input,"退格");check((Integer)Regression022.call(ui,"requestedScreeningSize",new Class<?>[0])==20,"backspace removes only the last digit");
            click(ui,input,"清空");check((Integer)Regression022.call(ui,"requestedScreeningSize",new Class<?>[0])==0,"clear resets custom amount");
            click(ui,input,"2");click(ui,input,"0");click(ui,input,"0");click(ui,input,"开始刷 6 词");
            check(Regression022.field(ui,"mode")==Overlay.Mode.SCREEN_METHOD && (Integer)Regression022.field(ui,"pendingBatchSize")==6,"custom start opens method selection with capped amount");
            click(ui,input,"返回选词数");click(ui,input,"返回选择");
            // Tower scheduling uses a noncontiguous set and persists the next-run selection.
            MasteryProgress p=ui.progress();p.answer(c.chapters.get(0).wordKey(2),false);storage.saveProgress(p);
            click(ui,input,"开始刷全部");click(ui,input,"边爬塔边刷词");
            Course catalog=(Course)Regression022.field(ui,"catalog");String next=storage.loadNextRunBook();
            CoursePart tower=null;for(CoursePart part:catalog.parts)if(part.name.startsWith("爬塔刷词 · "))tower=part;
            check(tower!=null&&tower.totalWords==5&&next==null,"tower batch omits reviewed words and is added immediately without next-run preselection");
            for(Chapter ch:tower.chapters)for(Word w:ch.words)check(!w.english.equals("word_2"),"tower order skips noncontiguous reviewed index");
            p.answer(tower.chapters.get(0).wordKey(3),true);storage.saveProgress(p);
            Regression022.call(ui,"chooseScreeningSource",new Class<?>[]{int.class},-1);
            batch=(ScreeningBatch)Regression022.field(ui,"screeningBatch");
            check(batch.answered()==1&&ReviewHistory022.get(storage).count(group.source(-1))==2,"tower answer appears on return to source");
            Storage reload=new Storage(storage.directory);reload.loadProgress();
            check(ReviewHistory022.get(reload).count(group.source(-1))==2,"UI/tower counters survive a process-style reload");
            check(StudyExport.snapshot(c,p).text().startsWith("单词,释义,错误数"),"same CSV schema on desktop and phone branches");
        }finally{ui.pronunciation.close();}
        System.out.println("PASS UI: "+(phone?"Android touch proxy":"desktop mouse proxy")+" answer/resume/restart/tower sync");
    }
    static void run()throws Exception{
        try{scenario(false);scenario(true);}finally{
            Class<?> settings=Class.forName("com.megacrit.cardcrawl.core.Settings");settings.getField("WIDTH").setInt(null,1920);settings.getField("HEIGHT").setInt(null,1080);Regression022.init();
        }
        System.out.println("PASS: "+checks+" simulated input checks; no real input or game window");
    }
}
