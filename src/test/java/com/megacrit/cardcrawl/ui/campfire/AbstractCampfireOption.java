package com.megacrit.cardcrawl.ui.campfire;
/** Only the API and BaseMod selection contract are simulated; not native game code. */
public abstract class AbstractCampfireOption {
    public boolean usable = true;
    protected String label, description;
    protected com.badlogic.gdx.graphics.Texture img;
    public boolean clicked, selectionBeforeUse;
    public AbstractCampfireOption() {}
    private void select() {
        com.megacrit.cardcrawl.rooms.RestRoom room=(com.megacrit.cardcrawl.rooms.RestRoom)com.megacrit.cardcrawl.dungeons.AbstractDungeon.room;
        room.campfireUI.somethingSelected=!(basemod.BaseMod.subscriber instanceof basemod.interfaces.PostCampfireSubscriber)
                || ((basemod.interfaces.PostCampfireSubscriber)basemod.BaseMod.subscriber).receivePostCampfire();
    }
    public void update() {
        if (!clicked || !usable) return;
        clicked=false;
        if(selectionBeforeUse)select();
        useOption();
        if(!selectionBeforeUse)select();
    }
    public abstract void useOption();
}
