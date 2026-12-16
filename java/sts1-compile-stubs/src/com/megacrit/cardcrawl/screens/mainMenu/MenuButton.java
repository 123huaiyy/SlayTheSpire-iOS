package com.megacrit.cardcrawl.screens.mainMenu;

public class MenuButton {
    public enum ClickResult {
        PLAY, PATCH_NOTES, QUIT
    }

    public ClickResult result;
    private String label;

    public MenuButton(ClickResult r, int i) {
        this.result = r;
    }

    public void setLabel() {}
    public void buttonEffect() {}
}
