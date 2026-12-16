package com.megacrit.cardcrawl.helpers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public class Hitbox {
    public float x, y, width, height, cX, cY;
    public boolean hovered, justHovered, clicked, clickStarted;
    public Hitbox() {}
    public Hitbox(float w, float h) { this.width = w; this.height = h; }
    public Hitbox(float x, float y, float w, float h) { this.x = x; this.y = y; this.width = w; this.height = h; }
    public void update() {}
    public void update(float x, float y) {}
    public void render(SpriteBatch sb) {}
    public void resize(float w, float h) {}
    public void move(float cx, float cy) {}
}
