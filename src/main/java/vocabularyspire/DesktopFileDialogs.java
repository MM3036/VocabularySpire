package vocabularyspire;

import java.awt.Desktop;
import java.awt.EventQueue;
import java.awt.FileDialog;
import java.awt.Frame;
import java.io.File;
import java.util.Locale;
import javax.swing.JOptionPane;

/** Loaded by reflection only after the desktop/Amethyst check. Never opened on the game thread. */
public final class DesktopFileDialogs implements DesktopFiles.Dialogs {
    @Override public File select(final boolean save, final File initial, final DesktopFiles.Request request) throws Exception {
        if (!save && System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
            try {
                return WindowsImportDialog.select(initial, request);
            } catch (Exception | LinkageError e) {
                if (request.cancelled()) return null;
                request.importMayBeBehind = true;
                VocabularySpire.log("owned Windows import dialog unavailable; using AWT", e);
            }
        }
        final File[] selected = {null};
        EventQueue.invokeAndWait(new Runnable() {
            @Override public void run() {
                if (request.cancelled()) return;
                File directory = initial.isDirectory() ? initial : initial.getAbsoluteFile().getParentFile();
                final FileDialog dialog = new FileDialog((Frame) null,
                        save ? "保存 VocabularySpire 学习记录 CSV" : "选择词表文件（TXT / TSV / CSV / ZIP）",
                        save ? FileDialog.SAVE : FileDialog.LOAD);
                dialog.setAlwaysOnTop(true);
                if (directory != null) dialog.setDirectory(directory.getAbsolutePath());
                if (save) dialog.setFile(initial.getName());
                request.onClose(() -> EventQueue.invokeLater(dialog::dispose));
                try {
                    if (!request.cancelled()) {
                        VocabularySpire.log("native desktop file dialog requested");
                        dialog.setVisible(true);
                        String name = dialog.getFile(), folder = dialog.getDirectory();
                        if (!request.cancelled() && name != null) selected[0] = new File(folder == null ? "" : folder, name);
                    }
                } finally { request.onClose(null); dialog.dispose(); }
            }
        });
        VocabularySpire.log(selected[0] == null ? "native desktop file dialog cancelled" : "native desktop file dialog returned a selection");
        return request.cancelled() ? null : selected[0];
    }
    @Override public boolean confirmOverwrite(final File file, final DesktopFiles.Request request) throws Exception {
        final boolean[] approved = {false};
        EventQueue.invokeAndWait(new Runnable() {
            @Override public void run() {
                if (request.cancelled()) return;
                JOptionPane pane = new JOptionPane("文件已经存在，是否替换？\n" + file.getAbsolutePath(),
                        JOptionPane.WARNING_MESSAGE, JOptionPane.YES_NO_OPTION);
                final javax.swing.JDialog dialog = pane.createDialog(null, "确认替换 CSV 文件");
                dialog.setAlwaysOnTop(true);
                request.onClose(() -> EventQueue.invokeLater(dialog::dispose));
                try {
                    if (!request.cancelled()) dialog.setVisible(true);
                    approved[0] = Integer.valueOf(JOptionPane.YES_OPTION).equals(pane.getValue());
                } finally { request.onClose(null); dialog.dispose(); }
            }
        });
        return approved[0] && !request.cancelled();
    }
    @Override public void openFolder(File directory) throws Exception { Desktop.getDesktop().open(directory); }
}
