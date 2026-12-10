package vocabularyspire;
interface ChallengeGame {
    Object player() throws Exception;
    String roomKey() throws Exception;
    boolean hasGuide() throws Exception;
    void applyChoice(String choice) throws Exception;
    int maxHp() throws Exception;
    void maxHp(int value) throws Exception;
    String battleKey() throws Exception;
    void giveScrollCards(String token, int stage) throws Exception;
    boolean firstBossPassed() throws Exception;
    boolean firstBossVictory(Object room) throws Exception;
    boolean hasScroll() throws Exception;
    void giveWristBlade() throws Exception;
    default boolean hasWristBlade() throws Exception { return false; }
}
