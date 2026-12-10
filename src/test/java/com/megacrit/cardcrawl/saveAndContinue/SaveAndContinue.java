package com.megacrit.cardcrawl.saveAndContinue;
public class SaveAndContinue {
    public static int saves;
    public static SaveFile last;
    public static void save(SaveFile file) { saves++; last = file; }
}
