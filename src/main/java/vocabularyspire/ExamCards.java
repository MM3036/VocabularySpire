package vocabularyspire;

import basemod.abstracts.AbstractCardModifier;
import basemod.helpers.CardModifierManager;
import com.megacrit.cardcrawl.cards.AbstractCard;
import java.util.*;

final class ExamCards {
    static boolean supports(AbstractCard card, String stat) {
        if (card == null) return false;
        int base = "DAMAGE".equals(stat) ? card.baseDamage : card.baseBlock;
        String variable = "DAMAGE".equals(stat) ? "!D!" : "!B!";
        return base > 0 || base == 0 && card.rawDescription != null && card.rawDescription.contains(variable);
    }
    static boolean eligible(AbstractCard card) { return successes(card) < 3 && (supports(card, "DAMAGE") || supports(card, "BLOCK")); }
    static int successes(AbstractCard card) { ExamCardModifier mod = modifier(card); return mod == null ? 0 : mod.successes; }
    static ExamCardModifier modifier(AbstractCard card) {
        for (AbstractCardModifier mod : CardModifierManager.getModifiers(card, ExamCardModifier.ID))
            if (mod instanceof ExamCardModifier) return (ExamCardModifier) mod;
        return null;
    }
    static ExamCardModifier mark(AbstractCard card, String token) {
        ExamCardModifier mod = modifier(card);
        if (mod == null) { mod = new ExamCardModifier(); mod.cardToken = token; CardModifierManager.addModifier(card, mod); }
        else mod.cardToken = token;
        return mod;
    }
    static AbstractCard find(List<AbstractCard> deck, ExamSession exam) {
        AbstractCard atIndex = exam.cardIndex >= 0 && exam.cardIndex < deck.size() ? deck.get(exam.cardIndex) : null;
        ArrayList<AbstractCard> matches = new ArrayList<AbstractCard>();
        for (AbstractCard card : deck) {
            ExamCardModifier mod = modifier(card);
            if (mod != null && exam.cardToken != null && exam.cardToken.equals(mod.cardToken)) matches.add(card);
        }
        if (matches.size() == 1) return matches.get(0);
        if (matches.contains(atIndex)) return atIndex;
        // A crash before the next native save leaves the original, unchanged deck without its marker.
        if (matches.isEmpty() && atIndex != null && exam.cardId.equals(atIndex.cardID)) return atIndex;
        throw new IllegalStateException("找不到考试前选定的牌，请保留存档并提供日志");
    }
    static void apply(List<AbstractCard> deck, ExamSession exam) {
        AbstractCard card = find(deck, exam);
        ExamCardModifier mod = mark(card, exam.cardToken);
        mod.successes = Math.max(mod.successes, exam.afterSuccesses);
        mod.damageDelta = exam.afterDamage; mod.blockDelta = exam.afterBlock;
        card.initializeDescription(); card.applyPowers(); CardModifierManager.onCardModified(card);
    }
    static int value(AbstractCard card, String stat) {
        ExamCardModifier mod = modifier(card);
        return Math.max(0, "DAMAGE".equals(stat) ? card.baseDamage + (mod == null ? 0 : mod.damageDelta)
                : card.baseBlock + (mod == null ? 0 : mod.blockDelta));
    }
    private ExamCards() {}
}
