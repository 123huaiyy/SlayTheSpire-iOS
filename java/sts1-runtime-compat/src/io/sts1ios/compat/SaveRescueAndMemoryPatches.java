package io.sts1ios.compat;

import com.evacipated.cardcrawl.modthespire.lib.SpirePatch2;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.helpers.Prefs;
import com.megacrit.cardcrawl.saveAndContinue.SaveAndContinue;
import com.megacrit.cardcrawl.saveAndContinue.SaveFile;
import com.megacrit.cardcrawl.screens.mainMenu.MainMenuScreen;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Provides:
 * 1. MainMenu arrival notification to ModCrashSentinel (marks session healthy so non-culprit mods stay enabled).
 * 2. Automatic .bak rescue for autosaves and critical preferences if iOS jetsam/background kill interrupts a write.
 */
public final class SaveRescueAndMemoryPatches {
    private static volatile boolean sentinelCommitted = false;

    private SaveRescueAndMemoryPatches() {}

    public static void notifyMainMenuReached() {
        if (sentinelCommitted) {
            return;
        }
        sentinelCommitted = true;
        try {
            Class<?> bootCls = Class.forName("io.sts1ios.boot.StS1BootMain");
            Method m = bootCls.getMethod("markGameHealthy");
            m.invoke(null);
        } catch (Throwable t) {
            System.out.println("[StS1Compat] MainMenu reached (sentinel notify skipped: " + t.getMessage() + ")");
        }
    }

    public static boolean rescueBackupIfCorrupt(File targetFile) {
        if (targetFile == null) {
            return false;
        }
        File bakFile = new File(targetFile.getParentFile(), targetFile.getName() + ".bak");
        if ((!targetFile.exists() || targetFile.length() == 0) && bakFile.exists() && bakFile.length() > 0) {
            try {
                Files.copy(bakFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                System.err.println("[StS1Compat] Restored empty/missing save from backup: " + targetFile.getName());
                return true;
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    public static void writeBackup(File targetFile) {
        if (targetFile == null || !targetFile.exists() || targetFile.length() == 0) {
            return;
        }
        try {
            File bakFile = new File(targetFile.getParentFile(), targetFile.getName() + ".bak");
            Files.copy(targetFile.toPath(), bakFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (Throwable ignored) {
        }
    }

    @SpirePatch2(
            clz = MainMenuScreen.class,
            method = "update"
    )
    public static class MainMenuSentinelPatch {
        public static void Prefix() {
            notifyMainMenuReached();
        }
    }

    @SpirePatch2(
            clz = SaveAndContinue.class,
            method = "loadSaveFile",
            paramtypez = {AbstractPlayer.PlayerClass.class},
            optional = true
    )
    public static class SaveLoadRescuePatch {
        public static void Prefix(AbstractPlayer.PlayerClass c) {
            if (c == null) return;
            try {
                String path = SaveAndContinue.getPlayerSavePath(c);
                if (path != null) {
                    rescueBackupIfCorrupt(new File(path));
                }
            } catch (Throwable ignored) {
            }
        }
    }

    @SpirePatch2(
            clz = SaveAndContinue.class,
            method = "save",
            paramtypez = {SaveFile.class},
            optional = true
    )
    public static class SaveBackupPatch {
        public static void Postfix(SaveFile save) {
            if (save == null) return;
            try {
                File savesDir = new File("saves");
                File[] files = savesDir.listFiles();
                if (files != null) {
                    for (File f : files) {
                        if (f.isFile() && f.getName().endsWith(".autosave")) {
                            writeBackup(f);
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    @SpirePatch2(
            clz = Prefs.class,
            method = "flush",
            optional = true
    )
    public static class PrefsBackupPatch {
        public static void Postfix(Prefs __instance) {
            if (__instance != null && __instance.filepath != null && !__instance.filepath.isEmpty()) {
                writeBackup(new File(__instance.filepath));
            }
        }
    }
}
