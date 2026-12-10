package vocabularyspire;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Shared libGDX loader: desktop and Android use identical resources and code. */
final class SceneArt024 {
    private static final Map<String, Texture> TEXTURES = new HashMap<String, Texture>();
    private static final Set<String> FAILED = new HashSet<String>();
    static Texture texture(String key) {
        if (Gdx.gl == null || FAILED.contains(key)) return null;
        Texture old = TEXTURES.get(key);
        if (old != null && old.getTextureObjectHandle() != 0) return old;
        try (InputStream in = SceneArt024.class.getResourceAsStream("/vocabularyspire/images/" + key + ".jpg")) {
            if (in == null) throw new java.io.IOException("Missing scene: " + key);
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) >= 0;) data.write(buffer, 0, n);
            byte[] bytes = data.toByteArray();
            Pixmap pixels = new Pixmap(bytes, 0, bytes.length);
            Texture result;
            try { result = new Texture(pixels); }
            finally { pixels.dispose(); }
            result.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            TEXTURES.put(key, result);
            return result;
        } catch (Exception | LinkageError e) {
            FAILED.add(key);
            VocabularySpire.log("load scene " + key, e);
            return null;
        }
    }
    static void draw(SpriteBatch batch, String key, float x, float y, float w, float h) {
        Texture t = texture(key);
        if (t == null) return;
        Color before = new Color(batch.getColor());
        try { batch.setColor(Color.WHITE); batch.draw(t, x, y, w, h); }
        finally { batch.setColor(before); }
    }
    static void drawCover(SpriteBatch batch, String key, float x, float y, float w, float h,
                          float focusX, float focusY) {
        Texture t = texture(key);
        if (t == null || w <= 0.0f || h <= 0.0f) return;
        float target = w / h;
        float source = (float)t.getWidth() / (float)t.getHeight();
        int sx = 0, sy = 0, sw = t.getWidth(), sh = t.getHeight();
        if (source > target) {
            sw = Math.max(1, Math.min(t.getWidth(), Math.round(t.getHeight() * target)));
            sx = Math.round((t.getWidth() - sw) * Math.max(0.0f, Math.min(1.0f, focusX)));
        } else if (source < target) {
            sh = Math.max(1, Math.min(t.getHeight(), Math.round(t.getWidth() / target)));
            sy = Math.round((t.getHeight() - sh) * Math.max(0.0f, Math.min(1.0f, focusY)));
        }
        Color before = new Color(batch.getColor());
        try { batch.setColor(Color.WHITE); batch.draw(t, x, y, 0.0f, 0.0f, w, h, 1.0f, 1.0f, 0.0f, sx, sy, sw, sh, false, false); }
        finally { batch.setColor(before); }
    }
}
