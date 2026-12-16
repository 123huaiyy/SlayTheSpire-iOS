package com.megacrit.cardcrawl.helpers;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public class FontHelper {
    public static BitmapFont tipBodyFont;
    public static BitmapFont cardDescFont_N;
    public static BitmapFont buttonLabelFont;
    public static BitmapFont SCP_cardTitleFont_small;
    public static void renderFontLeftTopAligned(SpriteBatch sb, BitmapFont f, String msg, float x, float y, Color c) {}
    public static void renderFontRightTopAligned(SpriteBatch sb, BitmapFont f, String msg, float x, float y, Color c) {}
    public static void renderFontCentered(SpriteBatch sb, BitmapFont f, String msg, float x, float y, Color c) {}
    public static void renderSmartText(SpriteBatch sb, BitmapFont f, String msg, float x, float y, float lw, float ls, Color c) {}
    public static float getSmartHeight(BitmapFont f, String msg, float lw, float ls) { return 0f; }
}
