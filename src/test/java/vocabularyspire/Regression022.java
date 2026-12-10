package vocabularyspire;

import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.utils.GdxNativesLoader;
import java.lang.reflect.*;
import java.nio.file.*;
import java.nio.file.Files;
import java.util.*;

public final class Regression022 {
    static Object defaultValue(Class<?> c) {
        if (c == boolean.class) return false;
        if (c == int.class) return 0;
        if (c == long.class) return 0L;
        if (c == float.class) return 0f;
        if (c == double.class) return 0d;
        return null;
    }
    static <T> T proxy(Class<T> type, InvocationHandler h) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, h));
    }
    static void init() {
        GdxNativesLoader.load();
        Gdx.gl = Gdx.gl20 = proxy(GL20.class, (p,m,a) -> m.getName().equals("glGenTexture") ? 1 : defaultValue(m.getReturnType()));
        Gdx.app = proxy(Application.class, (p,m,a) -> m.getName().equals("getType") ? Application.ApplicationType.Desktop : defaultValue(m.getReturnType()));
        Gdx.graphics = proxy(Graphics.class, (p,m,a) -> m.getName().equals("getWidth") ? 1920 : m.getName().equals("getHeight") ? 1080 : defaultValue(m.getReturnType()));
        Gdx.input = proxy(Input.class, (p,m,a) -> defaultValue(m.getReturnType()));
        System.setProperty("vocabularyspire.test.gameReady", "true");
    }
    static Course course(int size) {
        List<Word> words = new ArrayList<Word>();
        for (int i=0;i<size;i++) words.add(new Word("word_"+i, "释义 "+i));
        return WordGroups.book("测试词表", "test-022", words);
    }
    static Object field(Object object, String name) throws Exception {
        Field f=object.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(object);
    }
    static void set(Object object, String name, Object value) throws Exception {
        Field f=object.getClass().getDeclaredField(name); f.setAccessible(true); f.set(object,value);
    }
    static Object call(Object object, String name, Class<?>[] types, Object... args) throws Exception {
        Method m=object.getClass().getDeclaredMethod(name,types); m.setAccessible(true);
        try { return m.invoke(object,args); } catch(InvocationTargetException e) { throw new RuntimeException(e.getCause()); }
    }
    static void perf(String name, int count, Work work) throws Exception {
        long[] ns=new long[count];
        for(int i=0;i<count;i++){long t=System.nanoTime();work.run();ns[i]=System.nanoTime()-t;}
        Arrays.sort(ns); long sum=0;for(long n:ns)sum+=n;
        System.out.printf(Locale.ROOT,"PERF %s mean=%.3fms p95=%.3fms max=%.3fms%n",name,sum/count/1e6,ns[(int)Math.ceil(count*.95)-1]/1e6,ns[count-1]/1e6);
    }
    interface Work { void run() throws Exception; }
    static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    static ScreeningLibrary.Source source(Course course){
        return new ScreeningLibrary.Group("test-source","测试专项",course.chapters).source(-1);
    }
    static void functional() throws Exception {
        Path directory=Files.createTempDirectory("vocab-022-functional-");
        List<Word> words=Arrays.asList(new Word("comma,word","释义, 逗号"),new Word("quote","引号 \"测试\""),new Word("line","第一行\n第二行"));
        Course course=WordGroups.book("功能词表","functional-022",words);
        Storage storage=new Storage(directory.toFile());storage.installCourse(course);
        MasteryProgress progress=storage.loadProgress();
        progress.answer(course.chapters.get(0).wordKey(0),false);
        progress.answer(course.chapters.get(0).wordKey(0),false);
        storage.saveProgress(progress);
        String csv=ReportCsv022.csv(course,progress,false);
        check(csv.contains("错误数"),"CSV header has error count");
        check(csv.contains(",2\r\n"),"CSV contains cumulative error count");
        List<Word> roundtrip=ReportCsv022.parse(csv);
        check(roundtrip.size()==3 && "释义, 逗号".equals(roundtrip.get(0).meaning),"CSV roundtrip ignores error column");
        ScreeningLibrary.Source source=source(course);
        ReviewHistory022.get(storage).reset(source);
        ScreeningBatch batch=ScreeningBatch.begin(storage,source,null,2);
        Word first=batch.current();batch.answer(storage,0,true);
        check(ReviewHistory022.get(storage).count(source)==1,"tower/batch review ledger sync");
        ScreeningBatch next=ScreeningBatch.begin(storage,source,null,2);
        check(next.size==2 && !next.current().english.equals(first.english),"next batch skips tower-reviewed word");
        ReviewHistory022.get(storage).reset(source);
        check(ReviewHistory022.get(storage).count(source)==0,"reset clears only selected source");
        System.out.println("FUNCTIONAL PASS csv/history/reset");
    }
    public static void main(String[] args) throws Exception {
        init();
        functional();
        Integration022.run();
        UiFlows022.run();
        for(int size:new int[]{500,10000}) {
            Path directory=Files.createTempDirectory("vocab-022-perf-");
            Course course=course(size);
            Storage storage=new Storage(directory.toFile());storage.installCourse(course);
            storage.reviewMode=true; storage.reviewGuideSeen=true;
            storage.healthRules.rewardHp=storage.healthRules.penaltyHp=0;
            Overlay ui=new Overlay(storage,course,null,false);
            JourneyRunSave run=new JourneyRunSave();
            JourneyTests.Game game=new JourneyTests.Game();game.max=game.hp=10000;
            JourneyController journey=new JourneyController(ui,run,game,new Random(4),true);journey.tick();
            JourneyRunSave.State filled=run.copy();
            for(Chapter chapter:course.chapters)for(int i=0;i<chapter.words.size();i++)filled.observations.put(chapter.wordKey(i),"1,1,1,0,0");
            run.commit(filled);
            RoomStudyController rooms=new RoomStudyController(ui,run,journey,game,new Random(8));rooms.enter();rooms.start(100);
            final int[] answer={0};
            perf("room-answer-"+size,40,()->{rooms.answer(answer[0]++%3!=0);if(rooms.error()!=null)throw new AssertionError(rooms.error());});
            perf("journey-commit-"+size,15,()->run.commit(run.copy()));
            String key=course.chapters.get(0).wordKey(0);
            perf("progress-write-"+size,20,()->{ui.progress().answer(key,true);storage.saveProgress(ui.progress());});
            ui.pronunciation.close();
            System.out.println("FIXTURE directory="+directory);
        }
    }
}
