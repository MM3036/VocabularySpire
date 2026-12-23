package vocabularyspire;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class ReportCsv022 {
    private static String quote(String s){return "\""+s.replace("\"","\"\"")+"\"";}
    private static StringBuilder header(){return new StringBuilder("\ufeff单词,释义,错误数\r\n");}
    private static void row(StringBuilder b,Word w,int errors){b.append(quote(w.english)).append(',').append(quote(w.meaning)).append(',').append(errors).append("\r\n");}
    static String csv(Course course,MasteryProgress progress,boolean missedOnly){
        class Entry{Word word;int errors;Entry(Word w,int n){word=w;errors=n;}}
        List<Entry> rows=new ArrayList<Entry>();
        for(Chapter c:course.chapters)for(int i=0;i<c.words.size();i++){int n=progress.get(c.wordKey(i)).forgotten;if(!missedOnly||n>0)rows.add(new Entry(c.words.get(i),n));}
        Collections.sort(rows,(a,b)->Integer.compare(b.errors,a.errors));StringBuilder b=header();for(Entry e:rows)row(b,e.word,e.errors);return b.toString();
    }
    private static StudyExport.Snapshot snapshot(String csv,int count,boolean report){
        try{Constructor<StudyExport.Snapshot> c=StudyExport.Snapshot.class.getDeclaredConstructor(byte[].class,int.class,boolean.class);c.setAccessible(true);return c.newInstance(csv.getBytes(StandardCharsets.UTF_8),count,report);}catch(Exception e){throw new IllegalStateException(e);}
    }
    static StudyExport.Snapshot report(Course course,MasteryProgress progress,JourneyRunSave.State state,boolean missedOnly){
        StringBuilder b=header();int count=0;Set<String> included=new HashSet<>();
        for(Chapter c:course.chapters)for(int i=0;i<c.words.size();i++){
            String key=c.wordKey(i);included.add(key);long n=state.runFailures.containsKey(key)?state.runFailures.get(key):0;
            if(missedOnly&&state.reportOnlyFailures!=null&&state.reportOnlyFailures.containsKey(key))n+=state.reportOnlyFailures.get(key);
            if(!missedOnly||n>0){row(b,c.words.get(i),(int)Math.min(Integer.MAX_VALUE,n));count++;}
        }
        if(state.missedWords!=null)for(Map.Entry<String,String> miss:state.missedWords.entrySet()){
            if(!included.contains(miss.getKey())&&state.misses(miss.getKey())>0){row(b,BoneDragonStore.decode(miss.getValue()),state.misses(miss.getKey()));count++;}
        }
        return snapshot(b.toString(),count,true);
    }
    static StudyExport.Snapshot words(List<Word> words,boolean errors){
        StringBuilder b=errors?header():new StringBuilder("\ufeff单词,释义\r\n");
        for(Word w:words)if(errors)row(b,w,1);else b.append(quote(w.english)).append(',').append(quote(w.meaning)).append("\r\n");
        return snapshot(b.toString(),words.size(),false);
    }
    private static Object invoke(String name,Class<?>[] types,Object... args)throws IOException{
        try{Method m=WordLists.class.getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(null,args);}catch(InvocationTargetException e){if(e.getCause() instanceof IOException)throw(IOException)e.getCause();throw new IOException(e.getCause());}catch(ReflectiveOperationException e){throw new IOException(e);}
    }
    private static boolean wordHeader(String s){return Arrays.asList("word","english","front","英文","单词","英文单词","单词/词组").contains(s.trim().toLowerCase(Locale.ROOT));}
    private static boolean meaningHeader(String s){return Arrays.asList("meaning","chinese","back","中文","释义","中文释义").contains(s.trim().toLowerCase(Locale.ROOT));}
    @SuppressWarnings("unchecked")
    static List<Word> parse(String text)throws IOException {
        if(text==null)throw new IOException("没有读取到文字");if(text.length()>WordLists.MAX_BYTES)throw new IOException("词表太大");if(text.startsWith("\ufeff"))text=text.substring(1);
        char delimiter=(Character)invoke("delimiter",new Class<?>[]{String.class},text);
        List<List<String>> input=(List<List<String>>)invoke("rows",new Class<?>[]{String.class,char.class},text,delimiter);
        List<Word> words=new ArrayList<Word>();Set<String> seen=new HashSet<String>();int line=0,wordColumn=0,meaningColumn=1;boolean report=false;
        for(List<String> cells:input){
            line++;String first=cells.get(0).trim();if((first.isEmpty()&&cells.size()==1)||first.startsWith("#"))continue;
            int wh=-1,mh=-1;boolean stats=false;for(int i=0;i<cells.size();i++){String h=cells.get(i).trim();if(wordHeader(h))wh=i;if(meaningHeader(h))mh=i;if(Arrays.asList("错误数","错误次数","累计错误次数","本局错误次数","本局普通错误","errors","error_count").contains(h.toLowerCase(Locale.ROOT)))stats=true;}
            if(wh>=0&&mh>=0){report=true;wordColumn=wh;meaningColumn=mh;continue;}
            if(cells.size()<2||wordColumn>=cells.size()||meaningColumn>=cells.size())throw new IOException("第 "+line+" 行缺少单词或释义列");
            String english=cells.get(wordColumn).trim();String meaning;
            if(report)meaning=cells.get(meaningColumn).trim();else{StringBuilder b=new StringBuilder();for(int i=1;i<cells.size();i++){if(i>1)b.append(delimiter==','?", ":" / ");b.append(cells.get(i).trim());}meaning=b.toString().trim();}
            if(english.isEmpty()||meaning.isEmpty())throw new IOException("第 "+line+" 行的英文或中文为空");if(english.length()>200||meaning.length()>2000)throw new IOException("第 "+line+" 行过长，请检查文件格式");
            if(seen.add(english.toLowerCase(Locale.ROOT)+'\u0000'+meaning))words.add(new Word(english,meaning));if(words.size()>50000)throw new IOException("词条数量不能超过 50000");
        }
        if(words.isEmpty())throw new IOException("词表里没有有效词条");return words;
    }
}
