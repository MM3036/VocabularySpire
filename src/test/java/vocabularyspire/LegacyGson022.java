package vocabularyspire;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.lang.reflect.Method;
import java.nio.file.*;

/** Exercise abandoned-run commits with the Gson version shipped by the game. */
public final class LegacyGson022 {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    public static void main(String[] args)throws Exception{
        Regression022.init();
        try{JsonObject.class.getMethod("size");throw new AssertionError("fixture must resolve the game's older Gson");}
        catch(NoSuchMethodException expected){checks++;}
        JsonObject empty=new JsonObject();check(empty.entrySet().isEmpty(),"old Gson JsonObject Collection API remains available");
        JsonArray removed=new JsonArray();check(removed.size()==0,"old Gson JsonArray size API remains available");

        Course course=Course.single("尚未完成",WordLists.parse("alpha,甲\nbeta,乙\n"));
        Storage storage=new Storage(Files.createTempDirectory("vocab022-legacy-abandon-").toFile());storage.installCourse(course);
        Overlay ui=new Overlay(storage,course,null,false);JourneyRunSave run=new JourneyRunSave();JourneyTests.Game game=new JourneyTests.Game();
        JourneyController journey=new JourneyController(ui,run,game,new java.util.Random(7),true);
        try{
            journey.tick();
            JourneyRunSave.State unfinished=run.copy();unfinished.initialized=true;
            journey.abandonSavedRun(unfinished);
            check(journey.error()==null,"abandoning an unfinished run commits with game Gson");
            check("放弃本局".equals(run.state().endReason),"abandoning run reaches its terminal state");
            check(run.state().reportAsked,"abandoning run opens its normal report flow");
        }finally{ui.pronunciation.close();}

        Course fresh=Course.single("新词组",WordLists.parse("gamma,丙\ndelta,丁\n"));
        Storage secondStorage=new Storage(Files.createTempDirectory("vocab022-legacy-scope-").toFile());secondStorage.installCourse(fresh);
        Overlay secondUi=new Overlay(secondStorage,fresh,null,false);JourneyRunSave secondRun=new JourneyRunSave();JourneyTests.Game secondGame=new JourneyTests.Game();
        JourneyController second=new JourneyController(secondUi,secondRun,secondGame,new java.util.Random(9),true);
        try{
            second.tick();secondUi.newRun();
            java.util.Set<String> selected=new java.util.HashSet<String>();selected.add(fresh.chapters.get(0).id);
            second.selectScope(selected);
            check(second.error()==null,"starting a fresh word group commits with game Gson");
            check(secondRun.state().scopeReady,"new word group finishes its reset transaction");
        }finally{secondUi.pronunciation.close();}
        System.out.println("PASS LEGACY GSON: "+checks+" real-game Gson / abandon / new-group commit checks");
        // The actual game Gson must also replay deltas, null fields and removals.
        Integration022.run();
        UiFlows022.run();
    }
}
