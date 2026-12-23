package vocabularyspire;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;

/** Keep native max-HP gains relative to the current cap after study penalties. */
@SpirePatch(cls = "com.megacrit.cardcrawl.core.AbstractCreature", method = "increaseMaxHp",
        paramtypez = {int.class, boolean.class})
public final class MaxHealthGainPatch {
    private static final ThreadLocal<Integer> BEFORE = new ThreadLocal<Integer>();

    @SpirePrefixPatch
    public static void Prefix(Object __instance) {
        if (!VocabularySpire.gameplayExtrasEnabled()) return;
        try {
            BEFORE.set(__instance.getClass().getField("maxHealth").getInt(__instance));
        } catch (ReflectiveOperationException | RuntimeException error) {
            BEFORE.remove();
            VocabularySpire.log("max health gain prefix", error);
        }
    }

    @SpirePostfixPatch
    public static void Postfix(Object __instance, int amount, boolean showEffect) {
        Integer before = BEFORE.get();
        BEFORE.remove();
        if (before == null || amount <= 0) return;
        try {
            int target = (int)Math.min(Integer.MAX_VALUE, (long)before + amount);
            java.lang.reflect.Field maximum = __instance.getClass().getField("maxHealth");
            maximum.setInt(__instance, target);
            java.lang.reflect.Field current = __instance.getClass().getField("currentHealth");
            int hp = current.getInt(__instance);
            if (hp > target) current.setInt(__instance, target);
            try { __instance.getClass().getMethod("healthBarUpdatedEvent").invoke(__instance); }
            catch (NoSuchMethodException ignored) {}
        } catch (ReflectiveOperationException | RuntimeException error) {
            VocabularySpire.log("max health gain postfix", error);
        }
    }
}
