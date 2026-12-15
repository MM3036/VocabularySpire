package vocabularyspire;

import basemod.abstracts.CustomRelic;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import java.io.*;
import java.util.*;

/** Lazy, shared textures. Merely loading this class never touches native graphics. */
final class RelicArt {
    private static final Map<String, Texture> textures = new HashMap<String, Texture>();
    private static final Set<String> failed = new HashSet<String>();

    static String symbol(String id) {
        if (RiverRelic.ID.equals(id)) return "river";
        if (RealmRelic.ID.equals(id)) return "realm";
        if (StarEyeRelic.ID.equals(id)) return "star-eye";
        if (NotebookRelic.ID.equals(id)) return "notebook";
        if (StarterExamRelic.ID.equals(id)) return "before-exam";
        if (CET4ApprovalRelic.ID.equals(id)) return "approval";
        if (ChallengeRelic.PIG_ID.equals(id)) return "pig";
        if (ChallengeRelic.SCROLL_ID.equals(id)) return "scroll";
        if (LessonRelic.SPA_ID.equals(id)) return "spa";
        if (LessonRelic.GUIDE_ID.equals(id)) return "guide";
        if (MilestoneRelic.id(3).equals(id)) return "started";
        if (MilestoneRelic.id(4).equals(id)) return "blessing";
        if (MilestoneRelic.id(6).equals(id)) return "unbeaten";
        if (MilestoneRelic.id(9).equals(id)) return "steady";
        return null;
    }

    static Texture texture(String name) {
        if (name == null || Gdx.gl == null) return null;
        Texture cached = textures.get(name);
        if (usable(cached)) return cached;
        textures.remove(name);
        Texture fresh = load(name);
        if (fresh != null) textures.put(name, fresh);
        return fresh;
    }

    /** Popup images are owned and disposed by SingleRelicViewPopup, never shared. */
    static Texture popupTexture(String name) { return load(name); }

    static boolean usable(Texture texture) {
        if (texture == null) return false;
        try { return texture.getTextureObjectHandle() != 0; }
        catch (RuntimeException e) { return false; } // Some mobile backends throw on disposed handles.
    }

    private static Texture load(String name) {
        if (name == null || Gdx.gl == null) return null;
        if (failed.contains(name)) return null;
        try (InputStream in = RelicArt.class.getResourceAsStream("/vocabularyspire/images/relics/" + name + ".png")) {
            if (in == null) throw new IOException("Missing relic symbol: " + name);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(); byte[] buffer = new byte[8192]; int n;
            while ((n = in.read(buffer)) != -1) bytes.write(buffer, 0, n);
            byte[] data = bytes.toByteArray(); Pixmap map = new Pixmap(data, 0, data.length);
            Texture texture;
            try { texture = new Texture(map); texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); }
            finally { map.dispose(); }
            return texture;
        } catch (Exception | LinkageError e) {
            failed.add(name); VocabularySpire.log("relic symbol " + name, e); return null;
        }
    }

    static void apply(CustomRelic relic) {
        Texture image = texture(symbol(relic.relicId)), outline = texture("outline");
        if (image != null && outline != null) relic.setTextureOutline(image, outline);
    }
    private RelicArt() {}
}
