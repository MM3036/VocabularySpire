package com.megacrit.cardcrawl.helpers;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.utils.Array;
/** Test fixture only; uses an empty font to exercise input without a real game. */
public final class FontHelper {
    public static final BitmapFont tipBodyFont;
    static {
        BitmapFont.BitmapFontData data = new BitmapFont.BitmapFontData();
        data.capHeight = 20; data.lineHeight = 30;
        Array<TextureRegion> regions = new Array<TextureRegion>();
        regions.add(new TextureRegion());
        tipBodyFont = new BitmapFont(data, regions, false);
    }
}
