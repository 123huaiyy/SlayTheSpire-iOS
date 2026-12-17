package com.evacipated.cardcrawl.modthespire;

import javassist.ClassPool;
import javassist.CtBehavior;
import javassist.CtClass;
import javassist.CtConstructor;
import javassist.CtMethod;
import javassist.Modifier;
import javassist.NotFoundException;

/**
 * Rewrites desktop-only native classes inside desktop-1.0.jar (Steamworks4j JNI bindings
 * and LWJGL/OIS DesktopControllerManager) to safe no-op Java implementations using Javassist
 * within MTSClassPool so they share the exact runtime ClassLoader & package with callers
 * and are cached automatically in patched-delta-*.jar.
 */
public final class IosDesktopCompatPatches {
    private static final String[] STEAM_NATIVE_CLASSES = {
        "com.codedisaster.steamworks.SteamAppsNative",
        "com.codedisaster.steamworks.SteamControllerNative",
        "com.codedisaster.steamworks.SteamFriendsNative",
        "com.codedisaster.steamworks.SteamHTTPNative",
        "com.codedisaster.steamworks.SteamInterface",
        "com.codedisaster.steamworks.SteamID",
        "com.codedisaster.steamworks.SteamMatchmakingNative",
        "com.codedisaster.steamworks.SteamMatchmakingPingResponse",
        "com.codedisaster.steamworks.SteamMatchmakingPlayersResponse",
        "com.codedisaster.steamworks.SteamMatchmakingRulesResponse",
        "com.codedisaster.steamworks.SteamMatchmakingServerListResponse",
        "com.codedisaster.steamworks.SteamMatchmakingServersNative",
        "com.codedisaster.steamworks.SteamNetworkingNative",
        "com.codedisaster.steamworks.SteamRemoteStorageNative",
        "com.codedisaster.steamworks.SteamScreenshotsNative",
        "com.codedisaster.steamworks.SteamUGCNative",
        "com.codedisaster.steamworks.SteamUserNative",
        "com.codedisaster.steamworks.SteamUserStatsNative",
        "com.codedisaster.steamworks.SteamUtilsNative",
    };

    private IosDesktopCompatPatches() {}

    public static void apply(ClassPool pool) {
        if (pool == null) return;
        int patchedMethods = 0;
        for (String clsName : STEAM_NATIVE_CLASSES) {
            try {
                CtClass cc = pool.get(clsName);
                for (CtMethod m : cc.getDeclaredMethods()) {
                    if (Modifier.isNative(m.getModifiers())) {
                        m.setModifiers(m.getModifiers() & ~Modifier.NATIVE);
                        m.setBody(defaultReturnBody(m.getReturnType()));
                        patchedMethods++;
                    }
                }
            } catch (NotFoundException ignored) {
            } catch (Throwable t) {
                System.err.println("[MTS-iOS Compat] Failed neutering native class " + clsName + ": " + t.getMessage());
            }
        }

        // Neutralize LibGDX DesktopControllerManager (loads gdx-controllers-desktop / OIS JNI)
        try {
            CtClass dcm = pool.get("com.badlogic.gdx.controllers.desktop.DesktopControllerManager");
            for (CtConstructor c : dcm.getDeclaredConstructors()) {
                c.setBody(
                    "{ this.controllers = new com.badlogic.gdx.utils.Array(); " +
                    "this.listeners = new com.badlogic.gdx.utils.Array(); }"
                );
                patchedMethods++;
            }
        } catch (NotFoundException ignored) {
        } catch (Throwable t) {
            System.err.println("[MTS-iOS Compat] Failed patching DesktopControllerManager: " + t.getMessage());
        }

        if (patchedMethods > 0) {
            System.out.println("[MTS-iOS Compat] Patched " + patchedMethods + " desktop Steam/Controller entries.");
        }
    }

    private static String defaultReturnBody(CtClass ret) throws NotFoundException {
        if (ret == CtClass.voidType) return "{ return; }";
        if (ret == CtClass.booleanType) return "{ return false; }";
        if (ret == CtClass.byteType) return "{ return (byte)0; }";
        if (ret == CtClass.shortType) return "{ return (short)0; }";
        if (ret == CtClass.charType) return "{ return (char)0; }";
        if (ret == CtClass.intType) return "{ return 0; }";
        if (ret == CtClass.longType) return "{ return 0L; }";
        if (ret == CtClass.floatType) return "{ return 0.0f; }";
        if (ret == CtClass.doubleType) return "{ return 0.0; }";
        if ("java.lang.String".equals(ret.getName())) return "{ return \"\"; }";
        return "{ return null; }";
    }
}
