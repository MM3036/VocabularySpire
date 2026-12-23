package vocabularyspire;

import basemod.abstracts.CustomRelic;
import com.badlogic.gdx.graphics.Texture;

/** Keeps the game's fallback art if a graphics context or optional texture is unavailable. */
abstract class VocabularyRelic extends CustomRelic {
    private boolean acquisitionAnnounced;
    VocabularyRelic(String id) {
        super(id, "circlet.png", RelicTier.SPECIAL, LandingSound.CLINK);
        RelicArt.apply(this);
    }
    @Override public void onEquip() {
        super.onEquip();
        if (!acquisitionAnnounced) {
            acquisitionAnnounced = true;
            VocabularySpire.relicAcquired(name);
        }
    }
    @Override public void addCampfireOption(java.util.ArrayList<com.megacrit.cardcrawl.ui.campfire.AbstractCampfireOption> options) {
        RealmCampfireOption.add(options);
    }
    @Override public void loadLargeImg() {
        if (!RelicArt.usable(largeImg)) {
            String symbol = RelicArt.symbol(relicId);
            Texture image = RelicArt.popupTexture(symbol == null ? null : symbol + "-large");
            if (image != null) largeImg = image;
            else super.loadLargeImg();
        }
    }
}
