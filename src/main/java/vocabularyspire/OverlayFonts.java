package vocabularyspire;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFont.BitmapFontData;
import com.badlogic.gdx.utils.Disposable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/** Creates crisp overlay fonts while keeping all Chinese UI on the game's original font. */
final class OverlayFonts {
   private final BitmapFont fallback;
   private final Map<String, Face> faces = new HashMap<String, Face>();

   OverlayFonts(BitmapFont fallback) {
      this.fallback = fallback;
   }

   static String label(String face) {
      if ("LATO".equals(face)) return "Lato · 均衡无衬线";
      if ("LORA".equals(face)) return "Lora · 试卷衬线";
      return "Roboto · 清晰无衬线";
   }

   static String next(String face) {
      if ("ROBOTO".equals(face)) return "LATO";
      if ("LATO".equals(face)) return "LORA";
      return "ROBOTO";
   }

   BitmapFont at(float requestedSize, float scale, String faceName) {
      String selected = "SYSTEM".equals(faceName) ? "SYSTEM" : (validFace(faceName) ? faceName : "ROBOTO");
      if (validFace(selected) && Gdx.files == null) return this.fallback;
      Face face = this.faces.get(selected);
      if (face == null) {
         face = new Face();
         this.faces.put(selected, face);
      }
      if (Float.compare(face.viewportScale, scale) != 0) {
         face.clearFonts();
         face.viewportScale = scale;
      }
      if (face.unavailable || ("SYSTEM".equals(selected) && !this.hasFreeTypeSource())) return this.fallback;

      try {
         int cap = requestedSize <= 22.0F ? 22 : (requestedSize <= 30.0F ? 30 : (requestedSize <= 42.0F ? 42 : 64));
         BitmapFont font = face.fonts.get(cap);
         if (font == null) {
            if (face.generator == null) this.initGenerator(face, selected);
            Object values = face.parameters.getDeclaredConstructor().newInstance();
            int raster = Math.max(8, Math.min(256, Math.round(cap * scale * 1.45F)));
            face.parameters.getField("size").setInt(values, raster);
            face.parameters.getField("characters").set(values, "");
            face.parameters.getField("incremental").setBoolean(values, true);
            face.parameters.getField("mono").setBoolean(values, false);
            face.parameters.getField("gamma").setFloat(values, 1.0F);
            face.parameters.getField("renderCount").setInt(values, 1);
            face.parameters.getField("borderWidth").setFloat(values, 0.0F);
            face.parameters.getField("shadowOffsetX").setInt(values, 0);
            face.parameters.getField("shadowOffsetY").setInt(values, 0);
            face.parameters.getField("minFilter").set(values, TextureFilter.Linear);
            face.parameters.getField("magFilter").set(values, TextureFilter.Linear);
            font = (BitmapFont)face.generateFont.invoke(face.generator, values);
            font.setUseIntegerPositions(false);
            font.getData().markupEnabled = this.fallback.getData().markupEnabled;
            font.getData().breakChars = this.fallback.getData().breakChars;
            face.fonts.put(cap, font);
            VocabularySpire.log("overlay font ready: face=" + selected + ", cap=" + cap + ", raster=" + raster);
         }
         return font;
      } catch (LinkageError | Exception error) {
         face.unavailable = true;
         face.clearFonts();
         face.disposeGenerator();
         face.generator = null;
         VocabularySpire.log("overlay font fallback: face=" + selected, error);
         return this.fallback;
      }
   }

   boolean generated(BitmapFont font) {
      for (Face face : this.faces.values()) if (face.fonts.containsValue(font)) return true;
      return false;
   }

   private static boolean validFace(String face) {
      return "ROBOTO".equals(face) || "LATO".equals(face) || "LORA".equals(face);
   }

   private boolean hasFreeTypeSource() {
      String name = this.fallback.getData().getClass().getName();
      if (name.equals("com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator$FreeTypeBitmapFontData")) return true;
      FileHandle file = this.fallback.getData().getFontFile();
      return file != null && ("ttf".equalsIgnoreCase(file.extension()) || "otf".equalsIgnoreCase(file.extension()));
   }

   private void initGenerator(Face face, String selected) throws Exception {
      Class<?> generatorClass = Class.forName("com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator");
      face.parameters = Class.forName(generatorClass.getName() + "$FreeTypeFontParameter");
      face.generateFont = generatorClass.getMethod("generateFont", face.parameters);
      if (validFace(selected)) {
         String file = "ROBOTO".equals(selected) ? "Roboto.ttf" : ("LATO".equals(selected) ? "Lato-Regular.ttf" : "Lora.ttf");
         FileHandle path = Gdx.files.internal("vocabularyspire/fonts/" + file);
         if (!path.exists()) throw new IllegalStateException("Bundled font unavailable: " + file);
         face.generator = generatorClass.getConstructor(FileHandle.class).newInstance(path);
         face.ownsGenerator = true;
         return;
      }

      BitmapFontData data = this.fallback.getData();
      FileHandle path = data.getFontFile();
      if (path != null && ("ttf".equalsIgnoreCase(path.extension()) || "otf".equalsIgnoreCase(path.extension()))) {
         face.generator = generatorClass.getConstructor(FileHandle.class).newInstance(path);
         face.ownsGenerator = true;
         return;
      }

      Class<?> fontDataClass = Class.forName(generatorClass.getName() + "$FreeTypeBitmapFontData");
      if (fontDataClass.isInstance(data)) {
         Field generatorField = fontDataClass.getDeclaredField("generator");
         generatorField.setAccessible(true);
         Object existing = generatorField.get(data);
         if (generatorClass.isInstance(existing)) {
            face.generator = existing;
            face.ownsGenerator = false;
            return;
         }
      }

      FileHandle source = Gdx.files.internal("font/zhs/NotoSansMonoCJKsc-Regular.otf");
      if (!source.exists()) throw new IllegalStateException("Game font source unavailable");
      face.generator = generatorClass.getConstructor(FileHandle.class).newInstance(source);
      face.ownsGenerator = true;
   }

   private static final class Face {
      final Map<Integer, BitmapFont> fonts = new HashMap<Integer, BitmapFont>();
      Object generator;
      Class<?> parameters;
      Method generateFont;
      boolean ownsGenerator;
      boolean unavailable;
      float viewportScale = -1.0F;

      void clearFonts() {
         for (BitmapFont font : this.fonts.values()) {
            font.dispose();
            if (font.getData() instanceof Disposable) ((Disposable)font.getData()).dispose();
         }
         this.fonts.clear();
      }

      void disposeGenerator() {
         if (this.ownsGenerator && this.generator instanceof Disposable) ((Disposable)this.generator).dispose();
         this.ownsGenerator = false;
      }
   }
}
