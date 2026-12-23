package vocabularyspire;

import com.megacrit.cardcrawl.cards.AbstractCard;
import java.util.Collections;
import java.util.List;

interface RiverRealmGame {
    Object player() throws Exception;
    String battleKey() throws Exception;
    boolean hasRelic(String id) throws Exception;
    void river(boolean owned, int charges) throws Exception;
    void realm() throws Exception;
    void dexterity(int amount) throws Exception;
    boolean finalCampfire() throws Exception;
    default List<AbstractCard> realmCards() throws Exception { return Collections.emptyList(); }
    default void addRealmCard(AbstractCard card) throws Exception { }
    default int realmCardCount(String cardId) throws Exception { return 0; }
    default AbstractCard realmCard(String cardId) throws Exception {
        for (AbstractCard card : realmCards()) if (cardId.equals(card.cardID)) return card;
        throw new IllegalStateException("无法读取元境卡牌 " + cardId);
    }
    default void saveRealmChoice() throws Exception { }
}
