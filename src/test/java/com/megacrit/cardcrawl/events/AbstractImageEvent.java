package com.megacrit.cardcrawl.events;
public abstract class AbstractImageEvent extends AbstractEvent {
    public GenericEventDialog imageEventText=new GenericEventDialog();
    public String title,image;
    public AbstractImageEvent(String name,String body,String image){title=name;this.image=image;imageEventText.body=body;}
    protected abstract void buttonEffect(int index);
}
