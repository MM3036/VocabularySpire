package vocabularyspire;

import com.google.gson.*;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Application;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Tests use disposable data and simulated input only; never launch or control the game. */
final class Integration022 {
    private static int checks;
    private static final Gson JSON=new Gson();
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    interface IO {void run()throws Exception;}
    private static void bad(IO action,String message)throws Exception{try{action.run();throw new AssertionError(message);}catch(IOException expected){checks++;}}
    private static Storage store(Path dir,Course course)throws Exception{Storage s=new Storage(dir.toFile());s.installCourse(course);return s;}
    private static List<Word> flat(Course c){List<Word> out=new ArrayList<Word>();for(Chapter chapter:c.chapters)out.addAll(chapter.words);return out;}
    private static Set<String> ids(Course c){Set<String> out=new HashSet<String>();for(Chapter chapter:c.chapters)out.add(chapter.id);return out;}
    private static List<String> identities(List<Word> words){List<String> out=new ArrayList<String>();for(Word w:words)out.add(w.english+"\0"+w.meaning);return out;}
    private static void csv(Path root)throws Exception{
        List<Word> words=Arrays.asList(new Word("comma,word","中, 文"),new Word("quote\"word","他说 \"好\""),new Word("multi","行一\n行二\t制表"),new Word("=word","=原释义"),new Word("café","重音 é"));
        Course c=WordGroups.book("导出测试","csv022",words);MasteryProgress p=new MasteryProgress();String first=c.chapters.get(0).wordKey(0);
        p.answer(first,false);p.answer(first,false);
        StudyExport.Snapshot snapshot=StudyExport.snapshot(c,p);String text=snapshot.text();
        check(text.startsWith("单词,释义,错误数\r\n"),"exact three-column report header");
        check(text.contains(",2\r\n"),"cumulative failure count remains readable");
        File csv=snapshot.write(root.toFile());snapshot.verify(csv);
        check(Arrays.equals(Files.readAllBytes(csv.toPath()),("\ufeff"+text).getBytes(StandardCharsets.UTF_8)),"UTF8 BOM and exact export bytes");
        check(identities(flat(CourseIO.read(csv))).equals(identities(words)),"actual CourseIO report roundtrip preserves text and ignores errors");
        check(identities(WordLists.parse(StudyExport.wordbookSnapshot(words).text())).equals(identities(words)),"two-column wordbook export roundtrip");
        check(identities(WordLists.parse(StudyExport.screeningSnapshot("不进入释义",words).text())).equals(identities(words)),"screening export roundtrip excludes source/statistics");
        check(WordLists.parse("a,甲,乙\n").get(0).meaning.equals("甲, 乙"),"headerless extra meanings remain compatible");
        check(WordLists.parse("errors,meaning,word\n9,意思,test\n").get(0).english.equals("test"),"reordered recognized columns");
        check(WordLists.parse("单词\t释义\t错误数\nhello\t你好\t4\n").get(0).meaning.equals("你好"),"TSV errors ignored");
        check(WordLists.parse("word,meaning\n\"a,b\",\"中文,逗号\"\n").get(0).meaning.equals("中文,逗号"),"legacy two-column CSV");
        check(WordLists.parse("a,甲\nA,甲\na,乙\n").size()==2,"dedup identity preserves different meanings");
        bad(()->WordLists.parse("单词,释义,错误数\nx,,3\n"),"empty meaning rejected even with an error number");
        bad(()->WordLists.parse("a,\"broken\n"),"invalid quoting rejected");
        JourneyRunSave.State state=new JourneyRunSave.State();state.runFailures.put(first,2);state.reportOnlyFailures.put(first,1);
        StudyExport.Snapshot report=StudyExport.report(c,p,state,true);
        check(report.wordCount()==1 && report.text().contains(",3\r\n"),"run report includes ordinary and exam misses");
        check(WordLists.parse(report.text()).get(0).meaning.equals(words.get(0).meaning),"report numbers do not enter imported definition");
        Storage s=store(root.resolve("import"),c);Overlay ui=new Overlay(s,c,null,false);
        try{
            Regression022.call(ui,"importFile",new Class<?>[]{File.class},csv);
            Course imported=(Course)Regression022.field(ui,"catalog");
            check(imported.totalWords==c.totalWords||imported.totalWords==2*c.totalWords,"real overlay import accepts report");
            for(Word w:flat(imported))check(identities(words).contains(w.english+"\0"+w.meaning),"no imported error count suffix");
        }finally{ui.pronunciation.close();}
        System.out.println("PASS CSV: save/open/import/quotes/multiline/error counts");
    }
    @SuppressWarnings("unchecked")
    private static void history(Path root)throws Exception{
        Course c=Regression022.course(8);Storage s=store(root.resolve("history"),c);MasteryProgress p=s.loadProgress();
        ScreeningLibrary.Source source=Regression022.source(c);ReviewHistory022 h=ReviewHistory022.get(s);
        check(h.count(source)==0,"new source begins at zero");
        Course regrouped=WordGroups.book("重新分组","regroup022",flat(c));Course catalog=c.append(regrouped,"爬塔");
        CoursePart tower=catalog.parts.get(catalog.parts.size()-1);
        String key=tower.chapters.get(0).wordKey(5);p.reviewMode(true);p.answer(key,false);s.saveProgress(p);
        check(h.count(source)==1 && h.seen(source.words.get(5)),"tower key maps back to original wordbook");
        check(!h.correct(source.words.get(5)),"tower wrong answer retained");
        ScreeningBatch batch=ScreeningBatch.begin(s,source,null,4);
        check(batch.size==4 && !batch.selectedWords().contains(source.words.get(5)),"new batch omits reviewed words");
        batch.answer(s,0,true);batch.answer(s,0,false);
        check(batch.answered()==1 && h.count(source)==2,"stale click ignored");
        Storage reloaded=new Storage(s.directory);MasteryProgress persisted=reloaded.loadProgress();
        ScreeningLibrary.Source reloadSource=Regression022.source(c);ScreeningBatch reload=ScreeningBatch.load(reloaded,reloadSource);
        check(reload.answered()==1 && ReviewHistory022.get(reloaded).count(reloadSource)==2,"batch and tower ledger survive reload");
        batch.cancel(s);check(h.count(source)==2,"cancel preserves already reviewed words");
        h.reset(source);check(h.count(source)==0,"restart resets selected source counter");
        s.loadProgress();check(h.count(source)==0,"same-storage progress reload cannot resurrect reset");
        Storage afterReset=new Storage(s.directory);afterReset.loadProgress();
        check(ReviewHistory022.get(afterReset).count(source)==0,"disk reload cannot resurrect reset from mastery counters");
        ScreeningBatch old=ScreeningBatch.load(s,source);
        check(old==null||old.answered()==0,"old batch cannot resurrect reset");
        p.answer(key,true);s.saveProgress(p);check(h.count(source)==1,"new answer after reset counts");
        p.clearSelected(catalog,"next-run022");s.saveProgress(p);check(h.count(source)==1,"new-run mastery reset preserves source review history");
        Word same=source.words.get(5),different=new Word(same.english,same.meaning+"不同词义");
        ScreeningLibrary.Source other=Regression022.source(WordGroups.book("隔离","other022",Arrays.asList(same,different)));
        check(h.count(other)==1,"same English with different meaning remains independent");
        // Older format 1 direct batches migrate answered positions; maximum format 2 remains loadable.
        Storage legacy=store(root.resolve("legacy"),c);
        Properties legacyProgress=new Properties();legacyProgress.setProperty("format","1");legacyProgress.setProperty("revision",source.revision);
        legacyProgress.setProperty("batch",UUID.randomUUID().toString());legacyProgress.setProperty("start","2");legacyProgress.setProperty("size","4");legacyProgress.setProperty("answered","2");
        BitSet errors=new BitSet();errors.set(1);legacyProgress.setProperty("missed",Base64.getEncoder().encodeToString(errors.toByteArray()));legacy.saveScreening(source.id,legacyProgress);
        ScreeningBatch migrated=ScreeningBatch.load(legacy,source);
        check(migrated.answered()==2 && migrated.missedCount()==1,"legacy format one migrates exactly");
        check(ReviewHistory022.get(legacy).count(source)==2,"legacy answered words join ledger");
        migrated.answer(legacy,2,true);
        check("2".equals(legacy.loadScreening(source.id).getProperty("format")),"subsequent save upgrades format");
        ReviewHistory022.get(legacy).reset(source);
        check(ScreeningBatch.load(legacy,source).answered()==0,"reset invalidates old tested bits on disk");
        Course large=Regression022.course(5000);Storage largeStorage=store(root.resolve("large"),large);ScreeningLibrary.Source largeSource=Regression022.source(large);
        ScreeningBatch.begin(largeStorage,largeSource,null,5000);
        check(ScreeningBatch.load(largeStorage,largeSource).size==5000,"format2 batch larger than old 16KB cap reloads");
        Storage failed=store(root.resolve("failed"),c);ScreeningBatch failedBatch=ScreeningBatch.begin(failed,source,null,2);
        Path block=failed.directory.toPath().resolve("screening").resolve(source.id+".properties");
        Files.delete(block);Files.createDirectory(block);Files.write(block.resolve("keep"),new byte[]{1});
        bad(()->failedBatch.answer(failed,0,true),"batch write failure must be surfaced");
        check(failedBatch.answered()==0 && ReviewHistory022.get(failed).count(source)==0,"failed grade is rolled back and never enters ledger");
        // A durable mastery grade is discoverable if the secondary ledger previously failed.
        Storage secondary=store(root.resolve("secondary"),c);MasteryProgress sp=secondary.loadProgress();
        Path ledger=secondary.directory.toPath().resolve("review-history.properties");
        Files.deleteIfExists(ledger);Files.createDirectory(ledger);Files.write(ledger.resolve("keep"),new byte[]{1});
        sp.answer(c.chapters.get(0).wordKey(3),false);secondary.saveProgress(sp);
        Files.delete(ledger.resolve("keep"));Files.delete(ledger);
        Storage healed=new Storage(secondary.directory);healed.loadProgress();
        check(ReviewHistory022.get(healed).count(source)==1,"mastery survives ledger failure and recovers next load");
        // Existing version 0.16.21 properties migrate, without needing its classes.
        Storage mp=store(root.resolve("mastery-migration"),c);MasteryProgress oldMastery=new MasteryProgress();oldMastery.answer(c.chapters.get(0).wordKey(2),true);
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();oldMastery.properties().store(bytes,"0.16.21");Files.write(mp.directory.toPath().resolve("progress.properties"),bytes.toByteArray());
        mp.loadProgress();check(ReviewHistory022.get(mp).count(source)==1,"old mastery properties migrate to canonical review history");
        System.out.println("PASS HISTORY: tower/batch/migration/restart/save failure");
    }
    private static void scope(Path root)throws Exception{
        Course a=Course.single("本局词表",WordLists.parse("alpha,甲\nbeta,乙\n")),b=Course.single("备用",WordLists.parse("gamma,丙\n"));
        Course catalog=a.append(b,"备用");Storage s=store(root.resolve("scope"),catalog);Overlay ui=new Overlay(s,catalog,null,false);
        JourneyRunSave run=new JourneyRunSave();JourneyTests.Game game=new JourneyTests.Game();JourneyController journey=new JourneyController(ui,run,game,new Random(3),true);
        try{
            journey.tick();ui.newRun();journey.selectScope(ids(a));
            check(journey.error()==null && ui.course().totalWords==2,"selected course locked during live run");
            JourneyRunSave.State missed=run.copy();missed.runFailures.put(a.chapters.get(0).wordKey(0),1);run.commit(missed);
            Regression022.set(ui,"selectedPart",0);
            Regression022.call(ui,"removePart",new Class<?>[0]);
            check(((Course)Regression022.field(ui,"catalog")).parts.size()==1 && ui.course().totalWords==0,"in-use wordbook is removed from the study queue");
            check(run.state().selectedChapters.isEmpty(),"live removal saves the updated run selection");
            journey.endRun("测试结束");
            check(journey.error()==null && Regression022.field(ui,"scope")==null,"run end releases scope");
            check(ui.course().totalWords==1,"session follows full catalog after release");
            journey.prepareRoom();check(Regression022.field(ui,"scope")==null,"later ensure cannot relock ended run");
            Course captured=(Course)Regression022.call(ui,"runCourse022",new Class<?>[0]);
            check(RunWordSummary.collect(captured,run.state()).get(0).english.equals("alpha"),"captured wrong word survives wordbook deletion");
            check(StudyExport.report(captured,ui.progress(),run.state(),false).wordCount()==1,"report retains removed wrong words");
            String summary=(String)Regression022.call(ui,"summarizeRunWords",new Class<?>[0]);
            check(!summary.contains("失败"),"ended-run summary remains safe after deletion");
            ui.newRun();check(Regression022.field(ui,"endedCourse022")==null,"new run clears captured report course");
        }finally{ui.pronunciation.close();}
        System.out.println("PASS SCOPE: live lock/terminal release/report after deletion");
    }
    private static File journal(File directory,JourneyRunSave.State s){return new File(directory,"journey-"+s.runId+".json.journal");}
    private static void collections(Path root)throws Exception {
        Course first=Course.single("第一轮",WordLists.parse("alpha,甲\nbeta,乙\n"));
        Course catalog=first.append(Course.single("第二轮",WordLists.parse("gamma,丙\n")),"第二轮");
        Storage storage=store(root.resolve("collections"),catalog);
        Overlay ui=new Overlay(storage,catalog,null,false);
        JourneyRunSave run=new JourneyRunSave();JourneyTests.Game game=new JourneyTests.Game();
        JourneyController journey=new JourneyController(ui,run,game,new Random(8),true);
        String key=first.chapters.get(0).wordKey(0);
        try {
            journey.tick();ui.newRun();journey.selectScope(ids(catalog));
            Regression022.set(ui,"selectedPart",1);
            Regression022.call(ui,"movePart",new Class<?>[]{int.class},-1);
            check(ui.course().chapters.get(0).words.get(0).english.equals("gamma"),"live ordering changes active chapter sequence");
            check(storage.loadCourse().parts.get(0).name.equals("第二轮"),"ordering persists in catalog");
            Regression022.set(ui,"selectedPart",1);
            ui.progress().answer(key,false);ui.progress().answer(key,true);storage.saveProgress(ui.progress());
            Regression022.call(ui,"archivePart",new Class<?>[]{boolean.class},false);
            check(storage.loadWarehouse().parts.size()==1&&ui.course().parts.size()==2,"copy keeps active book and saves warehouse copy");
            Regression022.call(ui,"archivePart",new Class<?>[]{boolean.class},true);
            check(storage.loadWarehouse().parts.size()==1&&ui.course().parts.size()==1,"move archives without duplicate and removes live study book");
            Regression022.call(ui,"openWarehouse",new Class<?>[0]);
            check(new Storage(storage.directory).warehouseGuideSeen,"first warehouse guidance persists");
            Regression022.set(ui,"warehouseSelection",0);
            CoursePart saved=storage.loadWarehouse().parts.get(0);
            warehouseRename(ui, storage, saved);
            Regression022.call(ui,"restoreWarehousePart",new Class<?>[0]);
            check(ui.course().parts.size()==2&&ui.course().parts.get(1).name.equals("归档名称"),"restore includes archived book in current queue");
            check(ui.progress().get(key).forgotten==1&&ui.progress().get(key).streak==0&&!ui.progress().get(key).reviewSeen,"restore resets learning without losing errors");
            check(storage.loadProgress().get(key).forgotten==1&&storage.loadProgress().get(key).streak==0,"restored history persists");
            Course warehouse=storage.loadWarehouse();
            WordbookExport exported=WordbookExport.write(storage.directory,warehouse,Collections.singleton(saved.id)).get(0);
            check(identities(flat(CourseIO.read(exported.file))).equals(identities(flat(first))),"warehouse export supports ordinary wordbook import");
            Regression022.call(ui,"deleteWarehousePart",new Class<?>[0]);
            check(new Storage(storage.directory).loadWarehouse().parts.isEmpty()&&storage.loadCourse().parts.size()==2,"warehouse deletion persists independently");
        } finally {ui.pronunciation.close();}

        Storage dragonStorage=new Storage(root.resolve("dragon").toFile());
        BoneDragonStore dragon=dragonStorage.boneDragon();
        JourneyRunSave.State run1=new JourneyRunSave.State();
        run1.missedWords.put("a","Alpha\0甲");run1.missedWords.put("b","alpha\0甲");
        run1.runFailures.put("a",4);dragon.observe(run1);
        check(dragon.entries().isEmpty(),"four wrong answers do not collect");
        run1.reportOnlyFailures.put("b",1);dragon.observe(run1);
        check(dragon.entries().size()==1&&dragon.entries().get(0).errors==5,"fifth error including exam and duplicate identity collects once");
        dragon.observe(run1);check(dragon.entries().get(0).errors==5,"replaying the same state does not recount");
        JourneyRunSave.State run2=new JourneyRunSave.State();run2.missedWords.put("c","ALPHA\0甲");run2.runFailures.put("c",4);dragon.observe(run2);
        check(dragon.entries().get(0).errors==5,"next run must independently meet threshold");
        run2.runFailures.put("c",5);dragon.observe(run2);
        check(dragon.entries().get(0).errors==10,"qualified runs accumulate errors across runs");
        dragon=new Storage(dragonStorage.directory).boneDragon();dragon.observe(run1);dragon.observe(run2);
        check(dragon.entries().size()==1&&dragon.entries().get(0).errors==10,"reload preserves collection and deduplication");
        dragon.remove(dragon.entries().get(0));dragon.observe(run2);
        check(dragon.entries().isEmpty(),"deletion cannot resurface on unchanged state");
        run2.runFailures.put("c",6);dragon.observe(run2);
        check(dragon.entries().get(0).errors==6,"next wrong answer can collect a deleted word again");
        run2.missedWords.put("different","alpha\0乙");run2.runFailures.put("different",7);
        for(int i=0;i<39;i++){run2.missedWords.put("word"+i,"word"+i+"\0释义");run2.runFailures.put("word"+i,5);}
        dragon.observe(run2);List<BoneDragonStore.Entry> entries=dragon.entries();
        check(entries.size()==41&&entries.get(0).meaning.equals("乙")&&entries.get(0).errors==7,"different definitions stay separate and entries sort by errors");
        Course setup=Course.single("测试",WordLists.parse("test,测试\n"));dragonStorage.installCourse(setup);
        Overlay dragonUi=new Overlay(new Storage(dragonStorage.directory),setup,null,false);
        try {
            Regression022.call(dragonUi,"openDragon",new Class<?>[0]);
            Regression022.call(dragonUi,"exportDragon",new Class<?>[]{boolean.class},false);
            WordbookExport file=(WordbookExport)Regression022.field(dragonUi,"wordbookExport");
            Course imported=CourseIO.read(file.file);
            check(imported.chapters.size()==3&&imported.chapters.get(0).words.size()==20&&imported.chapters.get(2).words.size()==1,"dragon file export uses twenty-word groups");
            Regression022.call(dragonUi,"exportDragon",new Class<?>[]{boolean.class},true);
            Course active=dragonUi.course();CoursePart book=active.parts.get(active.parts.size()-1);
            check(book.totalWords==41&&book.chapters.size()==3,"dragon export adds all sorted words to study queue in twenty-word groups");
        } finally {dragonUi.pronunciation.close();}
        System.out.println("PASS COLLECTIONS: live order, warehouse operations, dragon threshold/dedupe/reload/deletion/grouped exports");
    }

    private static void warehouseRename(Overlay ui, Storage storage, CoursePart saved) throws Exception {
        CoursePart other = Course.single("其他词表", WordLists.parse("delta,丁\n")).parts.get(0);
        Course warehouse = storage.loadWarehouse();
        Course twoBooks = Course.fromParts(Arrays.asList(saved, other), warehouse.legacyFingerprint);
        storage.saveWarehouse(twoBooks);
        Regression022.set(ui, "warehouse", twoBooks);
        Regression022.set(ui, "mode", Overlay.Mode.WAREHOUSE_BOOK);
        Input originalInput = Gdx.input;
        Application originalApp = Gdx.app;
        List<Runnable> renderQueue = new ArrayList<>();
        Input.TextInputListener[] captured = {null};
        try {
            Gdx.app = (Application)Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("postRunnable")) {
                        renderQueue.add((Runnable)args[0]);
                        return null;
                    }
                    return method.invoke(originalApp, args);
                });
            Gdx.input = (Input)Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getTextInput")) {
                        check(args[2].equals(saved.name), "rename input prefills current book name");
                        captured[0] = (Input.TextInputListener)args[0];
                    }
                    return null;
                });
            Regression022.call(ui, "layoutCollections", new Class<?>[0]);
            for (Object button : (List<?>)Regression022.field(ui, "buttons")) {
                if ("重命名".equals(Regression022.field(button, "label"))) {
                    ((Runnable)Regression022.field(button, "run")).run();
                    break;
                }
            }
            check(captured[0] != null, "warehouse button opens platform text input");
            captured[0].canceled();
            renderQueue.remove(0).run();
            check(storage.loadWarehouse().parts.get(0).name.equals(saved.name), "cancel keeps the original name");
            Regression022.call(ui, "renameWarehousePart", new Class<?>[0]);
            captured[0].input("归档名称");
            Regression022.set(ui, "warehouseSelection", 1);
            renderQueue.remove(0).run();
            Course renamed = new Storage(storage.directory).loadWarehouse();
            check(renamed.parts.get(0).id.equals(saved.id) && renamed.parts.get(0).name.equals("归档名称"),
                "confirmation saves the originally opened book by ID after selection changes");
            check(renamed.parts.get(1).name.equals(other.name)
                && Regression022.field(ui, "warehouseSelection").equals(1), "confirm leaves the other book selected and unmodified");
            Course single = Course.fromParts(Collections.singletonList(renamed.parts.get(0)), warehouse.legacyFingerprint);
            storage.saveWarehouse(single);
            Regression022.set(ui, "warehouse", single);
            Regression022.set(ui, "warehouseSelection", 0);
        } finally {
            Gdx.input = originalInput;
            Gdx.app = originalApp;
        }
    }
    private static void journal(Path root)throws Exception{
        Path directory=Files.createDirectory(root.resolve("journal"));JourneyRunSave run=new JourneyRunSave();run.directory(directory.toFile());
        run.bind(new Object(),"journal022");JourneyRunSave.State initial=run.copy();initial.initialized=true;run.commit(initial);
        JourneyRunSave.State nativeSave=run.copy();
        for(int i=0;i<10;i++){JourneyRunSave.State s=run.copy();s.runFailures.put("word"+i,i+1);s.pressure.put("word"+i,2);s.observations.put("word"+i,"1,2,3,0,0");s.awards.add(i);s.roomReview=new RoomChallenge();s.roomReview.stage="CHOICE";s.reportOnlyFailures.put("word0",i);if(i>2)s.pressure.remove("word"+(i-3));run.commit(s);}
        File delta=journal(directory.toFile(),run.state());check(delta.isFile(),"grades use transaction journal");
        JourneyRunSave recovered=new JourneyRunSave();recovered.directory(directory.toFile());recovered.onLoad(nativeSave);recovered.bind(new Object(),"journal022");
        check(JSON.toJsonTree(recovered.state()).equals(JSON.toJsonTree(run.state())),"crash replay equals every current State field");
        long valid=delta.length();try(FileOutputStream out=new FileOutputStream(delta,true)){out.write(new byte[]{0,0,0});}
        JourneyRunSave.State replay=Journal022.latest(directory.toFile(),nativeSave);
        check(replay.revision==run.state().revision,"incomplete final header ignored");
        JourneyRunSave.State next=run.copy();next.extraReviews=9;run.commit(next);
        check(Journal022.latest(directory.toFile(),nativeSave).extraReviews==9,"append removes incomplete final header");
        try(RandomAccessFile out=new RandomAccessFile(delta,"rw")){out.seek(out.length());out.writeInt(100);out.writeInt(0);out.write(new byte[]{1,2});}
        check(Journal022.latest(directory.toFile(),nativeSave).revision==run.state().revision,"incomplete payload ignored");
        next=run.copy();next.extraReviews=11;run.commit(next);check(delta.length()>valid,"retry appends complete frame after truncated payload");
        byte[] good=Files.readAllBytes(delta.toPath());byte[] corrupt=good.clone();corrupt[12]^=1;Files.write(delta.toPath(),corrupt);
        bad(()->Journal022.latest(directory.toFile(),nativeSave),"complete CRC corruption must stop recovery");
        Files.write(delta.toPath(),good);
        // Repeated older frames cannot double-apply grades.
        Files.write(delta.toPath(),good,StandardOpenOption.APPEND);
        check(Journal022.latest(directory.toFile(),nativeSave).revision==run.state().revision,"repeated durable transaction safely skipped");
        JourneyRunSave.State checkpoint=run.onSave();
        check(!delta.exists(),"native save checkpoints full state");
        check(JSON.toJsonTree(Journal022.latest(directory.toFile(),nativeSave)).equals(JSON.toJsonTree(checkpoint)),"full checkpoint restores without transaction file");
        Files.write(delta.toPath(),good);
        check(Journal022.latest(directory.toFile(),nativeSave).revision==checkpoint.revision,"old frames retained after checkpoint are replay-safe");
        Files.delete(delta.toPath());Files.createDirectory(delta.toPath());Files.write(delta.toPath().resolve("keep"),new byte[]{1});
        long before=run.state().revision;JourneyRunSave.State rejected=run.copy();rejected.extraReviews=99;
        bad(()->run.commit(rejected),"transaction write failure surfaces");
        check(run.state().revision==before && run.state().extraReviews==11,"failed commit leaves live state unmodified");
        Files.delete(delta.toPath().resolve("keep"));Files.delete(delta.toPath());run.commit(rejected);
        check(run.state().extraReviews==99 && Journal022.latest(directory.toFile(),nativeSave).extraReviews==99,"failed commit can be retried durably");
        // Snapshot-only previous version and a changed run/signature remain compatible.
        Path oldDir=Files.createDirectory(root.resolve("old-snapshot"));JourneyRunSave.State old=new JourneyRunSave.State();old.signature="old";old.revision=41;old.initialized=true;
        Files.write(oldDir.resolve("journey-"+old.runId+".json"),JSON.toJson(old).getBytes(StandardCharsets.UTF_8));
        JourneyRunSave.State base=SaveCopies.copy(old);base.revision=1;
        check(Journal022.latest(oldDir.toFile(),base).revision==41,"old snapshot-only save accepted");
        // All State fields can transition, including nested nulls and maps.
        Method seed=SaveCopiesTests.class.getDeclaredMethod("seed",Type.class);seed.setAccessible(true);
        JourneyRunSave.State all=(JourneyRunSave.State)seed.invoke(null,JourneyRunSave.State.class);
        all.runId=run.state().runId;all.signature=run.state().signature;all.normalizeObservations();
        run.commit(all);
        check(JSON.toJsonTree(Journal022.latest(directory.toFile(),nativeSave)).equals(JSON.toJsonTree(run.state())),"all persisted fields survive a full delta transaction");
        JourneyRunSave.State sparse=new JourneyRunSave.State();sparse.runId=all.runId;sparse.signature=all.signature;run.commit(sparse);
        check(JSON.toJsonTree(Journal022.latest(directory.toFile(),nativeSave)).equals(JSON.toJsonTree(run.state())),"removals/defaults/nulls replay exactly");
        System.out.println("PASS JOURNAL: crash/truncation/checksum/retry/checkpoint/all-field parity");
    }
    static void run()throws Exception{
        Path root=Files.createTempDirectory("vocabularyspire-integration022-");
        csv(root);history(root);scope(root);collections(root);journal(root);
        System.out.println("PASS: "+checks+" integration checks; fixtures="+root);
    }
}
