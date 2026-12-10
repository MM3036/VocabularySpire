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

final class OverlayFonts {
   private final BitmapFont fallback;
   private final Map<Integer, BitmapFont> fonts = new HashMap<>();
   private Object generator;
   private Class<?> parameters;
   private Method generateFont;
   private boolean unavailable;
   private float viewportScale = -1.0F;

   OverlayFonts(BitmapFont var1) {
      this.fallback = var1;
   }

   BitmapFont at(float var1, float var2) {
      if (!this.unavailable && this.hasFreeTypeSource()) {
         try {
            boolean var3 = Float.compare(this.viewportScale, var2) != 0;
            int var4 = var1 <= 22.0F ? 22 : (var1 <= 30.0F ? 30 : (var1 <= 42.0F ? 42 : 64));
            BitmapFont var5 = var3 ? null : this.fonts.get(var4);
            if (var5 == null) {
               if (this.generator == null) {
                  this.initGenerator();
               }

               Object var6 = this.parameters.getDeclaredConstructor().newInstance();
               int var7 = Math.max(8, Math.min(256, Math.round(var4 * var2 * 1.45F)));
               this.parameters.getField("size").setInt(var6, var7);
               this.parameters.getField("characters").set(var6, "");
               this.parameters.getField("incremental").setBoolean(var6, true);
               this.parameters.getField("mono").setBoolean(var6, false);
               this.parameters.getField("gamma").setFloat(var6, 1.0F);
               this.parameters.getField("renderCount").setInt(var6, 1);
               this.parameters.getField("borderWidth").setFloat(var6, 0.0F);
               this.parameters.getField("shadowOffsetX").setInt(var6, 0);
               this.parameters.getField("shadowOffsetY").setInt(var6, 0);
               this.parameters.getField("minFilter").set(var6, TextureFilter.Linear);
               this.parameters.getField("magFilter").set(var6, TextureFilter.Linear);
               var5 = (BitmapFont)this.generateFont.invoke(this.generator, var6);
               var5.setUseIntegerPositions(false);
               var5.getData().markupEnabled = this.fallback.getData().markupEnabled;
               var5.getData().breakChars = this.fallback.getData().breakChars;
               if (var3) {
                  for (BitmapFont var8 : this.fonts.values()) {
                     var8.dispose();
                     if (var8.getData() instanceof Disposable) {
                        ((Disposable)var8.getData()).dispose();
                     }
                  }

                  this.fonts.clear();
                  this.viewportScale = var2;
               }

               this.fonts.put(var4, var5);
               VocabularySpire.log("overlay font ready: cap=" + var4 + ", raster=" + var7);
            }

            return var5;
         } catch (LinkageError | Exception var10) {
            this.unavailable = true;
            VocabularySpire.log("overlay font fallback", var10);
            return this.fallback;
         }
      } else {
         return this.fallback;
      }
   }

   boolean generated(BitmapFont var1) {
      return this.fonts.containsValue(var1);
   }

   private boolean hasFreeTypeSource() {
      String var1 = this.fallback.getData().getClass().getName();
      if (var1.equals("com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator$FreeTypeBitmapFontData")) {
         return true;
      } else {
         FileHandle var2 = this.fallback.getData().getFontFile();
         return var2 != null && ("ttf".equalsIgnoreCase(var2.extension()) || "otf".equalsIgnoreCase(var2.extension()));
      }
   }

   private void initGenerator() throws Exception {
      Class var1 = Class.forName("com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator");
      this.parameters = Class.forName(var1.getName() + "$FreeTypeFontParameter");
      this.generateFont = var1.getMethod("generateFont", this.parameters);
      BitmapFontData var2 = this.fallback.getData();
      FileHandle var3 = var2.getFontFile();
      if (var3 == null || !"ttf".equalsIgnoreCase(var3.extension()) && !"otf".equalsIgnoreCase(var3.extension())) {
         Class var4 = Class.forName(var1.getName() + "$FreeTypeBitmapFontData");
         if (var4.isInstance(var2)) {
            Field var5 = var4.getDeclaredField("generator");
            var5.setAccessible(true);
            Object var6 = var5.get(var2);
            if (var1.isInstance(var6)) {
               this.generator = var6;
               return;
            }
         }

         FileHandle var7 = Gdx.files.internal("font/zhs/NotoSansMonoCJKsc-Regular.otf");
         if (!var7.exists()) {
            throw new IllegalStateException("Game font source unavailable");
         } else {
            this.generator = var1.getConstructor(FileHandle.class).newInstance(var7);
         }
      } else {
         this.generator = var1.getConstructor(FileHandle.class).newInstance(var3);
      }
   }
}
