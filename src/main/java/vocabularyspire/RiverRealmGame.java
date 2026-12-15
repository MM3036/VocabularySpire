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
}
