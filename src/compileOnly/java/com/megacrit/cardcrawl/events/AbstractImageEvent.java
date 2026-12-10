package com.megacrit.cardcrawl.events;
public abstract class AbstractImageEvent extends AbstractEvent {
    public com.megacrit.cardcrawl.events.GenericEventDialog imageEventText;
    public AbstractImageEvent(String name, String body, String image) {}
    protected abstract void buttonEffect(int index);
}
