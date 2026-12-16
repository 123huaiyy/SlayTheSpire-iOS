package com.evacipated.cardcrawl.modthespire.ui;

import com.evacipated.cardcrawl.modthespire.ModInfo;
import java.util.Properties;

/** Headless stub preserving Loader / HandleCrash compile references without AWT/Swing. */
public class ModSelectWindow {
    public static Properties getDefaults() {
        return new Properties();
    }

    public ModSelectWindow(ModInfo[] allModInfos, boolean skipLauncher) {
    }

    public void setVisible(boolean b) {}
    public void setState(int state) {}
    public void toFront() {}
    public void requestFocus() {}
    public void warnAboutMissingVersions() {}
    public void startCheckingForMTSUpdate() {}
}
