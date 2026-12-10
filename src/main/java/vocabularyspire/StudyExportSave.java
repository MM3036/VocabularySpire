package vocabularyspire;

import com.badlogic.gdx.Gdx;
import java.io.File;
import java.io.IOException;

/** Requests an external save; a successful bridge call is NOT confirmation of a SAF write. */
final class StudyExportSave {
    interface Opener {
        boolean openFile(File file) throws Exception;
        boolean openUri(String uri) throws Exception;
    }
    private static final Opener SYSTEM = new Opener() {
        public boolean openFile(File file) throws Exception {
            // Reflection keeps the mod usable when java.desktop is absent.
            // On Amethyst, Cacio routes Desktop.open to the Android SAF export activity.
            Class<?> desktop = Class.forName("java.awt.Desktop");
            if (!Boolean.TRUE.equals(desktop.getMethod("isDesktopSupported").invoke(null))) return false;
            Object instance = desktop.getMethod("getDesktop").invoke(null);
            desktop.getMethod("open", File.class).invoke(instance, file);
            return true;
        }
        public boolean openUri(String uri) {
            return Gdx.net != null && Gdx.net.openURI(uri);
        }
    };
    static boolean request(StudyExport.Snapshot snapshot, File file) throws IOException {
        return request(snapshot, file, SYSTEM);
    }
    static boolean request(StudyExport.Snapshot snapshot, File file, Opener opener) throws IOException {
        snapshot.verify(file);
        // Request only once if Desktop accepted it; two bridge calls could open two pickers.
        try { if (opener.openFile(file)) return true; } catch (Exception | LinkageError ignored) {}
        snapshot.verify(file);
        String uri = StudyExport.saveUri(file);
        try { return opener.openUri(uri); } catch (Exception | LinkageError ignored) { return false; }
    }
    private StudyExportSave() {}
}
