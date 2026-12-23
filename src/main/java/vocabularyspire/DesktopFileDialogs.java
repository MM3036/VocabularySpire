package vocabularyspire;

import com.badlogic.gdx.Input.TextInputListener;
import java.awt.Desktop;
import java.awt.EventQueue;
import java.awt.FileDialog;
import java.awt.Frame;
import java.io.File;
import java.util.Locale;
import javax.swing.JOptionPane;
import javax.swing.JDialog;
import javax.swing.JTextField;

/** Loaded by reflection only after the desktop/Amethyst check. Never opened on the game thread. */
public final class DesktopFileDialogs implements DesktopFiles.Dialogs {
    public static void editWarehouseName(String currentName, TextInputListener listener) {
        EventQueue.invokeLater(() -> {
            String name = null;
            try {
                JTextField field = new JTextField(currentName, 28);
                JOptionPane pane = new JOptionPane(new Object[]{"词表名称", field}, JOptionPane.PLAIN_MESSAGE,
                    JOptionPane.OK_CANCEL_OPTION, null, new Object[]{"确认", "取消"}, "确认");
                JDialog dialog = pane.createDialog(null, "重命名词表");
                dialog.setAlwaysOnTop(true);
                dialog.addWindowFocusListener(new java.awt.event.WindowAdapter() {
                    @Override public void windowGainedFocus(java.awt.event.WindowEvent event) {
                        dialog.removeWindowFocusListener(this);
                        field.requestFocusInWindow();
                        field.selectAll();
                    }
                });
                field.addActionListener(event -> pane.setValue("确认"));
                try {
                    dialog.setVisible(true);
                    if ("确认".equals(pane.getValue())) name = field.getText();
                } finally {
                    dialog.dispose();
                }
            } catch (RuntimeException error) {
                VocabularySpire.log("warehouse desktop name dialog", error);
            }
            if (name == null) listener.canceled(); else listener.input(name);
        });
    }

    @Override public File select(final boolean save, final File initial, final DesktopFiles.Request request) throws Exception {
        if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) {
            try {
                return WindowsImportDialog.select(save, initial, request);
            } catch (Exception | LinkageError e) {
                if (request.cancelled()) return null;
                request.importMayBeBehind = true;
                VocabularySpire.log("owned Windows file dialog unavailable; using AWT", e);
            }
        }
        final File[] selected = {null};
        EventQueue.invokeAndWait(new Runnable() {
            @Override public void run() {
                if (request.cancelled()) return;
                File directory = initial.isDirectory() ? initial : initial.getAbsoluteFile().getParentFile();
                final FileDialog dialog = new FileDialog((Frame) null,
                        save ? "选择导出文件的保存位置" : "选择词表文件（TXT / TSV / CSV / ZIP）",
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
                final javax.swing.JDialog dialog = pane.createDialog(null, "确认替换导出文件");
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
