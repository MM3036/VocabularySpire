package com.megacrit.cardcrawl.events;
public class GenericEventDialog {
    public String body;
    public java.util.ArrayList<String> options=new java.util.ArrayList<String>();
    public void setDialogOption(String text){options.add(text);}
    public void clearAllDialogs(){options.clear();}
    public void updateBodyText(String text){body=text;}
}
