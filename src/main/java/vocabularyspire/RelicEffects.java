package vocabularyspire;

import java.lang.reflect.*;

/** Queue native actions; powers are granted once per battle, rather than on each update. */
final class RelicEffects {
    private static Object construct(String name, Object... arguments) throws Exception {
        for (Constructor<?> ctor : Class.forName(name).getConstructors()) {
            Class<?>[] types = ctor.getParameterTypes();
            if (types.length != arguments.length) continue;
            boolean matches = true;
            for (int i = 0; i < types.length; i++) {
                if (types[i] == int.class ? !(arguments[i] instanceof Integer) : types[i] == boolean.class ? !(arguments[i] instanceof Boolean) : !types[i].isInstance(arguments[i])) matches = false;
            }
            if (matches) return ctor.newInstance(arguments);
        }
        throw new NoSuchMethodException(name);
    }
    private static Object player() throws Exception { return Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon").getField("player").get(null); }
    private static void queue(Object action) throws Exception {
        Object manager = Class.forName("com.megacrit.cardcrawl.dungeons.AbstractDungeon").getField("actionManager").get(null);
        manager.getClass().getMethod("addToBottom", Class.forName("com.megacrit.cardcrawl.actions.AbstractGameAction")).invoke(manager, action);
    }
    static void draw(Object relic, int amount) {
        try {
            queue(construct("com.megacrit.cardcrawl.actions.common.DrawCardAction", player(), amount));
            relic.getClass().getMethod("flash").invoke(relic);
        } catch (Exception | LinkageError e) { VocabularySpire.log("extra draw", e); }
    }
    static void power(Object relic, String kind, int amount) {
        power(relic,kind,amount,false);
    }
    static void power(Object relic, String kind, int amount, boolean ritual) {
        try { powerChecked(relic,kind,amount,ritual); }
        catch (Exception | LinkageError e) { VocabularySpire.log("relic power",e); }
    }
    static void powerChecked(Object relic, String kind, int amount, boolean ritual) throws Exception {
        Object player = player();
        Object power = ritual ? construct("com.megacrit.cardcrawl.powers." + kind,player,amount,true)
                : construct("com.megacrit.cardcrawl.powers." + kind,player,amount);
        queue(construct("com.megacrit.cardcrawl.actions.common.ApplyPowerAction",player,player,power,amount));
        // A cosmetic flash failure must not make a successfully queued action retry twice.
        try { if (relic != null) relic.getClass().getMethod("flash").invoke(relic); }
        catch (ReflectiveOperationException ignored) {}
    }
    private RelicEffects() {}
}
