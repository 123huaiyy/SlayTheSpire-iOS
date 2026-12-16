package com.megacrit.cardcrawl.monsters;

import com.megacrit.cardcrawl.helpers.Hitbox;

public class AbstractMonster {
    public Hitbox hb = new Hitbox();
    public boolean isDeadOrEscaped() { return false; }
    public boolean isDying;
    public boolean escaped;
    public void renderTip(com.badlogic.gdx.graphics.g2d.SpriteBatch sb) {}
}
