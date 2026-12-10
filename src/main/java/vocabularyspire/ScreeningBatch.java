package vocabularyspire;

import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;

/** Resumable batch with an explicit word order; tower answers can arrive in any order. */
final class ScreeningBatch {
    final ScreeningLibrary.Source source;
    final String id;
    final int start;
    final int size;
    private final int[] indices;
    private final BitSet tested;
    private final BitSet wrong;
    private int answered;
    private long epoch;
    private ScreeningBatch(ScreeningLibrary.Source source,String id,int[] indices,BitSet tested,BitSet wrong) {
        this.source=source;this.id=id;this.indices=indices;this.size=indices.length;
        this.start=size==0?0:indices[0];this.tested=tested;this.wrong=wrong;this.answered=tested.cardinality();
    }
    static ScreeningBatch begin(Storage storage,ScreeningLibrary.Source source,ScreeningBatch previous,int requested) throws IOException {
        ReviewHistory022 history=ReviewHistory022.get(storage);
        if(requested<1 || requested>50000)throw new IllegalArgumentException("请选择有效词数");
        int[] selected=new int[Math.min(requested,history.remaining(source))];int count=0;
        for(int i=0;i<source.words.size() && count<selected.length;i++)if(!history.seen(source.words.get(i)))selected[count++]=i;
        if(count==0)throw new IllegalArgumentException("本轮已全部刷完，可选择重新开始一轮");
        ScreeningBatch batch=new ScreeningBatch(source,UUID.randomUUID().toString(),selected,new BitSet(),new BitSet());
        batch.epoch=history.epoch();
        batch.save(storage);return batch;
    }
    int answered(){return answered;}
    int end(){return size==0?start:indices[size-1]+1;}
    boolean cancelled(){return size==0;}
    boolean hasResult(){return finished()&&!cancelled();}
    int missedCount(){return wrong.cardinality();}
    boolean finished(){return answered==size;}
    private int next(){int index=tested.nextClearBit(0);return index<size?index:-1;}
    Word current(){int index=next();return index<0?null:source.words.get(indices[index]);}
    List<Word> selectedWords(){List<Word> words=new ArrayList<Word>();for(int index:indices)words.add(source.words.get(index));return words;}
    void answer(Storage storage,int expected,boolean correct)throws IOException {
        if(finished()||expected!=answered)return;
        int index=next();boolean oldWrong=wrong.get(index);
        tested.set(index);wrong.set(index,!correct);answered++;
        try{save(storage);}catch(IOException|RuntimeException e){tested.clear(index);wrong.set(index,oldWrong);answered--;throw e;}
        try{ReviewHistory022 history=ReviewHistory022.get(storage);history.mark(ReviewHistory022.key(source.words.get(indices[index])),correct);history.tryFlush();}
        catch(IOException|RuntimeException e){storage.warning="刷词同步暂未写入，下次打开本批时将重试。";VocabularySpire.log("batch history bridge",e);}
    }
    ScreeningBatch cancel(Storage storage)throws IOException {
        ScreeningBatch cancelled=new ScreeningBatch(source,id,new int[0],new BitSet(),new BitSet());cancelled.epoch=epoch;cancelled.save(storage);return cancelled;
    }
    ScreeningBatch finishEarly(Storage storage)throws IOException {
        if(finished()||wrong.isEmpty())throw new IllegalStateException("本批没有可导入的错词");
        int[] completed=new int[answered];BitSet errors=new BitSet();int out=0;
        for(int i=0;i<size;i++)if(tested.get(i)){completed[out]=indices[i];if(wrong.get(i))errors.set(out);out++;}
        BitSet done=new BitSet();done.set(0,completed.length);
        ScreeningBatch batch=new ScreeningBatch(source,id,completed,done,errors);batch.epoch=epoch;batch.save(storage);return batch;
    }
    List<Word> missedWords(){List<Word> words=new ArrayList<Word>();for(int i=wrong.nextSetBit(0);i>=0;i=wrong.nextSetBit(i+1))words.add(source.words.get(indices[i]));return words;}
    Saved saveWordbook(Storage storage,Course catalog)throws IOException {
        if(wrong.isEmpty())throw new IllegalStateException("本批没有可导入的错词");
        String title=CoursePart.cleanName("刷词错词 · "+source.title()+" · "+id.substring(0,8));
        Course book=WordGroups.book(title,"screening-import:"+id,missedWords());String fingerprint=CoursePart.fingerprint(book.chapters);
        Course updated=catalog.append(book,title);if(updated!=catalog)storage.installCourse(updated);
        return new Saved(updated,updated.parts.get(updated.findPart(fingerprint)));
    }
    private void save(Storage storage)throws IOException {
        Properties p=new Properties();p.setProperty("format","2");p.setProperty("revision",source.revision);p.setProperty("batch",id);
        p.setProperty("epoch",Long.toString(epoch));
        p.setProperty("start",Integer.toString(start));p.setProperty("size",Integer.toString(size));p.setProperty("answered",Integer.toString(answered));
        ByteBuffer order=ByteBuffer.allocate(size*4);for(int index:indices)order.putInt(index);
        p.setProperty("indices",Base64.getEncoder().encodeToString(order.array()));
        p.setProperty("tested",Base64.getEncoder().encodeToString(tested.toByteArray()));p.setProperty("missed",Base64.getEncoder().encodeToString(wrong.toByteArray()));
        storage.saveScreening(source.id,p);
    }
    static ScreeningBatch load(Storage storage,ScreeningLibrary.Source source)throws IOException {
        Properties p=storage.loadScreening(source.id);if(p==null)return null;
        try {
            if(!source.revision.equals(p.getProperty("revision")))throw new IllegalArgumentException("词库已变更");
            String id=p.getProperty("batch","");UUID.fromString(id);
            int start=Integer.parseInt(p.getProperty("start")),size=Integer.parseInt(p.getProperty("size")),count=Integer.parseInt(p.getProperty("answered"));
            if(start<0||size<0||size>source.words.size()||count<0||count>size)throw new IllegalArgumentException();
            int[] indices=new int[size];BitSet tested;
            if("1".equals(p.getProperty("format"))) {
                if(start+size>source.words.size())throw new IllegalArgumentException();
                for(int i=0;i<size;i++)indices[i]=start+i;
                tested=new BitSet();tested.set(0,count);
            } else if("2".equals(p.getProperty("format"))) {
                byte[] encoded=Base64.getDecoder().decode(p.getProperty("indices",""));if(encoded.length!=size*4)throw new IllegalArgumentException();
                ByteBuffer order=ByteBuffer.wrap(encoded);BitSet unique=new BitSet();
                for(int i=0;i<size;i++){indices[i]=order.getInt();if(indices[i]<0||indices[i]>=source.words.size()||unique.get(indices[i]))throw new IllegalArgumentException();unique.set(indices[i]);}
                tested=BitSet.valueOf(Base64.getDecoder().decode(p.getProperty("tested","")));
                if(tested.length()>size||tested.cardinality()!=count)throw new IllegalArgumentException();
            } else throw new IllegalArgumentException();
            BitSet wrong=BitSet.valueOf(Base64.getDecoder().decode(p.getProperty("missed","")));
            BitSet invalid=(BitSet)wrong.clone();invalid.andNot(tested);if(!invalid.isEmpty())throw new IllegalArgumentException();
            ReviewHistory022 history=ReviewHistory022.get(storage);
            long batchEpoch=Long.parseLong(p.getProperty("epoch","0"));
            // Existing direct batches migrate once; tower answers with the same word identity join them.
            for(int i=0;i<size;i++) {
                Word word=source.words.get(indices[i]);
                if(!history.allows(word,batchEpoch)){tested.clear(i);wrong.clear(i);}
                if(tested.get(i)&&!history.seen(word))history.mark(ReviewHistory022.key(word),!wrong.get(i));
                if(history.seen(word)){tested.set(i);wrong.set(i,!history.correct(word));}
            }
            history.tryFlush();ScreeningBatch result=new ScreeningBatch(source,id,indices,tested,wrong);result.epoch=history.epoch();return result;
        }catch(IllegalArgumentException e){throw new IOException("刷词进度无效，原文件已保留。",e);}
    }
    static final class Saved {
        final Course catalog;final CoursePart book;
        Saved(Course catalog,CoursePart book){this.catalog=catalog;this.book=book;}
    }
}
