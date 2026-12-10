package vocabularyspire;

import java.lang.reflect.*;

/** Callbacks for the existing desktop/mobile input system. */
final class Patch022 {
    static Runnable action(final Overlay ui,final String name){
        return new Runnable(){public void run(){
            try{Method m=Overlay.class.getDeclaredMethod(name);m.setAccessible(true);m.invoke(ui);}
            catch(InvocationTargetException e){throw new IllegalStateException(e.getCause());}
            catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }};
    }
    static Runnable action(final Overlay ui,final String name,final Class<?>[] types,final Object[] args){
        return new Runnable(){public void run(){
            try{Method m=Overlay.class.getDeclaredMethod(name,types);m.setAccessible(true);m.invoke(ui,args);}
            catch(InvocationTargetException e){throw new IllegalStateException(e.getCause());}
            catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        }};
    }
    static String status(Storage storage,ScreeningLibrary.Source source){
        try{return ReviewHistory022.get(storage).status(source);}
        catch(Exception e){VocabularySpire.log("review status",e);return "刷词记录暂时无法读取";}
    }
    static int remaining(Storage storage,ScreeningLibrary.Source source){
        try{return ReviewHistory022.get(storage).remaining(source);}
        catch(Exception e){throw new IllegalStateException("无法读取刷词记录，原文件已保留",e);}
    }
    static void slow(String name,long started){
        long elapsed=System.nanoTime()-started;
        if(elapsed>=80000000L)VocabularySpire.log("slow "+name+": "+(elapsed/1000000L)+" ms");
    }
    private Patch022(){}
}
