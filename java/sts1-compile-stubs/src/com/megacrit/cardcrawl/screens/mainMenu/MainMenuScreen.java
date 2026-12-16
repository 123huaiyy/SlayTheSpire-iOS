package com.megacrit.cardcrawl.screens.mainMenu;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import java.util.ArrayList;

public class MainMenuScreen {
    public enum CurScreen {
        MAIN_MENU, CARD_LIBRARY
    }

    public CurScreen screen = CurScreen.MAIN_MENU;
    public ArrayList<MenuButton> buttons = new ArrayList<>();

    public void darken() {}
    public void lighten() {}
    public void update() {}
    public void render(SpriteBatch sb) {}
    public void setMainMenuButtons() {}
}
