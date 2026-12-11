package vocabularyspire;

import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.WString;
import com.sun.jna.win32.StdCallLibrary;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.lwjgl.opengl.Display;

/** Uses the Windows file selector with the LWJGL 2 game window as its owner. */
public final class WindowsImportDialog {
    private static final int WM_INITDIALOG = 0x0110;
    private static final int WM_CLOSE = 0x0010;
    private static final int OFN_NOCHANGEDIR = 0x00000008;
    private static final int OFN_ENABLEHOOK = 0x00000020;
    private static final int OFN_PATHMUSTEXIST = 0x00000800;
    private static final int OFN_FILEMUSTEXIST = 0x00001000;
    private static final int OFN_EXPLORER = 0x00080000;
    private static final int OFN_ENABLESIZING = 0x00800000;

    private WindowsImportDialog() {}

    static File select(boolean save, File initial, DesktopFiles.Request request) throws Exception {
        if (request.cancelled()) return null;
        Pointer owner = gameWindow();
        User32 user32 = (User32) Native.loadLibrary("user32", User32.class);
        if (!user32.IsWindow(owner) || !user32.IsWindowVisible(owner) || user32.IsIconic(owner)) {
            throw new IOException("Windows game window is unavailable");
        }
        CommonDialog dialogs = (CommonDialog) Native.loadLibrary("comdlg32", CommonDialog.class);

        OpenFileName options = new OpenFileName();
        options.size = options.size();
        options.owner = owner;
        options.fileCapacity = 32768;
        options.file = new Memory((long) options.fileCapacity * Native.WCHAR_SIZE);
        options.file.clear((long) options.fileCapacity * Native.WCHAR_SIZE);
        File directory = initial.isDirectory() ? initial : initial.getAbsoluteFile().getParentFile();
        if (directory != null) options.directory = new WString(directory.getAbsolutePath());
        options.title = new WString(save ? "选择导出文件的保存位置" : "选择词表文件（TXT / TSV / CSV / ZIP）");
        options.flags = OFN_NOCHANGEDIR | OFN_ENABLEHOOK | OFN_PATHMUSTEXIST | OFN_EXPLORER | OFN_ENABLESIZING;
        if (save) {
            options.file.setWideString(0, initial.getName());
            options.defaultExtension = new WString(initial.getName().substring(initial.getName().lastIndexOf('.') + 1));
        } else {
            options.flags |= OFN_FILEMUSTEXIST;
        }

        AtomicReference<Pointer> dialogWindow = new AtomicReference<>();
        Runnable close = () -> {
            Pointer window = dialogWindow.get();
            if (window != null) user32.PostMessageW(window, WM_CLOSE, null, null);
        };
        options.hook = (window, message, wParam, lParam) -> {
            if (message == WM_INITDIALOG) {
                dialogWindow.set(user32.GetParent(window));
                if (request.cancelled()) close.run();
            }
            return null;
        };

        request.onClose(close);
        try {
            if (request.cancelled()) return null;
            VocabularySpire.log(save ? "owned Windows save dialog requested" : "owned Windows import dialog requested");
            boolean selected = save ? dialogs.GetSaveFileNameW(options) : dialogs.GetOpenFileNameW(options);
            int error = selected ? 0 : dialogs.CommDlgExtendedError();
            if (request.cancelled()) return null;
            if (error != 0) throw new IOException("Windows file dialog failed (0x" + Integer.toHexString(error) + ")");
            return selected ? new File(options.file.getWideString(0)) : null;
        } finally {
            dialogWindow.set(null);
            request.onClose(null);
        }
    }

    private static Pointer gameWindow() throws Exception {
        if (!Display.isCreated() || Display.isFullscreen()) {
            throw new IOException("Windows game window is not in windowed mode");
        }
        // LWJGL 2 exposes the native window to its Windows backend only.
        Field implementation = Display.class.getDeclaredField("display_impl");
        implementation.setAccessible(true);
        Object backend = implementation.get(null);
        Field handle = backend.getClass().getDeclaredField("hwnd");
        handle.setAccessible(true);
        long value = handle.getLong(backend);
        if (value == 0) throw new IOException("Windows game window handle is unavailable");
        return new Pointer(value);
    }

    public interface Hook extends StdCallLibrary.StdCallCallback {
        Pointer callback(Pointer window, int message, Pointer wParam, Pointer lParam);
    }

    public interface User32 extends StdCallLibrary {
        boolean IsWindow(Pointer window);
        boolean IsWindowVisible(Pointer window);
        boolean IsIconic(Pointer window);
        Pointer GetParent(Pointer window);
        boolean PostMessageW(Pointer window, int message, Pointer wParam, Pointer lParam);
    }

    public interface CommonDialog extends StdCallLibrary {
        boolean GetOpenFileNameW(OpenFileName options);
        boolean GetSaveFileNameW(OpenFileName options);
        int CommDlgExtendedError();
    }

    /** OPENFILENAMEW with the field order and pointer alignment required by Win32. */
    public static final class OpenFileName extends Structure {
        public int size;
        public Pointer owner, instance, filter, customFilter;
        public int customFilterCapacity, filterIndex;
        public Pointer file;
        public int fileCapacity;
        public Pointer fileTitle;
        public int fileTitleCapacity;
        public WString directory, title;
        public int flags;
        public short fileOffset, fileExtension;
        public WString defaultExtension;
        public Pointer customData;
        public Hook hook;
        public Pointer templateName, reserved;
        public int reservedFlags, extendedFlags;

        @Override protected List<String> getFieldOrder() {
            return Arrays.asList("size", "owner", "instance", "filter", "customFilter", "customFilterCapacity", "filterIndex",
                    "file", "fileCapacity", "fileTitle", "fileTitleCapacity", "directory", "title", "flags", "fileOffset",
                    "fileExtension", "defaultExtension", "customData", "hook", "templateName", "reserved", "reservedFlags", "extendedFlags");
        }
    }
}
