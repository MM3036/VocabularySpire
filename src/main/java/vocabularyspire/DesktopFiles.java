package vocabularyspire;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/** Desktop-only operations are asynchronous; this class has no AWT/Swing dependencies. */
final class DesktopFiles {
    private static volatile String startupError = "";
    enum Action { IMPORT, SAVE, FOLDER }
    enum Status { OK, CANCEL, ERROR }
    interface Dialogs {
        File select(boolean save, File initial, Request request) throws Exception;
        boolean confirmOverwrite(File file, Request request) throws Exception;
        void openFolder(File directory) throws Exception;
    }
    static final class Request {
        private volatile boolean cancelled;
        volatile boolean importMayBeBehind;
        private Runnable close;
        boolean cancelled() { return cancelled; }
        synchronized void onClose(Runnable action) {
            close = action;
            if (cancelled && action != null) action.run();
        }
        synchronized void cancel() {
            cancelled = true;
            if (close != null) close.run();
        }
    }
    static final class Result {
        final Action action;
        final Status status;
        final File file;
        final String detail;
        Result(Action action, Status status, File file, String detail) {
            this.action = action; this.status = status; this.file = file; this.detail = detail;
        }
    }
    private final Dialogs dialogs;
    private Request request;
    private Result result;

    DesktopFiles(Dialogs dialogs) { this.dialogs = dialogs; }

    static boolean desktopRuntime(String os, String vm, String runtime, boolean amethyst, boolean androidEnvironment) {
        String signature = (os + " " + vm + " " + runtime).toLowerCase(Locale.ROOT);
        return !amethyst && !androidEnvironment && !signature.contains("android") && !signature.contains("dalvik")
                && (os.toLowerCase(Locale.ROOT).contains("windows") || os.toLowerCase(Locale.ROOT).contains("mac")
                    || os.toLowerCase(Locale.ROOT).contains("linux"));
    }
    static boolean desktopHost() {
        try {
            boolean amethyst = false;
            for (String key : System.getProperties().stringPropertyNames())
                if (key.startsWith("amethyst.")) { amethyst = true; break; }
            if (!desktopRuntime(System.getProperty("os.name", ""), System.getProperty("java.vm.name", ""),
                    System.getProperty("java.runtime.name", ""), amethyst, System.getenv("ANDROID_ROOT") != null)) return false;
            Class<?> graphics = Class.forName("java.awt.GraphicsEnvironment");
            return !Boolean.TRUE.equals(graphics.getMethod("isHeadless").invoke(null));
        } catch (Exception | LinkageError e) { return false; }
    }
    static String startupError() { return startupError; }
    static DesktopFiles fromRuntime() {
        startupError = "";
        try {
            boolean amethyst = false;
            for (String key : System.getProperties().stringPropertyNames())
                if (key.startsWith("amethyst.")) { amethyst = true; break; }
            if (!desktopRuntime(System.getProperty("os.name", ""), System.getProperty("java.vm.name", ""),
                    System.getProperty("java.runtime.name", ""), amethyst, System.getenv("ANDROID_ROOT") != null)) return null;
            Class<?> graphics = Class.forName("java.awt.GraphicsEnvironment");
            if (Boolean.TRUE.equals(graphics.getMethod("isHeadless").invoke(null))) return null;
            Dialogs dialogs = (Dialogs) Class.forName("vocabularyspire.DesktopFileDialogs").getDeclaredConstructor().newInstance();
            System.err.println("[VocabularySpire] desktop file service initialized");
            return new DesktopFiles(dialogs);
        } catch (Exception | LinkageError e) {
            startupError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            VocabularySpire.log("desktop file service initialization", e);
            return null;
        }
    }
    synchronized boolean pending() { return request != null; }
    synchronized boolean importMayBeBehind() { return request != null && request.importMayBeBehind; }
    synchronized Result poll() {
        if (result == null) return null;
        Result ready = result; result = null; request = null; return ready;
    }
    synchronized void cancel() {
        if (request != null) request.cancel();
        request = null; result = null;
    }
    void importFile(File initial) throws IOException { begin(Action.IMPORT, initial, null); }
    void save(StudyExport.Snapshot snapshot, File suggested) throws IOException { begin(Action.SAVE, suggested, snapshot); }
    void openFolder(File directory) throws IOException { begin(Action.FOLDER, directory, null); }

    private synchronized void begin(final Action action, final File initial, final StudyExport.Snapshot snapshot) throws IOException {
        if (request != null) throw new IOException("请先完成或关闭当前文件窗口");
        final Request ticket = new Request(); request = ticket; result = null;
        VocabularySpire.log("desktop " + action.name().toLowerCase(Locale.ROOT) + " requested");
        Thread worker = new Thread(new Runnable() {
            @Override public void run() {
                Result finished;
                try {
                    if (action == Action.FOLDER) {
                        if (!initial.isDirectory()) throw new IOException("导出目录不存在");
                        if (ticket.cancelled()) return;
                        dialogs.openFolder(initial);
                        finished = new Result(action, Status.OK, initial, "");
                    } else {
                        File selected = dialogs.select(action == Action.SAVE, initial, ticket);
                        if (selected == null || ticket.cancelled()) finished = new Result(action, Status.CANCEL, null, "");
                        else if (action == Action.IMPORT) {
                            if (!selected.isFile()) throw new IOException("请选择可读取的词表文件");
                            finished = new Result(action, Status.OK, selected, "");
                        } else {
                            String extension = "." + snapshot.extension();
                            if (!selected.getName().toLowerCase(Locale.ROOT).endsWith(extension))
                                selected = new File(selected.getParentFile(), selected.getName() + extension);
                            boolean replace = selected.exists();
                            if (replace && !dialogs.confirmOverwrite(selected, ticket) || ticket.cancelled())
                                finished = new Result(action, Status.CANCEL, null, "");
                            else {
                                snapshot.saveAs(selected, replace);
                                finished = new Result(action, Status.OK, selected, "");
                            }
                        }
                    }
                } catch (Exception | LinkageError e) {
                    String detail = e.getMessage();
                    VocabularySpire.log("desktop " + action.name().toLowerCase(Locale.ROOT), e);
                    finished = new Result(action, Status.ERROR, null, detail == null ? e.getClass().getSimpleName() : detail);
                }
                synchronized (DesktopFiles.this) {
                    if (request == ticket && !ticket.cancelled()) result = finished;
                }
            }
        }, "VocabularySpire-DesktopFiles");
        worker.setDaemon(true);
        try { worker.start(); }
        catch (RuntimeException e) { request = null; throw new IOException("无法打开桌面文件窗口", e); }
    }
}
