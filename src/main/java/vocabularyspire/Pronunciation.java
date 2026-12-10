package vocabularyspire;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.files.FileHandle;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.concurrent.*;

/** Manual-only audio: the worker touches files/network, playback stays on the game thread. */
final class Pronunciation {
    interface Fetcher { void fetch(String english, File destination) throws Exception; }
    interface Player { void play(File audio) throws Exception; void stop(); }
    private final File cache;
    private final Fetcher fetcher;
    private final Player player;
    private final ExecutorService worker;
    private Future<File> preparing;
    private String word = "", requested = "", status = "发音";
    private long generation, requestGeneration;

    Pronunciation(File directory) {
        this(directory, new NetworkFetcher(), new Player() {
            private Music music;
            public void play(File file) {
                stop(); if (Gdx.audio == null) throw new IllegalStateException("音频设备不可用");
                music = Gdx.audio.newMusic(new FileHandle(file)); music.setVolume(1f); music.play();
            }
            public void stop() { Music old = music; music = null; if (old != null) { try { old.stop(); } finally { old.dispose(); } } }
        });
    }
    /** US first; an empty, invalid or unavailable response falls back to UK audio. */
    static final class NetworkFetcher implements Fetcher {
        private final String endpoint;
        private int firstType = 2;
        NetworkFetcher() { this("https://dict.youdao.com/dictvoice"); }
        NetworkFetcher(String endpoint) { this.endpoint = endpoint; }
        void alternate() { firstType = 3 - firstType; }
        public void fetch(String english, File destination) throws Exception {
            IOException failure = null;
            for (int type : new int[] {firstType, 3 - firstType}) {
                if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("发音请求已取消");
                try {
                    URL url = new URL(endpoint + "?audio=" + URLEncoder.encode(english, "UTF-8") + "&type=" + type);
                    HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                    connection.setConnectTimeout(5000); connection.setReadTimeout(8000);
                    connection.setRequestProperty("User-Agent", "VocabularySpire/0.16.1");
                    try {
                        int code = connection.getResponseCode();
                        if (code != 200) throw new IOException("发音服务HTTP " + code);
                        try (InputStream in = connection.getInputStream(); OutputStream out = new FileOutputStream(destination)) {
                            byte[] buffer = new byte[8192]; int count, total = 0;
                            while ((count = in.read(buffer)) != -1) {
                                if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("发音请求已取消");
                                total += count; if (total > 2 * 1024 * 1024) throw new IOException("音频过大");
                                out.write(buffer, 0, count);
                            }
                        }
                    } finally { connection.disconnect(); }
                    if (!valid(destination)) throw new IOException("该词条未返回有效MP3（音源" + type + "）");
                    return;
                } catch (IOException e) {
                    if (failure == null) failure = e; else failure.addSuppressed(e);
                    destination.delete();
                }
            }
            throw new IOException("美音及英音均未能获取，请检查网络或词条音源", failure);
        }
    }
    Pronunciation(File directory, Fetcher fetcher, Player player) {
        cache = new File(directory, "pronunciation"); this.fetcher = fetcher; this.player = player;
        worker = Executors.newSingleThreadExecutor(new ThreadFactory() {
            public Thread newThread(Runnable r) { Thread t = new Thread(r, "VocabularySpire-pronunciation"); t.setDaemon(true); return t; }
        });
    }
    void context(String english) {
        String next = english == null ? "" : english.trim();
        if (!word.equals(next)) { clear(); word = next; }
        poll();
    }
    String label() { poll(); return status; }
    boolean busy() { return preparing != null && requestGeneration == generation && requested.equals(word); }
    void clear() {
        generation++; word = ""; status = "发音";
        if (preparing != null) { preparing.cancel(true); preparing = null; }
        stopSafely();
    }
    void request() {
        poll();
        if (word.isEmpty() || busy()) return;
        if (preparing != null) { status = "上一条发音准备中，请稍后重试"; return; }
        final String english = word; final File file = file(english);
        requested = english; requestGeneration = generation;
        try {
            if (valid(file)) { play(file); return; }
            if (!cache.isDirectory() && !cache.mkdirs()) throw new IOException("缓存目录不可写");
            status = "准备发音…";
            preparing = worker.submit(new Callable<File>() {
                public File call() throws Exception {
                    if (valid(file)) return file;
                    Path temp = Files.createTempFile(cache.toPath(), ".voice-", ".mp3");
                    try {
                        fetcher.fetch(english, temp.toFile());
                        if (!valid(temp.toFile())) throw new IOException("未取得有效MP3");
                        Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING); return file;
                    } finally { Files.deleteIfExists(temp); }
                }
            });
        } catch (Exception | LinkageError e) { failed(file, e, false); }
    }
    void poll() {
        if (preparing == null || !preparing.isDone()) return;
        Future<File> finished = preparing; preparing = null;
        boolean current = requestGeneration == generation && requested.equals(word);
        try { File file = finished.get(); if (current) play(file); }
        catch (Exception | LinkageError e) { if (current) failed(file(requested), e, false); }
    }
    private void play(File file) {
        try { player.play(file); status = "再听一次"; }
        catch (Exception | LinkageError e) {
            if (fetcher instanceof NetworkFetcher) ((NetworkFetcher) fetcher).alternate();
            failed(file, e, true);
        }
    }
    private void stopSafely() {
        try { player.stop(); } catch (Exception | LinkageError e) { VocabularySpire.log("pronunciation stop", e); }
    }
    private void failed(File file, Throwable e, boolean playback) {
        stopSafely(); status = playback ? "播放失败，点此换音源重试" : "音源或网络失败，点此重试";
        // A decoder failure must not poison every later cache hit.
        if (file.isFile()) file.delete(); VocabularySpire.log("pronunciation " + (playback ? "playback" : "download") + ": " + requested, e);
    }
    File file(String english) { return new File(cache, Chapter.hash(english) + ".mp3"); }
    static boolean valid(File file) throws IOException {
        if (!file.isFile() || file.length() < 128 || file.length() > 2 * 1024 * 1024) return false;
        try (InputStream in = new FileInputStream(file)) {
            int a = in.read(), b = in.read(), c = in.read();
            return a == 'I' && b == 'D' && c == '3' || a == 255 && (b & 224) == 224;
        }
    }
    void close() { clear(); worker.shutdownNow(); }
}
