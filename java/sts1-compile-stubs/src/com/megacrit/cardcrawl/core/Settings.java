package com.megacrit.cardcrawl.core;

import com.badlogic.gdx.graphics.Color;
import com.megacrit.cardcrawl.screens.DisplayOption;

import java.util.ArrayList;

public class Settings {
    public enum GameLanguage { ENG, ZHS, ZHT, JPN, KOR, DEU, FRA, RUS, SPA }
    public static GameLanguage language = GameLanguage.ENG;
    public static ArrayList<DisplayOption> displayOptions = new ArrayList<>();
    public static int displayIndex;
    public static final Color GOLD_COLOR = new Color(1f, 0.85f, 0.25f, 1f);
    public static final Color CREAM_COLOR = new Color(1f, 0.96f, 0.89f, 1f);
    public static boolean isTouchScreen;
    public static boolean TOUCHSCREEN_ENABLED;
    public static boolean isControllerMode;
    public static boolean isMobile;
    public static boolean isConsoleBuild;
    public static boolean isLetterbox;
    public static boolean isFourByThree;
    public static boolean isSixteenByTen;
    public static boolean isTwoSixteen;
    public static boolean isBeta;
    public static boolean isModded;
    public static boolean isDebug;
    public static boolean isDev;
    public static boolean FAST_MODE;
    public static boolean hideTopBar;
    public static boolean IS_FULLSCREEN;
    public static boolean IS_W_FULLSCREEN;
    public static boolean IS_V_SYNC;
    public static int MAX_FPS;
    public static int M_W = 1280;
    public static int M_H = 720;
    public static int SAVED_WIDTH;
    public static int SAVED_HEIGHT;
    public static int WIDTH = 1280;
    public static int HEIGHT = 720;
    public static int HORIZ_LETTERBOX_AMT;
    public static int VERT_LETTERBOX_AMT;
    public static float LETTERBOX_OFFSET_Y;
    public static float scale = 1.0f;
    public static float renderScale = 1.0f;
    public static float xScale = 1.0f;
    public static float yScale = 1.0f;
    public static float SCROLL_SPEED;
    public static float MAP_SCROLL_SPEED;
    public static float DEFAULT_SCROLL_LIMIT;
    public static float MAP_DST_Y;
    public static float CLICK_DIST_THRESHOLD;
    public static float CARD_DROP_END_Y;
    public static float POTION_W;
    public static float POTION_Y;
    public static float OPTION_Y;
    public static float EVENT_Y;
    public static float CARD_VIEW_PAD_X;
    public static float CARD_VIEW_PAD_Y;
    public static float HOVER_BUTTON_RISE_AMOUNT;
    public static float CARD_SNAP_THRESHOLD;
    public static float UI_SNAP_THRESHOLD;
    public static float FOUR_BY_THREE_OFFSET_Y;
    public static boolean SHOW_DMG_SUM;
    private static void initializeDisplay() {}
    private static void initializeGamePref(boolean isController) {}
}
