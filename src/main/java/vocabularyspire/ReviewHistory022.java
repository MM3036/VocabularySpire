package vocabularyspire;

import java.io.*;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Persistent word identity, independent of chapter regrouping and a run's resets. */
final class ReviewHistory022 {
    private static final Map<Storage,ReviewHistory022> INSTANCES=new WeakHashMap<Storage,ReviewHistory022>();
    private final WeakReference<Storage> storage;
    private final Map<String,Boolean> answers=new HashMap<String,Boolean>();
    private final Map<String,Boolean> pending=new LinkedHashMap<String,Boolean>();
    private final Map<String,String> counts=new HashMap<String,String>();
    private final Map<String,String> pendingCounts=new LinkedHashMap<String,String>();
    private final Map<String,Long> resets=new HashMap<String,Long>();
    private long epoch;
    private final IdentityHashMap<Word,String> wordKeys=new IdentityHashMap<Word,String>();
    private final File file;
    private boolean migrate;
    private long revision;
    private ScreeningLibrary.Source countedSource;
    private long countedRevision=-1;
    private int counted;
    private ReviewHistory022(Storage value)throws IOException {
        storage=new WeakReference<Storage>(value);file=new File(value.directory,"review-history.properties");migrate=!file.exists();
        if(file.isFile()) {
            Properties p=new Properties();try(InputStream in=new FileInputStream(file)){p.load(in);}
            for(String key:p.stringPropertyNames())if(key.matches("[0-9a-f]{64}")&&("0".equals(p.getProperty(key))||"1".equals(p.getProperty(key))))answers.put(key,"1".equals(p.getProperty(key)));
            for(String key:p.stringPropertyNames())if(key.matches("grade\\.[0-9a-f]{64}\\.[0-9a-f]{64}"))counts.put(key.substring(6),p.getProperty(key));
            try{epoch=Long.parseLong(p.getProperty("epoch","0"));for(String k:p.stringPropertyNames())if(k.matches("reset\\.[0-9a-f]{64}"))resets.put(k.substring(6),Long.parseLong(p.getProperty(k)));}catch(NumberFormatException e){throw new IOException("刷词重置记录无效",e);}
        }
    }
    static synchronized ReviewHistory022 get(Storage s)throws IOException {
        ReviewHistory022 h=INSTANCES.get(s);if(h==null){h=new ReviewHistory022(s);INSTANCES.put(s,h);}return h;
    }
    static String key(Word word){return Chapter.hash(word.english.trim().toLowerCase(Locale.ROOT)+"\u0000"+word.meaning.trim());}
    static String key(String chapterKey){int at=chapterKey.lastIndexOf('.');String v=at<0?chapterKey:chapterKey.substring(at+1);return v.matches("[0-9a-f]{64}")?v:null;}
    private String wordKey(Word word){String k=wordKeys.get(word);if(k==null){k=key(word);wordKeys.put(word,k);}return k;}
    void mark(String k,boolean correct){if(k!=null&&!Objects.equals(answers.get(k),correct)){answers.put(k,correct);pending.put(k,correct);revision++;}}
    boolean seen(Word w){return answers.containsKey(wordKey(w));}
    boolean correct(Word w){return Boolean.TRUE.equals(answers.get(wordKey(w)));}
    long epoch(){return epoch;}
    boolean allows(Word w,long batchEpoch){Long reset=resets.get(wordKey(w));return reset==null||batchEpoch>=reset;}
    int count(ScreeningLibrary.Source s){if(s!=countedSource||revision!=countedRevision){counted=0;for(Word w:s.words)if(seen(w))counted++;countedSource=s;countedRevision=revision;}return counted;}
    int remaining(ScreeningLibrary.Source s){return s.words.size()-count(s);}
    String status(ScreeningLibrary.Source s){return "已刷 "+count(s)+" / "+s.words.size()+" · 剩余 "+remaining(s)+" 词";}
    void loaded(MasteryProgress progress){
        for(String k:progress.properties().stringPropertyNames())if(k.matches("[0-9a-f]{64}\\.[0-9a-f]{64}")){
            MasteryProgress.Record r=progress.get(k);String value=r.remembered+","+r.forgotten;String old=counts.put(k,value);
            if(!value.equals(old)){pendingCounts.put(k,value);if(r.reviewSeen||r.remembered>0||r.forgotten>0)mark(key(k),r.streak>0);}
        }
        tryFlush(migrate);
    }
    void saved(Map<String,MasteryProgress.Record> changes){
        for(Map.Entry<String,MasteryProgress.Record> e:changes.entrySet()){
            MasteryProgress.Record r=e.getValue();String c=r.remembered+","+r.forgotten;
            String old=counts.put(e.getKey(),c);
            if(!c.equals(old))pendingCounts.put(e.getKey(),c);
            if(!c.equals(old)&&(r.remembered>0||r.forgotten>0))mark(key(e.getKey()),r.streak>0);
        }
        tryFlush(false);
    }
    void syncAll(MasteryProgress progress){
        for(String k:progress.properties().stringPropertyNames()) if(k.matches("[0-9a-f]{64}\\.[0-9a-f]{64}")){
            MasteryProgress.Record r=progress.get(k);String c=r.remembered+","+r.forgotten;String old=counts.put(k,c);
            if(!c.equals(old)&&(r.remembered>0||r.forgotten>0)) mark(key(k),r.streak>0);
        }
        tryFlush(false);
    }
    void flush()throws IOException{flush(false);}
    private void flush(boolean create)throws IOException {
        if(pending.isEmpty()&&pendingCounts.isEmpty()&&!create)return;
        StringBuilder b=new StringBuilder("\n");for(Map.Entry<String,Boolean> e:pending.entrySet())b.append(e.getKey()).append('=').append(e.getValue()?'1':'0').append('\n');
        for(Map.Entry<String,String> e:pendingCounts.entrySet())b.append("grade.").append(e.getKey()).append('=').append(e.getValue()).append('\n');
        try(FileOutputStream out=new FileOutputStream(file,true)){out.write(b.toString().getBytes(StandardCharsets.US_ASCII));out.getFD().sync();}pending.clear();pendingCounts.clear();migrate=false;
    }
    void tryFlush(){tryFlush(false);}
    private void tryFlush(boolean create){try{flush(create);}catch(IOException|SecurityException e){Storage s=storage.get();if(s!=null)s.warning="刷词同步暂未写入，将在下次保存时重试。";VocabularySpire.log("review history save",e);}}
    void reset(ScreeningLibrary.Source source)throws IOException {
        Map<String,Boolean> next=new HashMap<String,Boolean>(answers);for(Word w:source.words)next.remove(wordKey(w));
        Properties p=new Properties();for(Map.Entry<String,Boolean> e:next.entrySet())p.setProperty(e.getKey(),e.getValue()?"1":"0");
        for(Map.Entry<String,String> e:counts.entrySet())p.setProperty("grade."+e.getKey(),e.getValue());
        Map<String,Long> resetNext=new HashMap<String,Long>(resets);long nextEpoch=epoch+1;
        for(Word w:source.words)resetNext.put(wordKey(w),nextEpoch);
        p.setProperty("epoch",Long.toString(nextEpoch));for(Map.Entry<String,Long> e:resetNext.entrySet())p.setProperty("reset."+e.getKey(),e.getValue().toString());
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();p.store(bytes,"VocabularySpire word review history");
        ProgressIO022.atomic(file,bytes.toByteArray());
        answers.clear();answers.putAll(next);pending.clear();pendingCounts.clear();migrate=false;revision++;
        resets.clear();resets.putAll(resetNext);epoch=nextEpoch;
    }
}
