package vocabularyspire;

import com.megacrit.cardcrawl.cards.AbstractCard;
import java.util.List;

interface ExamGame {
    Object player() throws Exception;
    String signature() throws Exception;
    String battleKey() throws Exception;
    boolean postCombat() throws Exception;
    boolean approved() throws Exception;
    List<AbstractCard> deck() throws Exception;
    void save() throws Exception;
}
