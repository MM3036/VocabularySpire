package vocabularyspire;

import com.badlogic.gdx.*;
import java.lang.reflect.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/** Clickable guide topics, theme colors, return context and desktop/phone layouts. */
public final class GuideUi025 {
    private static int checks;
    private static void check(boolean yes,String message){if(!yes)throw new AssertionError(message);checks++;}

    private static Overlay fixture(Overlay.Mode returnMode,boolean night,int width,int height,boolean phone)throws Exception {
        Class<?> settings=Class.forName("com.megacrit.cardcrawl.core.Settings");
        settings.getField("WIDTH").setInt(null,width);settings.getField("HEIGHT").setInt(null,height);
        Gdx.app=Regression022.proxy(Application.class,(p,m,a)->m.getName().equals("getType")?(phone?Application.ApplicationType.Android:Application.ApplicationType.Desktop):Regression022.defaultValue(m.getReturnType()));
        Gdx.graphics=Regression022.proxy(Graphics.class,(p,m,a)->m.getName().equals("getWidth")?width:m.getName().equals("getHeight")?height:Regression022.defaultValue(m.getReturnType()));
        Course course=Regression022.course(40);
        Storage storage=new Storage(Files.createTempDirectory("vocab025-guide-").toFile());
        storage.installCourse(course);storage.nightTheme=night;
        Overlay ui=new Overlay(storage,course,null,false);
        Regression022.call(ui,"change",new Class<?>[]{Overlay.Mode.class},returnMode);
        Regression022.call(ui,"openGuide",new Class<?>[0]);
        check(Regression022.field(ui,"mode")==Overlay.Mode.GUIDE,"guide opens from "+returnMode);
        check(Regression022.field(ui,"guideReturn")==returnMode,"guide retains its return page");
        return ui;
    }

    private static void directory(Overlay ui,float scale)throws Exception {
        Regression022.call(ui,"layout",new Class<?>[0]);
        List<?> buttons=(List<?>)Regression022.field(ui,"buttons");
        check(buttons.size()==GuideContent025.TITLES.length+1,"all topics and one return action are visible");
        for(int i=0;i<GuideContent025.TITLES.length;i++){
            Object b=buttons.get(i);
            check(GuideContent025.TITLES[i].equals(Regression022.field(b,"label")),"directory topic order "+i);
            check((Boolean)Regression022.field(b,"guideTile025"),"topic is rendered as a clickable tile "+i);
            check((Float)Regression022.field(b,"h")/scale>=50,"topic has a usable horizontal-phone touch target "+i);
        }
        for(Object b:buttons){String label=(String)Regression022.field(b,"label");
            check(!label.contains("上一页")&&!label.contains("下一页")&&!label.contains("完成引导"),"guide has no page-turn control");}
    }

    private static String render(Overlay ui,String name)throws Exception {
        Render024.render(ui,name,Paths.get("build/previews"));
        return new String(Files.readAllBytes(Paths.get("build/previews",name+".svg")),java.nio.charset.StandardCharsets.UTF_8);
    }

    private static void viewport(boolean phone,int width,int height)throws Exception {
        float scale=Math.min(width/1920.0f,height/1080.0f);
        Overlay ui=fixture(Overlay.Mode.SETTINGS,false,width,height,phone);
        Revival024.InputState input=new Revival024.InputState(phone);Gdx.input=Regression022.proxy(Input.class,input);
        directory(ui,scale);
        String day=render(ui,"guide-day-"+width+"x"+height);
        for(int i=0;i<GuideContent025.TITLES.length;i++){
            Revival024.click(ui,input,GuideContent025.TITLES[i]);
            check((Integer)Regression022.field(ui,"guidePage")==i,"tap opens topic directly: "+GuideContent025.TITLES[i]);
        }
        check(GuideContent025.BODIES[6].contains("至少")&&GuideContent025.BODIES[6].contains("2次"),"cross-act guide explains the pressure threshold");
        check(GuideContent025.BODIES[7].contains("答对")&&GuideContent025.BODIES[7].contains("答错"),"pressure guide distinguishes clearing and retaining pressure");
        check(GuideContent025.BODIES[10].contains("恩？刘晓燕")&&GuideContent025.BODIES[10].contains("我是佩奇"),"guide retains the revival-event wording");
        check(GuideContent025.BODIES[12].contains("CSV")&&GuideContent025.BODIES[12].contains("ZIP"),"guide lists supported import formats");
        check(GuideContent025.BODIES[13].contains("错误数")&&GuideContent025.TIPS[13].contains("不改变导入单词"),"export report remains directly re-importable");
        ui.storage.nightTheme=true;
        String night=render(ui,"guide-night-"+width+"x"+height);
        check(!day.equals(night),"night theme changes guide colors "+width+"x"+height);
        Revival024.click(ui,input,"报告导出");
        check((Integer)Regression022.field(ui,"guidePage")==13,"night guide topic click still works");
        Revival024.click(ui,input,"返回学习设置");
        check(Regression022.field(ui,"mode")==Overlay.Mode.SETTINGS,"return button restores settings context");
        ui.pronunciation.close();
    }

    private static void returnContexts(boolean phone,int width,int height)throws Exception {
        for(Overlay.Mode mode:new Overlay.Mode[]{Overlay.Mode.DIFFICULTY,Overlay.Mode.TRANSFER}){
            Overlay ui=fixture(mode,true,width,height,phone);
            Revival024.InputState input=new Revival024.InputState(phone);Gdx.input=Regression022.proxy(Input.class,input);
            String label=mode==Overlay.Mode.DIFFICULTY?"返回难度设置":"返回导入与导出";
            Revival024.click(ui,input,label);
            check(Regression022.field(ui,"mode")==mode,"return button restores "+mode);
            ui.pronunciation.close();
        }
    }

    public static void main(String[] args)throws Exception {
        Regression022.init();
        check(GuideContent025.TITLES.length==14&&GuideContent025.BODIES.length==14&&GuideContent025.TIPS.length==14,"all directory entries have matching descriptions");
        viewport(false,1920,1080);returnContexts(false,1920,1080);
        viewport(false,1366,768);
        viewport(true,1280,720);returnContexts(true,1280,720);
        viewport(true,2340,1080);
        System.out.println("PASS GUIDE UI 025: "+checks+" topic/input/theme/return checks across desktop and Android horizontal viewports; no game or real input");
    }
}
