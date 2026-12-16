package com.megacrit.cardcrawl.saveAndContinue;

import com.megacrit.cardcrawl.characters.AbstractPlayer;

public class SaveAndContinue {
    public static String getPlayerSavePath(AbstractPlayer.PlayerClass c) {
        return "saves/" + c.name() + ".autosave";
    }
    public static SaveFile loadSaveFile(AbstractPlayer.PlayerClass c) {
        return new SaveFile();
    }
    public static void save(SaveFile save) {}
}
