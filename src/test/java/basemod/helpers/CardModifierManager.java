package basemod.helpers;
import basemod.abstracts.AbstractCardModifier;
import com.megacrit.cardcrawl.cards.AbstractCard;
import java.util.*;
/** Models storage injected by MTS, while exercising the real BaseMod modifier interface. */
public final class CardModifierManager {
    private static final IdentityHashMap<AbstractCard, ArrayList<AbstractCardModifier>> values = new IdentityHashMap<AbstractCard, ArrayList<AbstractCardModifier>>();
    public static ArrayList<AbstractCardModifier> modifiers(AbstractCard card) {
        if (!values.containsKey(card)) values.put(card, new ArrayList<AbstractCardModifier>());
        return values.get(card);
    }
    public static void addModifier(AbstractCard card, AbstractCardModifier mod) { modifiers(card).add(mod); }
    public static ArrayList<AbstractCardModifier> getModifiers(AbstractCard card, String id) {
        ArrayList<AbstractCardModifier> result = new ArrayList<AbstractCardModifier>();
        for (AbstractCardModifier mod : modifiers(card)) if (id.equals(mod.identifier(card))) result.add(mod);
        return result;
    }
    public static void onCardModified(AbstractCard card) {}
}
