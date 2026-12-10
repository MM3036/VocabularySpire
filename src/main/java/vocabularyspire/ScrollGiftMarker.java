package vocabularyspire;
import basemod.abstracts.AbstractCardModifier;
import com.megacrit.cardcrawl.cards.AbstractCard;

/** Serializable identity only; does not change a gifted card's gameplay values. */
public final class ScrollGiftMarker extends AbstractCardModifier {
    public static final String ID = "VocabularySpire:ScrollGift";
    public String token, slot;
    public ScrollGiftMarker() {}
    @Override public String identifier(AbstractCard card) { return ID; }
    @Override public AbstractCardModifier makeCopy() { ScrollGiftMarker copy = new ScrollGiftMarker(); copy.token = token; copy.slot = slot; return copy; }
}
