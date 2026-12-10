package com.megacrit.cardcrawl.ui.campfire;
/** Compile-only native API signature; never packaged. */
public abstract class AbstractCampfireOption {
    public boolean usable = true;
    protected String label, description;
    protected com.badlogic.gdx.graphics.Texture img;
    public AbstractCampfireOption() {}
    public void update() {}
    public abstract void useOption();
}
