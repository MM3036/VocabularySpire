package vocabularyspire;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

final class ProgressIO022 {
    private static final Field DIRTY=field("dirtyRecords"),FULL=field("requiresFullSave");
    private static Field field(String name){try{Field f=MasteryProgress.class.getDeclaredField(name);f.setAccessible(true);return f;}catch(Exception e){throw new ExceptionInInitializerError(e);}}
    @SuppressWarnings("unchecked")
    static void save(Storage storage,MasteryProgress progress)throws IOException {
        Map<String,MasteryProgress.Record> changes=new HashMap<String,MasteryProgress.Record>();boolean full;
        try{for(String k:(Set<String>)DIRTY.get(progress))changes.put(k,progress.get(k));full=FULL.getBoolean(progress);}catch(IllegalAccessException e){throw new IOException(e);}
        File file=new File(storage.directory,"progress.properties");
        if(!changes.isEmpty()||full||!file.isFile()){
            String update=progress.singleRecordUpdate();
            if(update!=null&&file.isFile())try(FileOutputStream out=new FileOutputStream(file,true)){out.write(("\n"+update+"\n").getBytes(StandardCharsets.UTF_8));out.getFD().sync();}
            else{ByteArrayOutputStream bytes=new ByteArrayOutputStream();progress.properties().store(bytes,"VocabularySpire mastery progress");atomic(file,bytes.toByteArray());}
            progress.saved();
        }
        // A secondary sync failure must never roll back an already durable grade.
        try{ReviewHistory022.get(storage).saved(changes);}catch(IOException|RuntimeException e){storage.warning="刷词同步暂未写入，将在下次保存时重试。";VocabularySpire.log("review history bridge",e);}
    }
    static void loaded(Storage storage,MasteryProgress progress){try{ReviewHistory022.get(storage).loaded(progress);}catch(IOException|RuntimeException e){storage.warning="刷词记录读取失败，原文件已保留。";VocabularySpire.log("review history migration",e);}}
    static void atomic(File file,byte[] bytes)throws IOException {
        Path temp=Files.createTempFile(file.getAbsoluteFile().getParentFile().toPath(),".vocab022-",".tmp");
        try{
            try(FileOutputStream out=new FileOutputStream(temp.toFile())){out.write(bytes);out.getFD().sync();}
            try{FileMoves.move(temp,file.toPath(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException e){FileMoves.move(temp,file.toPath(),StandardCopyOption.REPLACE_EXISTING);}
            catch(AccessDeniedException e){FileMoves.move(temp,file.toPath(),StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(temp);}
    }
}
