package com.megacrit.cardcrawl.core;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.megacrit.cardcrawl.characters.CharacterManager;
import com.megacrit.cardcrawl.screens.mainMenu.MainMenuScreen;

public class CardCrawlGame {
    public static String VERSION_NUM = "[V2.3.3] (12-01-2022)";
    public static String TRUE_VERSION_NUM = "2022-12-01";
    public static Object displayTimer;
    public static MainMenuScreen mainMenuScreen = new MainMenuScreen();
    public static CharacterManager characterManager = new CharacterManager();
    private OrthographicCamera camera = new OrthographicCamera();
    public void create() {}
    public void render() {}
    public void update() {}
    public void dispose() {}
}
