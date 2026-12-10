package vocabularyspire;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.UUID;

/** Amethyst v1.6.2's documented-in-source request/result file bridge to Android SAF. */
public final class AmethystFilePicker {
    private final File requestFile, resultFile;
    private String requestId;
    private long started, lastPoll = Long.MIN_VALUE;
    private static final long TIMEOUT = 180000000000L;
    private static final long POLL_INTERVAL = 100000000L;

    public enum Status { OK, CANCEL, ERROR }
    public static final class Result {
        public final Status status;
        public final File file;
        public final String detail;
        Result(Status status, File file, String detail) { this.status = status; this.file = file; this.detail = detail; }
    }

    public AmethystFilePicker(String request, String result) {
        requestFile = request == null || request.trim().isEmpty() ? null : new File(request);
        resultFile = result == null || result.trim().isEmpty() ? null : new File(result);
    }

    public static AmethystFilePicker fromRuntime() {
        return new AmethystFilePicker(System.getProperty("amethyst.in_game_file_picker_request"),
                System.getProperty("amethyst.in_game_file_picker_result"));
    }

    public boolean available() { return requestFile != null && resultFile != null; }
    public boolean pending() { return requestId != null; }

    public void begin() throws IOException {
        if (!available()) throw new IOException("启动器没有提供系统选文件接口，可改用内置词表");
        if (pending()) throw new IOException("正在等待文件选择，请先完成或取消");
        File parent = requestFile.getAbsoluteFile().getParentFile();
        if (parent == null || !parent.isDirectory()) throw new IOException("启动器的文件选择通道不可用");
        String id = "VocabularySpire-" + UUID.randomUUID().toString();
        byte[] payload = (id + "\n*/*\n").getBytes(StandardCharsets.UTF_8);
        Path temp = Files.createTempFile(parent.toPath(), ".VocabularySpire-picker-", ".tmp");
        try {
            Files.write(temp, payload);
            try { Files.move(temp, requestFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, requestFile.toPath(), StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
        requestId = id; started = System.nanoTime(); lastPoll = Long.MIN_VALUE;
    }

    /** Returns null while waiting. Never blocks the game's render thread. */
    public Result poll() { return pollAt(System.nanoTime()); }

    Result pollAt(long now) {
        if (!pending()) return null;
        if (lastPoll != Long.MIN_VALUE && now - lastPoll < POLL_INTERVAL) return null;
        lastPoll = now;
        if (resultFile.isFile()) {
            try {
                byte[] buffer = new byte[8193];
                int size = 0;
                try (InputStream in = new FileInputStream(resultFile)) {
                    int n;
                    while (size < buffer.length && (n = in.read(buffer, size, buffer.length - size)) > 0) size += n;
                }
                if (size <= 8192) {
                    String[] lines = new String(buffer, 0, size, StandardCharsets.UTF_8).split("\\r?\\n", -1);
                    if (lines.length >= 3 && requestId.equals(lines[0])) {
                        String status = lines[1].trim(), payload = lines[2];
                        if (status.equals("OK") && !payload.isEmpty()) return done(Status.OK, new File(payload), "");
                        if (status.equals("CANCEL")) return done(Status.CANCEL, null, "");
                        if (status.equals("ERROR")) return done(Status.ERROR, null,
                                payload.equals("picker_busy") ? "另一个文件选择窗口正在打开，请先完成或关闭它" : "系统无法读取选中的文件：" + payload);
                    }
                }
            } catch (IOException ignored) { /* The launcher may still be writing; retry later. */ }
        }
        // Read a ready result before timing out; the game may have paused while SAF was open.
        if (now - started >= TIMEOUT) return done(Status.ERROR, null, "未收到系统选择结果。可以重试，或直接载入内置四级词表");
        return null;
    }

    private Result done(Status status, File file, String detail) {
        requestId = null; return new Result(status, file, detail);
    }
    public void cancel() { requestId = null; }
}
