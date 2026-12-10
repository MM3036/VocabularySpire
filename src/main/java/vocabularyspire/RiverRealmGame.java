package vocabularyspire;

interface RiverRealmGame {
    Object player() throws Exception;
    String battleKey() throws Exception;
    boolean hasRelic(String id) throws Exception;
    void river(boolean owned, int charges) throws Exception;
    void realm() throws Exception;
    void dexterity(int amount) throws Exception;
    boolean finalCampfire() throws Exception;
}
