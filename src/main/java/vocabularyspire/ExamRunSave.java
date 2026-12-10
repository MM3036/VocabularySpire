package vocabularyspire;

import basemod.abstracts.CustomSavable;
import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Native run-save state plus an atomic lightweight checkpoint for an in-progress exam. */
public final class ExamRunSave implements CustomSavable<ExamRunSave.State> {
    private static final Gson GSON = new Gson();
    public static final class State {
        public String runId = UUID.randomUUID().toString(), signature;
        public long revision;
        public HashSet<String> completed = new HashSet<String>();
        public ExamSession exam;
        public int failedExams;
        public HashMap<String,ExamSession> cancelled = new HashMap<String,ExamSession>();
    }
    private State state = new State();
    private Object boundPlayer;
    private boolean loaded, recovery;
    private long nativeRevision = -1;
    private File directory;

    public void directory(File directory) { this.directory = directory; }
    public State state() { return state; }
    public State copy() { return SaveCopies.copy(state); }
    public long nativeRevision() { return nativeRevision; }
    public boolean needsRecovery() { return recovery; }
    public void recoveryDone() { recovery = false; }

    public void newCharacter() {
        state = new State(); boundPlayer = null; loaded = false; nativeRevision = -1; recovery = false;
    }

    public void bind(Object player, String signature) throws IOException {
        if (boundPlayer == player) return;
        if (boundPlayer != null && !loaded) newCharacter();
        boundPlayer = player; loaded = false;
        if (state.signature != null && !state.signature.equals(signature)) {
            state = new State(); nativeRevision = -1; recovery = false;
        }
        state.signature = signature;
        File checkpoint = checkpointFile();
        if (checkpoint != null && checkpoint.isFile()) {
            if (checkpoint.length() > 32 * 1024 * 1024) throw new IOException("考试检查点过大");
            try (Reader in = new InputStreamReader(new FileInputStream(checkpoint), StandardCharsets.UTF_8)) {
                State recent = GSON.fromJson(in, State.class);
                if (recent != null && state.runId.equals(recent.runId) && signature.equals(recent.signature)
                        && recent.revision > state.revision) { state = recent; recovery = true; }
            }
        }
    }

    public void commit(State next) throws IOException {
        if (directory == null) throw new IOException("考试存档目录尚未就绪");
        next.revision = state.revision + 1;
        File destination = new File(directory, "exam-" + next.runId + ".json");
        Path temp = Files.createTempFile(directory.toPath(), ".exam-checkpoint-", ".tmp");
        try {
            Files.write(temp, GSON.toJson(next).getBytes(StandardCharsets.UTF_8));
            try { Files.move(temp, destination.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { FileMoves.move(temp, destination.toPath(), StandardCopyOption.REPLACE_EXISTING); }
            catch (AccessDeniedException e) { FileMoves.move(temp, destination.toPath(), StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
        state = next;
    }

    private File checkpointFile() {
        return directory == null || state.runId == null || !state.runId.matches("[0-9a-fA-F-]{36}")
                ? null : new File(directory, "exam-" + state.runId + ".json");
    }
    @Override public State onSave() { return copy(); }
    @Override public void onLoad(State value) {
        state = value == null ? new State() : GSON.fromJson(GSON.toJson(value), State.class);
        if (state.completed == null) state.completed = new HashSet<String>();
        if (state.runId == null) state.runId = UUID.randomUUID().toString();
        nativeRevision = value == null ? -1 : state.revision;
        boundPlayer = null; loaded = true; recovery = state.exam != null;
    }
}
