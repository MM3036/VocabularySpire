package vocabularyspire;

import com.badlogic.gdx.Gdx;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Short-lived loopback-only download of one immutable export. */
final class StudyExportDownload implements Closeable {
    static final long MAX_LIFETIME_MILLIS = 5 * 60 * 1000L;
    private static final int MAX_HEADERS_BYTES = 16384;
    private final StudyExport.Snapshot snapshot;
    private final String filename, path, address;
    private final ServerSocket server;
    private final Timer expiry;
    private final long deadline;
    private volatile boolean closed;
    private Socket current;

    static StudyExportDownload start(StudyExport.Snapshot snapshot, String filename) throws IOException {
        return start(snapshot, filename, MAX_LIFETIME_MILLIS);
    }
    /** Package-local short lifetime permits deterministic expiry tests without waiting five minutes. */
    static StudyExportDownload start(StudyExport.Snapshot snapshot, String filename, long lifetimeMillis) throws IOException {
        if (snapshot == null || snapshot.byteCount() <= 3) throw new IOException("没有完整导出文件");
        if (filename == null || filename.length() > 128 || !filename.matches("[A-Za-z0-9][A-Za-z0-9._-]*\\.(csv|tsv|zip)")
                || !filename.endsWith("." + snapshot.extension()))
            throw new IOException("无效下载文件名");
        if (lifetimeMillis < 1 || lifetimeMillis > MAX_LIFETIME_MILLIS) throw new IOException("无效下载有效期");
        return new StudyExportDownload(snapshot, filename, lifetimeMillis);
    }
    private StudyExportDownload(StudyExport.Snapshot snapshot, String filename, long lifetimeMillis) throws IOException {
        this.snapshot = snapshot; this.filename = filename;
        path = "/" + UUID.randomUUID().toString() + "/" + filename;
        server = new ServerSocket();
        try { server.bind(new InetSocketAddress(InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0), 8); }
        catch (IOException | RuntimeException e) { try { server.close(); } catch (IOException ignored) {} throw e; }
        address = "http://127.0.0.1:" + server.getLocalPort() + path;
        deadline = System.nanoTime() + lifetimeMillis * 1000000L;
        expiry = new Timer("VocabularySpire-CSV-expiry", true);
        try {
            expiry.schedule(new TimerTask() { public void run() { close(); } }, lifetimeMillis);
            Thread worker = new Thread(new Runnable() { public void run() { serve(); } }, "VocabularySpire-CSV-download");
            worker.setDaemon(true); worker.start();
        } catch (RuntimeException | Error e) { close(); throw e; }
    }
    String url() { return address; }
    boolean active() {
        if (!closed && System.nanoTime() - deadline >= 0) close();
        return !closed;
    }
    public synchronized void close() {
        if (closed) return;
        closed = true; expiry.cancel();
        try { server.close(); } catch (IOException ignored) {}
        if (current != null) try { current.close(); } catch (IOException ignored) {}
    }
    private synchronized boolean attach(Socket socket) {
        if (closed) return false;
        current = socket; return true;
    }
    private synchronized void detach(Socket socket) { if (current == socket) current = null; }
    private void serve() {
        try {
            while (active()) {
                Socket socket;
                try { socket = server.accept(); } catch (IOException e) { break; }
                try (Socket connection = socket) {
                    if (!attach(connection)) continue;
                    // Sequential requests bound resource use; expiry closes even a blocked output stream.
                    connection.setSoTimeout(2000);
                    handle(connection);
                } catch (IOException | RuntimeException ignored) {
                    // Browser cancellation, malformed/slow clients and retries do not consume the snapshot.
                } finally { detach(socket); }
            }
        } finally { close(); }
    }
    private static String line(InputStream input, int[] remaining, long until) throws IOException {
        StringBuilder text = new StringBuilder();
        while (true) {
            if (System.nanoTime() - until >= 0) throw new SocketTimeoutException("HTTP header deadline");
            if (--remaining[0] < 0 || text.length() > 8192) throw new IOException("HTTP headers too large");
            int b = input.read();
            if (b == -1) throw new EOFException();
            if (b == '\r') {
                if (--remaining[0] < 0 || input.read() != '\n') throw new IOException("Invalid HTTP line ending");
                return text.toString();
            }
            if ((b < 32 && b != '\t') || b > 126) throw new IOException("Invalid HTTP header character");
            text.append((char) b);
        }
    }
    private void handle(Socket socket) throws IOException {
        InputStream input = new BufferedInputStream(socket.getInputStream());
        OutputStream output = new BufferedOutputStream(socket.getOutputStream());
        int[] remaining = {MAX_HEADERS_BYTES}; long until = System.nanoTime() + 2000000000L;
        String[] request = line(input, remaining, until).split(" ", -1);
        if (request.length != 3 || !(request[2].equals("HTTP/1.1") || request[2].equals("HTTP/1.0"))) {
            error(output, 400, "Bad Request", false, ""); return;
        }
        boolean head = request[0].equals("HEAD");
        Map<String, String> headers = new HashMap<String, String>();
        for (int count = 0; ; count++) {
            String value = line(input, remaining, until);
            if (value.isEmpty()) break;
            int colon = value.indexOf(':');
            if (count >= 64 || colon <= 0 || !value.substring(0, colon).matches("[A-Za-z0-9!#$%&'*+.^_`|~-]+")) {
                error(output, 400, "Bad Request", head, ""); return;
            }
            String name = value.substring(0, colon).toLowerCase(Locale.ROOT);
            if (headers.put(name, value.substring(colon + 1).trim()) != null) {
                error(output, 400, "Bad Request", head, ""); return;
            }
        }
        String host = headers.get("host");
        if (host != null && !host.equals("127.0.0.1:" + server.getLocalPort()) || host == null && request[2].equals("HTTP/1.1")) {
            error(output, 400, "Bad Request", head, ""); return;
        }
        if (!request[1].equals(path)) { error(output, 404, "Not Found", head, ""); return; }
        if (!request[0].equals("GET") && !head) { error(output, 405, "Method Not Allowed", false, "Allow: GET, HEAD\r\n"); return; }
        int length = snapshot.byteCount(), first = 0, last = length - 1;
        String range = head || headers.containsKey("if-range") ? null : headers.get("range");
        if (range != null) {
            try {
                if (!range.matches("bytes=[0-9]*-[0-9]*")) throw new IllegalArgumentException();
                int dash = range.indexOf('-'); String a = range.substring(6, dash), b = range.substring(dash + 1);
                if (a.isEmpty()) {
                    long suffix = Long.parseLong(b); if (suffix < 1) throw new IllegalArgumentException();
                    first = (int) Math.max(0L, length - suffix);
                } else {
                    long start = Long.parseLong(a), end = b.isEmpty() ? last : Long.parseLong(b);
                    if (start >= length || end < start) throw new IllegalArgumentException();
                    first = (int) start; last = (int) Math.min(last, end);
                }
            } catch (IllegalArgumentException e) {
                error(output, 416, "Range Not Satisfiable", false, "Content-Range: bytes */" + length + "\r\n"); return;
            }
        }
        String extra = "Accept-Ranges: bytes\r\nContent-Disposition: attachment; filename=\"" + filename + "\"\r\n";
        if (range != null) extra += "Content-Range: bytes " + first + "-" + last + "/" + length + "\r\n";
        String type;
        switch (snapshot.extension()) {
            case "zip": type = "application/zip"; break;
            case "tsv": type = "text/tab-separated-values; charset=UTF-8"; break;
            default: type = "text/csv; charset=UTF-8";
        }
        header(output, range == null ? 200 : 206, range == null ? "OK" : "Partial Content", type, last - first + 1, extra);
        if (!head) snapshot.writeTo(output, first, last - first + 1);
        output.flush();
    }
    private static void header(OutputStream output, int code, String reason, String type, int count, String extra) throws IOException {
        String value = "HTTP/1.1 " + code + " " + reason + "\r\nContent-Type: " + type + "\r\nContent-Length: " + count
                + "\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nContent-Security-Policy: default-src 'none'\r\nConnection: close\r\n" + extra + "\r\n";
        output.write(value.getBytes(StandardCharsets.US_ASCII));
    }
    private static void error(OutputStream output, int code, String reason, boolean head, String extra) throws IOException {
        byte[] bytes = (code + " " + reason + "\n").getBytes(StandardCharsets.US_ASCII);
        header(output, code, reason, "text/plain; charset=US-ASCII", bytes.length, extra);
        if (!head) output.write(bytes);
        output.flush();
    }
    static boolean openBrowser(String url) {
        try { if (Gdx.net != null && Gdx.net.openURI(url)) return true; } catch (Exception | LinkageError ignored) {}
        try {
            Class<?> desktop = Class.forName("java.awt.Desktop");
            if (!Boolean.TRUE.equals(desktop.getMethod("isDesktopSupported").invoke(null))) return false;
            Object instance = desktop.getMethod("getDesktop").invoke(null);
            desktop.getMethod("browse", URI.class).invoke(instance, URI.create(url));
            return true;
        } catch (Exception | LinkageError ignored) { return false; }
    }
}
