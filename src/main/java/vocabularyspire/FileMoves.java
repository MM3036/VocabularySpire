package vocabularyspire;

import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;

/** Windows can briefly deny a rename while another process is reading a file. */
final class FileMoves {
    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows");

    static void move(Path source, Path target, CopyOption... options) throws IOException {
        for (int attempt = 0; ; attempt++) {
            try { Files.move(source, target, options); return; }
            catch (AccessDeniedException denied) {
                // Keep the same complete temporary file and replacement policy on every attempt.
                // Permission errors and long-lived locks still surface to the existing retry UI.
                if (!WINDOWS || attempt >= 3 || !Files.isRegularFile(source) || Files.isDirectory(target)) throw denied;
                try { Thread.sleep(15L << attempt); }
                catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    denied.addSuppressed(interrupted); throw denied;
                }
            }
        }
    }
    private FileMoves() {}
}
