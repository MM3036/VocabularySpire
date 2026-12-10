package vocabularyspire;

import com.google.gson.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.CRC32;

/** Small, durable transactions between full snapshots. The native save remains a full State. */
final class Journal022 {
    // Null is an explicit field removal in a delta; omitting it would replay stale state.
    private static final Gson JSON=new GsonBuilder().serializeNulls().create();
    private static final Field[] FIELDS=JourneyRunSave.State.class.getFields();
    private static final Map<File,long[]> VERIFIED=new HashMap<File,long[]>();
    private static File snapshot(File dir,JourneyRunSave.State s)throws IOException {
        if(dir==null||s.runId==null||!s.runId.matches("[0-9a-fA-F-]{36}"))throw new IOException("进度存档标识无效");
        return new File(dir,"journey-"+s.runId+".json");
    }
    private static File journal(File dir,JourneyRunSave.State s)throws IOException{return new File(snapshot(dir,s).getPath()+".journal");}
    static void checkpoint(File dir,JourneyRunSave.State s)throws IOException {
        ProgressIO022.atomic(snapshot(dir,s),JSON.toJson(s).getBytes(StandardCharsets.UTF_8));
        // The snapshot is durable before discarding transactions. Old transactions are safe if deletion fails.
        File j=journal(dir,s);if(j.exists()&&!j.delete())VocabularySpire.log("journal checkpoint: retaining replay-safe transactions");
        VERIFIED.remove(j);
    }
    static void checkpointQuiet(File dir,JourneyRunSave.State s){
        if(dir==null||s.signature==null)return;
        try{checkpoint(dir,s);}catch(IOException|RuntimeException e){VocabularySpire.log("journal checkpoint deferred",e);}
    }
    private static boolean simpleMap(Object value){if(!(value instanceof Map))return false;for(Object v:((Map<?,?>)value).values())if(v!=null&&!(v instanceof String)&&!(v instanceof Number)&&!(v instanceof Boolean))return false;return true;}
    static void commit(File dir,JourneyRunSave.State before,JourneyRunSave.State next)throws IOException {
        next.normalizeObservations();next.revision=before.revision+1;
        File snap=snapshot(dir,next),j=journal(dir,next);
        if(before==next||!Objects.equals(before.runId,next.runId)||!Objects.equals(before.signature,next.signature)||!snap.isFile()||j.length()>16*1024*1024){checkpoint(dir,next);return;}
        JsonObject delta=new JsonObject();delta.addProperty("runId",next.runId);delta.addProperty("signature",next.signature);delta.addProperty("base",before.revision);delta.addProperty("revision",next.revision);
        JsonObject values=new JsonObject(),maps=new JsonObject();
        try{for(Field f:FIELDS){
            if(Modifier.isStatic(f.getModifiers()))continue;
            Object old=f.get(before),value=f.get(next);
            if(simpleMap(old)&&simpleMap(value)){
                Map<?,?> a=(Map<?,?>)old,b=(Map<?,?>)value;JsonObject set=new JsonObject();JsonArray removed=new JsonArray();
                for(Map.Entry<?,?> e:b.entrySet())if(!a.containsKey(e.getKey())||!Objects.equals(a.get(e.getKey()),e.getValue()))set.add((String)e.getKey(),JSON.toJsonTree(e.getValue()));
                for(Object k:a.keySet())if(!b.containsKey(k))removed.add(new JsonPrimitive((String)k));
                // The game's bundled Gson predates JsonObject.size(); use its stable Collection API.
                if(!set.entrySet().isEmpty()||removed.size()>0){JsonObject patch=new JsonObject();patch.add("set",set);patch.add("remove",removed);maps.add(f.getName(),patch);}
            }else if(!Objects.equals(old,value)){
                JsonElement a=JSON.toJsonTree(old),b=JSON.toJsonTree(value);if(!a.equals(b))values.add(f.getName(),b);
            }
        }}catch(ReflectiveOperationException|RuntimeException e){throw new IOException("无法准备对局进度",e);}
        delta.add("fields",values);delta.add("maps",maps);byte[] bytes=JSON.toJson(delta).getBytes(StandardCharsets.UTF_8);
        if(bytes.length>4*1024*1024){checkpoint(dir,next);return;}
        CRC32 crc=new CRC32();crc.update(bytes);
        try(RandomAccessFile out=new RandomAccessFile(j,"rw")){
            long[] cached=VERIFIED.get(j);long length=cached!=null&&cached[0]==out.length()&&cached[1]==j.lastModified()?cached[0]:validLength(out);if(length!=out.length())out.setLength(length);out.seek(length);
            try{out.writeInt(bytes.length);out.writeInt((int)crc.getValue());out.write(bytes);out.getFD().sync();}
            catch(IOException e){VERIFIED.remove(j);try{out.setLength(length);out.getFD().sync();}catch(IOException restore){e.addSuppressed(restore);}throw e;}
            if(VERIFIED.size()>64)VERIFIED.clear();VERIFIED.put(j,new long[]{out.length(),j.lastModified()});
        }
    }
    // Only the final incomplete frame may be discarded. Complete corrupt frames stop recovery.
    private static long validLength(RandomAccessFile in)throws IOException {
        long valid=0;in.seek(0);
        while(in.length()-in.getFilePointer()>=8){int length=in.readInt(),expected=in.readInt();if(length<1||length>4*1024*1024)throw new IOException("对局事务长度无效，原文件已保留");if(in.length()-in.getFilePointer()<length)return valid;byte[] data=new byte[length];in.readFully(data);CRC32 crc=new CRC32();crc.update(data);if((int)crc.getValue()!=expected)throw new IOException("对局事务校验失败，原文件已保留");valid=in.getFilePointer();}
        return valid;
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    static JourneyRunSave.State latest(File dir,JourneyRunSave.State state)throws IOException {
        File snap=snapshot(dir,state);
        if(snap.isFile()){
            if(snap.length()>64*1024*1024)throw new IOException("对局进度存档过大");
            try(Reader reader=new InputStreamReader(new FileInputStream(snap),StandardCharsets.UTF_8)){
                JourneyRunSave.State saved=JSON.fromJson(reader,JourneyRunSave.State.class);
                if(saved!=null&&Objects.equals(state.runId,saved.runId)&&Objects.equals(state.signature,saved.signature)&&saved.revision>state.revision)state=saved;
            }catch(RuntimeException e){throw new IOException("无法读取对局进度，原文件已保留",e);}
        }
        state.normalizeObservations();
        File j=journal(dir,state);if(!j.isFile())return state;if(j.length()>64*1024*1024)throw new IOException("对局事务文件过大");
        JourneyRunSave.State result=SaveCopies.copy(state);
        try(RandomAccessFile in=new RandomAccessFile(j,"r")){
            long valid=validLength(in);in.seek(0);
            while(in.getFilePointer()<valid){int length=in.readInt();in.readInt();byte[] data=new byte[length];in.readFully(data);
                JsonObject d=new JsonParser().parse(new String(data,StandardCharsets.UTF_8)).getAsJsonObject();
                if(!state.runId.equals(d.get("runId").getAsString())||!Objects.equals(state.signature,d.has("signature")&&!d.get("signature").isJsonNull()?d.get("signature").getAsString():null))throw new IOException("对局事务标识不匹配");
                long revision=d.get("revision").getAsLong();if(revision<=result.revision)continue;if(d.get("base").getAsLong()!=result.revision||revision!=result.revision+1)throw new IOException("对局事务版本不连续");
                for(Map.Entry<String,JsonElement> e:d.getAsJsonObject("fields").entrySet()){Field f=JourneyRunSave.State.class.getField(e.getKey());f.set(result,JSON.fromJson(e.getValue(),f.getGenericType()));}
                for(Map.Entry<String,JsonElement> e:d.getAsJsonObject("maps").entrySet()){
                    Field f=JourneyRunSave.State.class.getField(e.getKey());Map values=(Map)f.get(result);JsonObject patch=e.getValue().getAsJsonObject();Type type=((ParameterizedType)f.getGenericType()).getActualTypeArguments()[1];
                    for(JsonElement removed:patch.getAsJsonArray("remove"))values.remove(removed.getAsString());for(Map.Entry<String,JsonElement> item:patch.getAsJsonObject("set").entrySet())values.put(item.getKey(),JSON.fromJson(item.getValue(),type));
                }
                result.revision=revision;
            }
        }catch(ReflectiveOperationException|RuntimeException e){throw new IOException("无法恢复对局事务，原文件已保留",e);}
        result.normalizeObservations();return result;
    }
}
