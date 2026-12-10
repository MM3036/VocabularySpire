package vocabularyspire;
import com.megacrit.cardcrawl.relics.AbstractRelic;
interface JourneyGame {
    Object player() throws Exception;
    String signature() throws Exception;
    String battleKey() throws Exception;
    boolean roomChallengeAllowed() throws Exception;
    boolean hasRelic(String id) throws Exception;
    int learningRelicStage() throws Exception;
    void replaceLearningRelic(int stage, boolean blessingUsed) throws Exception;
    void blessingUsed(boolean used) throws Exception;
    int maxHp() throws Exception;
    int hp() throws Exception;
    void hp(int value) throws Exception;
    void maxHp(int value) throws Exception;
    void holdDeath() throws Exception;
    void revive(int hp) throws Exception;
    void defeat() throws Exception;
    void victory() throws Exception;
    boolean heartRoom() throws Exception;
}
