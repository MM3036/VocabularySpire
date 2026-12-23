package vocabularyspire;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Runs the actual Overlay.render path with synthetic font metrics and a recording batch.
 * SVGs are layout previews, not screenshots or evidence of game/phone compatibility. */
public final class Render024 {
    private static int checks, previews;
    private static void check(boolean yes, String message) { if (!yes) throw new AssertionError(message); checks++; }
    private static Object field(Object object, String name) throws Exception { Field f = object.getClass().getDeclaredField(name); f.setAccessible(true); return f.get(object); }
    private static void set(Overlay ui, String name, Object value) throws Exception { Field f = Overlay.class.getDeclaredField(name); f.setAccessible(true); f.set(ui, value); }
    private static String escape(String s) { String amp=String.valueOf((char)38); return s.replace(amp,amp+"amp;").replace("<",amp+"lt;").replace(">",amp+"gt;"); }
    private static String rgb(Color c) { return String.format(Locale.ROOT, "#%02x%02x%02x", Math.round(c.r*255), Math.round(c.g*255), Math.round(c.b*255)); }
    private static final class TextBox { float x,y,w,h; String text; }
    private static final class Batch extends SpriteBatch {
        Color paint; StringBuilder svg; float height; List<TextBox> text; int speakers;
        // Allocated without the real SpriteBatch constructor: no GL context is created.
        static Batch create(float width, float height) throws Exception {
            Class<?> type = Class.forName("sun.misc.Unsafe"); Field f = type.getDeclaredField("theUnsafe"); f.setAccessible(true);
            Object unsafe = f.get(null); Batch b = (Batch) type.getMethod("allocateInstance", Class.class).invoke(unsafe, Batch.class);
            b.paint = new Color(Color.WHITE); b.height = height; b.text = new ArrayList<TextBox>();
            b.svg = new StringBuilder("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"").append((int)width).append("\" height=\"").append((int)height).append("\" viewBox=\"0 0 ").append((int)width).append(' ').append((int)height).append("\"><rect width=\"100%\" height=\"100%\" fill=\"#22303a\"/>\n");
            return b;
        }
        @Override public Color getColor() { return paint; }
        @Override public void setColor(Color color) { paint.set(color); }
        @Override public void setColor(float r,float g,float b,float a) { paint.set(r,g,b,a); }
        @Override public void draw(Texture texture,float x,float y,float w,float h) {
            String scene=texture.getWidth()==1024&&texture.getHeight()==624?"revival-choice":texture.getWidth()==960&&texture.getHeight()==444?"opening":null;
            if(scene!=null){
                try(java.io.InputStream in=Render024.class.getResourceAsStream("/vocabularyspire/images/"+scene+".jpg")){
                    java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();byte[] buf=new byte[8192];for(int n;(n=in.read(buf))>=0;)bytes.write(buf,0,n);
                    svg.append(String.format(Locale.ROOT,"<image x='%f' y='%f' width='%f' height='%f' href='data:image/jpeg;base64,%s'/>\n",x,height-y-h,w,h,Base64.getEncoder().encodeToString(bytes.toByteArray())));
                }catch(java.io.IOException e){throw new RuntimeException(e);}
                return;
            }
            if (texture.getWidth() == 32 && texture.getHeight() == 32) {
                speakers++;
                svg.append(String.format(Locale.ROOT,"<path transform=\"translate(%.2f %.2f) scale(%.4f %.4f)\" d=\"M3 12H9L19 5V27L9 20H3Z M22 11L25 13L27 16L25 19L22 21 M23 5L27 8L30 12L31 16L30 20L27 24L23 27\" fill=\"%s\" stroke=\"%s\" stroke-width=\"1\"/>\n",x,height-y-h,w/32,h/32,rgb(paint),rgb(paint)));
            } else if (texture.getWidth() == 64 && texture.getHeight() == 64) {
                svg.append(String.format(Locale.ROOT,"<ellipse cx=\"%.2f\" cy=\"%.2f\" rx=\"%.2f\" ry=\"%.2f\" fill=\"%s\" opacity=\"%.3f\"/>\n",x+w/2,height-y-h/2,w/2,h/2,rgb(paint),paint.a));
            } else svg.append(String.format(Locale.ROOT,"<rect x=\"%.2f\" y=\"%.2f\" width=\"%.2f\" height=\"%.2f\" fill=\"%s\" opacity=\"%.3f\"/>\n",x,height-y-h,w,h,rgb(paint),paint.a));
        }
        @Override public void draw(Texture texture,float x,float y,float originX,float originY,float w,float h,float scaleX,float scaleY,float rotation,int srcX,int srcY,int srcWidth,int srcHeight,boolean flipX,boolean flipY) {
            if (texture.getWidth()==960 && texture.getHeight()==444) {
                try(java.io.InputStream in=Render024.class.getResourceAsStream("/vocabularyspire/images/opening.jpg")) {
                    java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();byte[] buf=new byte[8192];for(int n;(n=in.read(buf))>=0;)bytes.write(buf,0,n);
                    svg.append(String.format(Locale.ROOT,
                        "<svg x='%.2f' y='%.2f' width='%.2f' height='%.2f' viewBox='%d %d %d %d' preserveAspectRatio='none' overflow='hidden'><image x='0' y='0' width='%d' height='%d' href='data:image/jpeg;base64,%s'/></svg>\\n",
                        x,height-y-h,w,h,srcX,srcY,srcWidth,srcHeight,texture.getWidth(),texture.getHeight(),Base64.getEncoder().encodeToString(bytes.toByteArray())));
                }catch(java.io.IOException e){throw new RuntimeException(e);}
            } else draw(texture,x,y,w,h);
        }
    }
    private static final class Metrics extends BitmapFont.BitmapFontData {
        Metrics() { capHeight=20; lineHeight=30; down=-30; ascent=0; descent=-5; spaceWidth=11; }
        @Override public BitmapFont.Glyph getGlyph(char c) {
            BitmapFont.Glyph g=super.getGlyph(c); if(g!=null)return g;
            g=new BitmapFont.Glyph();g.id=c;g.width=c<256?10:20;g.height=20;g.xadvance=g.width+1;g.yoffset=-20;setGlyph(c,g);return g;
        }
    }
    private static Array<TextureRegion> regions() { Array<TextureRegion> regions=new Array<TextureRegion>();regions.add(new TextureRegion());return regions; }
    static final class Font extends BitmapFont {
        Font() { super(new Metrics(), regions(), false); }
        @Override public GlyphLayout draw(com.badlogic.gdx.graphics.g2d.Batch batch, CharSequence s,float x,float y) { return draw(batch,s,x,y,0,Align.left,false); }
        @Override public GlyphLayout draw(com.badlogic.gdx.graphics.g2d.Batch batch,CharSequence s,float x,float y,float w,int align,boolean wrap) {
            GlyphLayout layout=new GlyphLayout(this,s,getColor(),w,align,wrap);draw(batch,layout,x,y);return layout;
        }
        @Override public void draw(com.badlogic.gdx.graphics.g2d.Batch batch,GlyphLayout layout,float x,float y) {
            Batch target=(Batch)batch;
            for(GlyphLayout.GlyphRun run:layout.runs) {
                StringBuilder label=new StringBuilder();for(BitmapFont.Glyph glyph:run.glyphs)label.append((char)glyph.id);
                if(label.toString().trim().isEmpty())continue;
                float cap=getCapHeight();TextBox box=new TextBox();box.x=x+run.x;box.y=y+run.y-cap;box.w=run.width;box.h=cap;box.text=label.toString();target.text.add(box);
                target.svg.append(String.format(Locale.ROOT,"<text x=\"%.2f\" y=\"%.2f\" font-family=\"Microsoft YaHei, sans-serif\" font-size=\"%.2f\" textLength=\"%.2f\" lengthAdjust=\"spacingAndGlyphs\" fill=\"%s\">%s</text>\n",box.x,target.height-(y+run.y)+cap*.90f,cap,Math.max(1,box.w),rgb(run.color),escape(box.text)));
            }
        }
    }
    static void render(Overlay ui,String name,Path output) throws Exception {
        Font font=new Font();set(ui,"baseFont",font);set(ui,"overlayFonts",new OverlayFonts(font));set(ui,"font",font);set(ui,"unscaledCapHeight",20f);
        float width=com.megacrit.cardcrawl.core.Settings.WIDTH,height=com.megacrit.cardcrawl.core.Settings.HEIGHT;
        Batch b=Batch.create(width,height);ui.render(b);List<?> buttons=(List<?>)field(ui,"buttons");
        float scale=Math.min(width/1920f,height/1080f);
        java.lang.reflect.Method wordScreen=Overlay.class.getDeclaredMethod("wordScreen");wordScreen.setAccessible(true);
        boolean question=(Boolean)wordScreen.invoke(ui);
        boolean opening=field(ui,"mode")==Overlay.Mode.CHALLENGE && ((ChallengeController)field(ui,"challenge")).opening();
        if(opening) {
            check(b.svg.indexOf("preserveAspectRatio='none' overflow='hidden'")>=0,"opening artwork covers the full viewport with aspect-aware crop");
            float target=width/height,source=960.0f/444.0f;int sx=0,sy=0,sw=960,sh=444;
            if(source>target){sw=Math.max(1,Math.min(960,Math.round(444*target)));sx=Math.round((960-sw)*0.5f);}
            else if(source<target){sh=Math.max(1,Math.min(444,Math.round(960/target)));sy=Math.round((444-sh)*0.5f);}
            check(b.svg.toString().contains("viewBox='"+sx+" "+sy+" "+sw+" "+sh+"'"),"opening art crop stays centered on the raised hands");
            int panelColor=b.svg.indexOf("fill=\"#6b5429\"");
            int panelRect=panelColor<0?-1:b.svg.lastIndexOf("<rect",panelColor);
            int yKey=panelRect<0?-1:b.svg.indexOf("y=\"",panelRect);
            int yEnd=yKey<0?-1:b.svg.indexOf("\"",yKey+3);
            check(yEnd>yKey,"opening title panel is recorded");
            float panelTop=Float.parseFloat(b.svg.substring(yKey+3,yEnd));
            check(Math.abs((panelTop+50.0f*scale)/height-0.245f)<0.002f,"opening title stays in the upper palm gap across viewports");
            int openingOptions=0;boolean pig=false,crane=false;
            for(Object control:buttons)if((Boolean)field(control,"openingOption025")){
                openingOptions++;float x=(Float)field(control,"x"),y=(Float)field(control,"y"),w=(Float)field(control,"w"),h=(Float)field(control,"h");
                String label=(String)field(control,"label");
                check(Math.abs((x+w/2.0f)-width/2.0f)<0.5f,"opening choice is centered: "+label);
                check(Math.abs(w/scale-1000.0f)<0.1f&&Math.abs(h/scale-88.0f)<0.1f,"opening choice matches reference size: "+label);
                float center=(height-y-h/2.0f)/height;
                if(label.startsWith("回家吧")){pig=true;check(Math.abs(center-0.385f)<0.002f,"pig choice stays between the palms");}
                if(label.startsWith("我是个鹤")){crane=true;check(Math.abs(center-0.505f)<0.002f,"crane choice stays between the palms");}
            }
            check(openingOptions==2&&pig&&crane,"both opening choices remain visible and centered");
        }
        int notebookRows=0;
        for(int index=0;index<buttons.size();index++) {
            Object control=buttons.get(index);
            float x=(Float)field(control,"x"),y=(Float)field(control,"y"),w=(Float)field(control,"w"),h=(Float)field(control,"h");
            check(x>=0 && y>=0 && x+w<=width+.5f && y+h<=height+.5f,"control inside viewport: "+field(control,"label"));
            for(int j=0;j<index;j++) {
                Object other=buttons.get(j);
                float ox=(Float)field(other,"x"),oy=(Float)field(other,"y"),ow=(Float)field(other,"w"),oh=(Float)field(other,"h");
                check(x+w<=ox+.5f || ox+ow<=x+.5f || y+h<=oy+.5f || oy+oh<=y+.5f,
                        "controls never overlap: "+field(control,"label")+" ["+x+","+y+","+w+","+h+"] / "+field(other,"label")+" ["+ox+","+oy+","+ow+","+oh+"]");
            }
            if((Boolean)field(control,"notebookRow")) {
                notebookRows++;
                if(field(control,"notebookEntry")!=null) {
                    int readingLines=0;
                    for(TextBox box:b.text) if(box.x>=x && box.x+box.w<=x+w+.5f && box.y>=y && box.y+box.h<=y+h+.5f && box.h/scale>=23) readingLines++;
                    check(readingLines==2,"notebook English and meaning use two separate large lines");
                }
            }
            if(question && (Boolean)field(control,"questionAction")) check(w/scale>=550 && h/scale>=104,"large question touch targets");
        }
        if(field(ui,"mode")==Overlay.Mode.NOTEBOOK) check(notebookRows==16,"notebook has sixteen touch rows");
        if(question) {
            check(b.speakers==1,"each question draws one real speaker texture, independent of font glyphs");
            int voiceButtons=0;
            for(Object button:buttons)if((Boolean)field(button,"speakerButton")){voiceButtons++;check((Float)field(button,"h")/scale>=79.99f && (Float)field(button,"w")/scale>=229.99f,"large rectangular voice target");check((Float)field(button,"x")>=width/2+360*scale,"voice target at upper right");check(!((String)field(button,"label")).contains("喇叭"),"speaker placeholder is not rendered as text");}
            check(voiceButtons==1,"the pronunciation button uses the icon rendering branch");
        }
        java.lang.reflect.Method titleMethod=Overlay.class.getDeclaredMethod("screenTitle");titleMethod.setAccessible(true);
        String title=(String)titleMethod.invoke(ui);int titles=0;
        for(TextBox box:b.text)if(question && box.text.equals(title) && box.y>height/2+350*scale){
            titles++;check(Math.abs(box.x+box.w/2-width/2)<.5f,"question title is centered over its panel: "+title);
        }
        if(question)check(titles==1,"each question draws one centered title");
        int englishRuns=0,answerRuns=0;
        boolean shown=(Boolean)field(ui,field(ui,"mode")==Overlay.Mode.CHALLENGE?"challengeRevealed":"revealed");
        for(int index=0;index<b.text.size();index++) {
            TextBox box=b.text.get(index);
            if (Boolean.TRUE.equals(field(ui, "updateNoticeOpen")) && !box.text.equals(title) && !box.text.equals("继续")) {
                check(box.h / scale >= 27.0f, "update notice body uses readable text: " + box.text);
            }
            if(box.text.equals("记得复习单词本")) {
                check(box.h/scale>=42,"exam notebook reminder uses large headline text");
                check(box.y+box.h<height/2,"exam reminder has a dedicated area above confirmation");
            }
            if(question) {
                float bottom=(box.y-height/2)/scale,top=bottom+box.h/scale;
                if(bottom>103 && top<245) { englishRuns++;check(box.h/scale>=40,"question English stays large, including long words"); }
                if(shown && bottom>=-103 && top<=0) { answerRuns++;check(Math.abs(box.h/scale-36)<.02f,"answer remains 36px; no long-definition shrinking"); }
            }
            for(int other=0;other<index;other++) {
                TextBox before=b.text.get(other);
                check(box.x+box.w<=before.x+.5f || before.x+before.w<=box.x+.5f || box.y+box.h<=before.y+.5f || before.y+before.h<=box.y+.5f,
                        "rendered labels overlap: "+box.text+" / "+before.text);
            }
            check(box.x>=-.5f && box.y>=-.5f && box.x+box.w<=width+.5f && box.y+box.h<=height+.5f,"rendered label inside viewport: "+box.text);
            for(Object button:buttons) {
                float x=(Float)field(button,"x"),y=(Float)field(button,"y"),w=(Float)field(button,"w"),h=(Float)field(button,"h");
                boolean contained=box.x>=x-.5f && box.y>=y-.5f && box.x+box.w<=x+w+.5f && box.y+box.h<=y+h+.5f;
                check(contained || box.x+box.w<=x+.5f || x+w<=box.x+.5f || box.y+box.h<=y+.5f || y+h<=box.y+.5f,"label crosses a control: "+box.text+" -> "+field(button,"label"));
            }
        }
        if(question) { check(englishRuns>0,"question English is drawn in its reading zone");if(shown)check(answerRuns>0,"revealed answer is drawn in its reading zone"); }
        previews++;Files.createDirectories(output);Files.write(output.resolve(name+".svg"),b.svg.append("</svg>\n").toString().getBytes(StandardCharsets.UTF_8));
    }
    static void report(){System.out.println("PASS LAYOUT024: "+checks+" bounds/overlap/touch checks across "+previews+" source render previews (synthetic font metrics)");}
}
