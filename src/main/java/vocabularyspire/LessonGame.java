package vocabularyspire;
interface LessonGame {
    Object player() throws Exception;
    String roomKey() throws Exception;
    boolean eventRoom() throws Exception;
    int hp() throws Exception;
    int maxHp() throws Exception;
    void giveRelic(String branch) throws Exception;
    void health(int max, int hp) throws Exception;
}
