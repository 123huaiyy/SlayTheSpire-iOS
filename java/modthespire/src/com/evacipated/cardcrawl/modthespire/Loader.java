package com.evacipated.cardcrawl.modthespire;

import com.evacipated.cardcrawl.modthespire.lib.SpireConfig;
import com.evacipated.cardcrawl.modthespire.steam.SteamSearch;
import com.evacipated.cardcrawl.modthespire.ui.ModSelectWindow;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import com.vdurmont.semver4j.Semver;
import io.sts1ios.gdx.GdxSdlNatives;
import javassist.ClassPath;
import javassist.ClassPool;
import org.objectweb.asm.ClassReader;

import java.io.*;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.List;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

public class Loader
{
    public static boolean DEBUG = false;
    public static boolean OUT_JAR = false;
    public static boolean PACKAGE = false;
    public static boolean CLOSE_WHEN_FINISHED = false;

    public static Semver MTS_VERSION;
    public static String MOD_DIR = "mods/";
    private static String BETA_SUBDIR = "beta/";
    public static String STS_JAR = "desktop-1.0.jar";
    private static String MAC_STS_JAR = "SlayTheSpire.app/Contents/Resources/" + STS_JAR;
    private static String STS_JAR2 = "SlayTheSpire.jar";
    public static String COREPATCHES_JAR = "/corepatches.jar";
    private static final String COREPATCHES_LWJGL3_JAR = "/corepatches-lwjgl3.jar";
    static String KOTLIN_JAR = "/kotlin.jar";
    static String LWJGL3_JAR = "/lwjgl3.jar";
    public static String STS_PATCHED_JAR = "desktop-1.0-patched.jar";
    public static String JRE_51_DIR = "jre1.8.0_51";
    public static ModInfo[] MODINFOS;
    private static ModInfo[] ALLMODINFOS;
    private static ClassPool POOL;
    private static List<SteamSearch.WorkshopInfo> WORKSHOP_INFOS;

    public static SpireConfig MTS_CONFIG;
    public static String STS_VERSION = null;
    public static boolean STS_BETA = false;
    public static boolean allowBeta = false;
    public static String profileArg = null;
    public static List<String> manualModIds = null;

    public static String[] ARGS;
    public static boolean SKIP_INTRO = false;
    public static boolean LWJGL3_ENABLED = false;
    private static ModSelectWindow ex;

    private static final List<URL> extraJars = new ArrayList<>();

    public static boolean isModLoaded(String modID)
    {
        for (int i=0; i<MODINFOS.length; ++i) {
            if (modID.equals(MODINFOS[i].ID)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isModSideloaded(String modID)
    {
        modID = "__sideload_" + modID;
        for (int i=0; i<MODINFOS.length; ++i) {
            if (modID.equals(MODINFOS[i].ID)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isModLoadedOrSideloaded(String modID)
    {
        return isModLoaded(modID) || isModSideloaded(modID);
    }

    public static ClassPool getClassPool()
    {
        return POOL;
    }

    public static List<SteamSearch.WorkshopInfo> getWorkshopInfos()
    {
        return WORKSHOP_INFOS;
    }

    public static void main(String[] args)
    {
        String propDesktop = System.getProperty("sts1.mts.desktop_jar");
        if (propDesktop != null && !propDesktop.isEmpty()) {
            STS_JAR = propDesktop;
        }
        String propMods = System.getProperty("sts1.mts.mods_dir");
        if (propMods != null && !propMods.isEmpty()) {
            MOD_DIR = propMods.endsWith("/") ? propMods : (propMods + "/");
        }
        ARGS = args;
        try {
            Properties defaults = new Properties();
            defaults.setProperty("debug", Boolean.toString(false));
            defaults.setProperty("out-jar", Boolean.toString(false));
            defaults.setProperty("package", Boolean.toString(false));
            defaults.setProperty("close-when-finished", Boolean.toString(false));
            defaults.setProperty("allow-beta", Boolean.toString(true));
            defaults.setProperty("skip-launcher", Boolean.toString(true));
            defaults.setProperty("skip-intro", Boolean.toString(false));
            defaults.setProperty("mods", "");
            defaults.putAll(ModSelectWindow.getDefaults());
            MTS_CONFIG = new SpireConfig(null, "ModTheSpire", defaults);
        } catch (IOException e) {
            e.printStackTrace();
        }
        List<String> argList = Arrays.asList(args);
        DEBUG = MTS_CONFIG.getBool("debug");
        OUT_JAR = MTS_CONFIG.getBool("out-jar");
        PACKAGE = MTS_CONFIG.getBool("package");
        CLOSE_WHEN_FINISHED = MTS_CONFIG.getBool("close-when-finished");
        allowBeta = MTS_CONFIG.getBool("allow-beta");
        boolean skipLauncher = MTS_CONFIG.getBool("skip-launcher");
        SKIP_INTRO = MTS_CONFIG.getBool("skip-intro");
        profileArg = MTS_CONFIG.getString("profile");
        String modIds = MTS_CONFIG.getString("mods");
        if (!LWJGL3_ENABLED) {
            LWJGL3_ENABLED = MTS_CONFIG.getBool("imgui");
        }

        if (argList.contains("--debug")) {
            DEBUG = true;
        }
        
        if (argList.contains("--out-jar")) {
            OUT_JAR = true;
        }
        if (argList.contains("--package")) {
            PACKAGE = true;
        }
        if (argList.contains("--close-when-finished")) {
            CLOSE_WHEN_FINISHED = true;
        }

        if (argList.contains("--allow-beta")) {
            allowBeta = true;
        }

        if (argList.contains("--skip-launcher")) {
            skipLauncher = true;
        }
        if (argList.contains("--skip-intro")) {
            SKIP_INTRO = true;
        }
        if (argList.contains("--imgui")) {
            LWJGL3_ENABLED = true;
        }

        int profileArgIndex = argList.indexOf("--profile");
        if (profileArgIndex >= 0 && argList.size() > profileArgIndex + 1) {
            profileArg = argList.get(profileArgIndex+1);
        }

        int modIdsIndex = argList.indexOf("--mods");
        if (modIdsIndex >= 0 && argList.size() > modIdsIndex + 1) {
            modIds = argList.get(modIdsIndex+1);
        }
        if (!modIds.isEmpty()) {
            manualModIds = Arrays.asList(modIds.split(","));
            profileArg = null;
            skipLauncher = true;
        }

        loadMTSVersion();

        String propDesktopJar = System.getProperty("sts1.mts.desktop_jar");
        if (propDesktopJar != null && !propDesktopJar.trim().isEmpty()) {
            STS_JAR = propDesktopJar.trim();
        }
        String propModsDir = System.getProperty("sts1.mts.mods_dir");
        if (propModsDir != null && !propModsDir.trim().isEmpty()) {
            String trimmed = propModsDir.trim();
            MOD_DIR = (trimmed.endsWith("/") || trimmed.endsWith(File.separator))
                    ? trimmed : (trimmed + File.separator);
        }

        // Check if we are desktop-1.0.jar
        try {
            String thisJarName = new File(Loader.class.getProtectionDomain().getCodeSource().getLocation().toURI().getPath()).getName();
            if (thisJarName.equals(STS_JAR)) {
                STS_JAR = STS_JAR2;
            }
        } catch (URISyntaxException e) {
            // NOP
        }
        // Check that desktop-1.0.jar exists
        {
            File tmp = new File(STS_JAR);
            if (!tmp.exists()) {
                // Search for Steam install
                String steamJar = SteamSearch.findDesktopJar();
                if (steamJar != null && new File(steamJar).exists()) {
                    STS_JAR = steamJar;
                } else {
                    // Check if for the Mac version
                    tmp = new File(MAC_STS_JAR);
                    checkFileInfo(tmp);
                    if (!tmp.exists()) {
                        checkFileInfo(new File("SlayTheSpire.app"));
                        checkFileInfo(new File("SlayTheSpire.app/Contents"));
                        checkFileInfo(new File("SlayTheSpire.app/Contents/Resources"));

                        System.err.println("Unable to find '" + STS_JAR + "'");
                        GdxSdlNatives.showFatalError("找不到游戏核心 JAR", STS_JAR);
                        return;
                    } else {
                        System.out.println("Using Mac version at: " + MAC_STS_JAR);
                        STS_JAR = MAC_STS_JAR;
                    }
                }
            }
        }

        List<SteamSearch.WorkshopInfo> workshopInfos = new ArrayList<>();
        WORKSHOP_INFOS = workshopInfos;
        findGameVersion();

        ALLMODINFOS = getAllMods(workshopInfos);
        File[] selectedModFiles = resolveOverrideModFiles(ALLMODINFOS);
        runMods(selectedModFiles);
    }

    private static File[] resolveOverrideModFiles(ModInfo[] all)
    {
        String overridePath = System.getProperty("sts1.mts.override_jars");
        if (overridePath != null && !overridePath.trim().isEmpty()) {
            File f = new File(overridePath.trim());
            if (f.isFile()) {
                try {
                    List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
                    List<File> out = new ArrayList<>();
                    for (String line : lines) {
                        String p = line == null ? "" : line.trim();
                        if (!p.isEmpty()) {
                            File jf = new File(p);
                            if (jf.isFile()) out.add(jf);
                        }
                    }
                    if (!out.isEmpty()) {
                        return out.toArray(new File[0]);
                    }
                } catch (IOException ignored) {
                }
            }
        }
        if (manualModIds != null && !manualModIds.isEmpty()) {
            List<File> matched = new ArrayList<>();
            for (String wantedId : manualModIds) {
                for (ModInfo mi : all) {
                    if (mi.ID != null && mi.ID.equalsIgnoreCase(wantedId)) {
                        try { matched.add(new File(mi.jarURL.toURI())); } catch (Exception ignored) {}
                        break;
                    }
                }
            }
            return matched.toArray(new File[0]);
        }
        return new File[0];
    }

    public static void closeWindow()
    {
    }

    public static void restoreWindowOnCrash()
    {
    }

    // runMods - sets up the ClassLoader, sets the isModded flag and launches the game
    public static void runMods(File[] modJars)
    {
        if (Loader.DEBUG) {
            System.out.println("Running with debug mode turned ON...");
            System.out.println();
        }
        try {
            {
                ModInfo[] modInfos = buildInfoArray(modJars, manualModIds);
                checkDependencies(modInfos);
                modInfos = orderDependencies(modInfos);
                MODINFOS = modInfos;
            }

            printMTSInfo(System.out);

            if (Loader.class.getResource(KOTLIN_JAR) != null) {
                unpackJar(KOTLIN_JAR);
            }

            MTSClassLoader loader = new MTSClassLoader(Loader.class.getResourceAsStream(COREPATCHES_JAR), buildUrlArray(MODINFOS), Loader.class.getClassLoader());
            URL corePatchesURL = unpackResourceJarToUrl(Loader.COREPATCHES_JAR);

            if (modJars.length > 0) {
                File deltaCacheJar = resolveDeltaCacheFile(MODINFOS);
                boolean deltaHit = deltaCacheJar != null && deltaCacheJar.isFile() && deltaCacheJar.length() > 128;
                if (deltaHit) {
                    System.out.println("[MTS-iOS] Hit patched-delta cache: " + deltaCacheJar.getName());
                    GdxSdlNatives.setLoadingProgress(75, "命中补丁缓存，极速加载中...");
                    try (FileInputStream dfis = new FileInputStream(deltaCacheJar)) {
                        loader.loadOverrideJarStream(dfis);
                    }
                    // Still populate annotationDBMap for @SpireInitializer mods cleanly
                    Patcher.findPatches(MODINFOS);
                } else {
                    MTSClassLoader tmpPatchingLoader = new MTSClassLoader(Loader.class.getResourceAsStream(COREPATCHES_JAR), buildUrlArray(MODINFOS), Loader.class.getClassLoader());

                    System.out.println("Begin patching...");
                    GdxSdlNatives.setLoadingProgress(62, "正在应用 @SpirePatch 引擎补丁...");
                    MTSClassPool pool = new MTSClassPool(tmpPatchingLoader);

                    MODINFOS = Patcher.sideloadMods(tmpPatchingLoader, loader, pool, ALLMODINFOS, MODINFOS);

                    System.out.printf("Patching enums...");
                    Patcher.patchEnums(tmpPatchingLoader, pool, corePatchesURL);
                    Patcher.patchEnums(tmpPatchingLoader, pool, MODINFOS);
                    System.out.println("Done.");

                    GdxSdlNatives.setLoadingProgress(70, "正在注入模组代码补丁...");
                    Patcher.injectPatches(tmpPatchingLoader, pool, Patcher.findPatches(new URL[]{corePatchesURL}));
                    Patcher.injectPatches(tmpPatchingLoader, pool, Patcher.findPatches(MODINFOS));

                    Patcher.patchOverrides(tmpPatchingLoader, pool, MODINFOS);
                    IosDesktopCompatPatches.apply(pool);
                    Patcher.finalizePatches(tmpPatchingLoader);

                    ClassPath cp = Patcher.compilePatches(loader, pool);
                    tmpPatchingLoader.close();

                    pool.resetClassLoader(loader);
                    pool.insertClassPath(cp);
                    POOL = pool;
                    POOL.childFirstLookup = true;

                    if (deltaCacheJar != null && !Patcher.lastCompiledBytecode.isEmpty()) {
                        writeDeltaCacheFile(deltaCacheJar, Patcher.lastCompiledBytecode);
                    }
                }

                // Bust enums
                System.out.printf("Busting enums...");
                Patcher.bustEnums(loader, corePatchesURL);
                Patcher.bustEnums(loader, MODINFOS);
                System.out.println("Done.");
                System.out.println();

                if (Loader.PACKAGE) {
                    System.out.println("Creating prepackaged JAR...");
                    PackageJar.packageJar((MTSClassPool) POOL, "desktop-1.0-modded.jar");
                    System.out.println("Done.");
                    return;
                }
                if (Loader.OUT_JAR) {
                    System.out.printf("Dumping JAR...");
                    OutJar.dumpJar((MTSClassPool) POOL, STS_PATCHED_JAR);
                    System.out.println("Done.");
                    return;
                }

                boolean hasUserMods = false;
                for (ModInfo mi : MODINFOS) {
                    if (!"sts1ioscompat".equals(mi.ID)) { hasUserMods = true; break; }
                }
                Class<?> Settings = loader.loadClass("com.megacrit.cardcrawl.core.Settings");
                Thread.currentThread().setContextClassLoader(loader);
                Field isModded = Settings.getDeclaredField("isModded");
                isModded.set(null, hasUserMods);
                Field isDev = Settings.getDeclaredField("isDev");
                isDev.set(null, false);

                Class<?> CardCrawlGame = loader.loadClass("com.megacrit.cardcrawl.core.CardCrawlGame");
                Field VERSION_NUM = CardCrawlGame.getDeclaredField("VERSION_NUM");
                String oldVersion = (String) VERSION_NUM.get(null);
                VERSION_NUM.set(null, oldVersion + " [ModTheSpire " + MTS_VERSION + "]");

                System.out.println("Initializing mods...");
                GdxSdlNatives.setLoadingProgress(85, "正在初始化模组入口 (@SpireInitializer)...");
                Patcher.initializeMods(loader, MODINFOS);
                System.out.println("Done.");
                System.out.println();
            }

            if ("true".equalsIgnoreCase(System.getProperty("sts1.mts.dry_run"))) {
                if ("true".equalsIgnoreCase(System.getProperty("sts1.mts.dry_run_verify_compat"))) {
                    Class<?> utilsCls = loader.loadClass("com.codedisaster.steamworks.SteamUtils");
                    Class<?> cbIf = loader.loadClass("com.codedisaster.steamworks.SteamUtilsCallback");
                    Object proxyCb = java.lang.reflect.Proxy.newProxyInstance(
                            loader, new Class<?>[]{cbIf}, (p, m, a) -> null);
                    Object utils = utilsCls.getConstructor(cbIf).newInstance(proxyCb);
                    Boolean ov = (Boolean) utilsCls.getMethod("isOverlayEnabled").invoke(utils);
                    if (Boolean.TRUE.equals(ov)) throw new AssertionError("Expected false Steam overlay");
                    utilsCls.getMethod("dispose").invoke(utils);

                    Class<?> dcmCls = loader.loadClass("com.badlogic.gdx.controllers.desktop.DesktopControllerManager");
                    Object dcm = dcmCls.getConstructor().newInstance();
                    Object arr = dcmCls.getMethod("getControllers").invoke(dcm);
                    if (arr == null) throw new AssertionError("DesktopControllerManager.getControllers() returned null");
                    System.out.println("[MTS-iOS] Verified SteamUtils & DesktopControllerManager bytecode shims.");
                }
                System.out.println("[MTS-iOS] Dry-run complete before DesktopLauncher.");
                return;
            }
            System.out.println("Starting game...");
            GdxSdlNatives.setLoadingProgress(90, "正在启动杀戮尖塔...");
            Class<?> cls = loader.loadClass("com.megacrit.cardcrawl.desktop.DesktopLauncher");
            Method method = cls.getDeclaredMethod("main", String[].class);
            method.invoke(null, (Object) ARGS);
        } catch (MissingDependencyException | DuplicateModIDException | MissingModIDException e) {
            System.err.println("ERROR: " + e.getMessage());
            GdxSdlNatives.showFatalError("模组依赖校验失败", e.getMessage());
        } catch (Throwable e) {
            e.printStackTrace();
            String msg = e.toString();
            if (e.getCause() != null) {
                msg += "\nCaused by: " + e.getCause().toString();
            }
            if (GdxSdlNatives.areNativesAvailable()) {
                GdxSdlNatives.showFatalError("ModTheSpire 运行出错", msg);
            } else {
                throw new RuntimeException(msg, e);
            }
        }
    }

    private static File resolveDeltaCacheFile(ModInfo[] infos)
    {
        String cacheDirProp = System.getProperty("sts1.mts.cache_dir");
        if (cacheDirProp == null || cacheDirProp.isEmpty()) return null;
        File dir = new File(cacheDirProp);
        if (!dir.exists()) dir.mkdirs();
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update("mts-ios-delta-v2\n".getBytes(StandardCharsets.UTF_8));
            File desktop = new File(STS_JAR);
            md.update((desktop.getName() + ":" + desktop.length() + ":" + desktop.lastModified() + "\n").getBytes(StandardCharsets.UTF_8));
            for (ModInfo mi : infos) {
                File mf = new File(mi.jarURL.toURI());
                md.update((mi.ID + ":" + mf.getName() + ":" + mf.length() + ":" + mf.lastModified() + "\n").getBytes(StandardCharsets.UTF_8));
            }
            byte[] digest = md.digest();
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 12 && i < digest.length; i++) {
                hex.append(Character.forDigit((digest[i] >> 4) & 0xF, 16)).append(Character.forDigit(digest[i] & 0xF, 16));
            }
            return new File(dir, "patched-delta-" + hex + ".jar");
        } catch (Exception e) {
            return null;
        }
    }

    private static void writeDeltaCacheFile(File target, Map<String, byte[]> compiled)
    {
        File tmp = new File(target.getParentFile(), target.getName() + ".tmp." + System.nanoTime());
        try (JarOutputStream jos = new JarOutputStream(new FileOutputStream(tmp))) {
            for (Map.Entry<String, byte[]> e : compiled.entrySet()) {
                String path = e.getKey().replace('.', '/') + ".class";
                jos.putNextEntry(new JarEntry(path));
                jos.write(e.getValue());
                jos.closeEntry();
            }
        } catch (IOException ex) {
            tmp.delete();
            return;
        }
        if (target.exists()) target.delete();
        tmp.renameTo(target);
    }

    static void loadMTSVersion()
    {
        loadMTSVersion(null);
    }

    static void loadMTSVersion(String suffix)
    {
        try {
            Properties properties = new Properties();
            InputStream propIn = Loader.class.getResourceAsStream("/META-INF/version.prop");
            if (propIn != null) {
                properties.load(propIn);
            }
            String version = properties.getProperty("version", "3.30.3");
            if (version == null || version.trim().isEmpty() || version.contains("${")) {
                version = "3.30.3";
            }
            if (suffix != null) {
                version += "+" + suffix;
            }
            MTS_VERSION = ModInfo.safeVersion(version);
        } catch (IOException e) {
            e.printStackTrace();
            System.exit(-1);
        }

    }

    public static void setGameVersion(String versionString)
    {
        if (versionString.startsWith("(") && versionString.endsWith(")")) {
            versionString = versionString.substring(1, versionString.length()-1);
        }
        STS_VERSION = versionString;
    }

    private static void findGameVersion()
    {
        try {
            URLClassLoader tmpLoader = new URLClassLoader(new URL[]{new File(STS_JAR).toURI().toURL()});
            // Read CardCrawlGame.VERSION_NUM
            InputStream in = tmpLoader.getResourceAsStream("com/megacrit/cardcrawl/core/CardCrawlGame.class");
            ClassReader classReader = new ClassReader(in);

            classReader.accept(new GameVersionFinder(), 0);

            // Read Settings.isBeta
            InputStream in2 = tmpLoader.getResourceAsStream("com/megacrit/cardcrawl/core/Settings.class");
            ClassReader classReader2 = new ClassReader(in2);

            classReader2.accept(new GameBetaFinder(), 0);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static URL unpackResourceJarToUrl(String name)
    {
        try {
            Path tmpDir = Paths.get(System.getProperty("java.io.tmpdir"), "ModTheSpire");
            File f = tmpDir.toFile();
            if (!f.exists()) f.mkdirs();
            String filename = Paths.get(name).getFileName().toString();
            File out = tmpDir.resolve(filename).toFile();
            try (InputStream input = Loader.class.getResourceAsStream(name);
                 OutputStream output = new FileOutputStream(out)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = input.read(buf)) > 0) output.write(buf, 0, n);
            }
            return out.toURI().toURL();
        } catch (Exception e) {
            return Loader.class.getResource(name);
        }
    }

    private static void unpackJar(String name)
    {
        try {
            Path tmpDir = Paths.get(System.getProperty("java.io.tmpdir"), "ModTheSpire");
            {
                File f = tmpDir.toFile();
                if (!f.exists()) {
                    f.mkdirs();
                }
            }

            String filename = Paths.get(name).getFileName().toString();
            Path tmpFile = tmpDir.resolve(filename);

            InputStream input = Loader.class.getResourceAsStream(name);
            OutputStream output = new FileOutputStream(tmpFile.toFile());

            byte[] buf = new byte[8192];
            int length;
            while ((length = input.read(buf)) > 0) {
                output.write(buf, 0, length);
            }

            output.close();
            input.close();

            extraJars.add(tmpFile.toUri().toURL());
        } catch (Exception e) {
            System.out.println("Failed to unpack " + name);
            e.printStackTrace();
        }
    }

    // buildUrlArray - builds the URL array to pass to the ClassLoader
    private static URL[] buildUrlArray(ModInfo[] modInfos) throws MalformedURLException
    {
        List<URL> urls = new ArrayList<>(modInfos.length + 1);

        // Kotlin + maybe Lwjgl3
        urls.addAll(extraJars);

        // Mods
        for (ModInfo modInfo : modInfos) {
            urls.add(modInfo.jarURL);
        }

        // Slay the Spire
        urls.add(new File(STS_JAR).toURI().toURL());

        return urls.toArray(new URL[0]);
    }

    private static ModInfo[] buildInfoArray(File[] modJars, List<String> modIds) throws MissingModIDException
    {
        ModInfo[] infos;
        if (modIds != null) {
            // if using --mods
            Map<String, ModInfo> infoMap = new HashMap<>();
            for (File modJar : modJars) {
                ModInfo info = ModInfo.ReadModInfo(modJar);
                if (info != null && info.ID != null && !info.ID.isEmpty()) {
                    infoMap.put(info.ID, info);
                }
            }

            infos = new ModInfo[modIds.size()];
            for (int i = 0; i < modIds.size(); ++i) {
                ModInfo info = infoMap.get(modIds.get(i));
                if (info == null) {
                    throw new MissingModIDException(modIds.get(i));
                }
                infos[i] = info;
            }
        } else {
            // Normal
            infos = new ModInfo[modJars.length];
            for (int i = 0; i < modJars.length; ++i) {
                infos[i] = ModInfo.ReadModInfo(modJars[i]);
            }
        }
        return infos;
    }

    // getAllModFiles - returns all JAR files under mods/ including workshop mounted subfolders
    private static File[] getAllModFiles(String directory)
    {
        File root = new File(directory);
        if (!root.exists() || !root.isDirectory()) {
            return new File[0];
        }
        List<File> found = new ArrayList<>();
        collectModJars(root, 0, found);
        return found.toArray(new File[0]);
    }

    private static void collectModJars(File dir, int depth, List<File> out)
    {
        if (dir == null || !dir.isDirectory() || depth > 3) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File c : children) {
            String n = c.getName();
            if (n.startsWith(".") || "__MACOSX".equals(n)) continue;
            if (c.isDirectory()) {
                collectModJars(c, depth + 1, out);
            } else if (n.toLowerCase(Locale.ROOT).endsWith(".jar")) {
                String low = n.toLowerCase(Locale.ROOT);
                if (!"desktop-1.0.jar".equals(low) && !"modthespire.jar".equals(low)) {
                    out.add(c);
                }
            }
        }
    }

    private static ModInfo[] getAllMods(List<SteamSearch.WorkshopInfo> workshopInfos)
    {
        List<ModInfo> modInfos = new ArrayList<>();

        // Beta version of mods
        if (STS_BETA) {
            for (File f : getAllModFiles(MOD_DIR + BETA_SUBDIR)) {
                ModInfo info = ModInfo.ReadModInfo(f);
                if (info != null) {
                    if (modInfos.stream().noneMatch(i -> i.ID == null || i.ID.equals(info.ID))) {
                        modInfos.add(info);
                    }
                }
            }
        }
        // "mods/" directory
        for (File f : getAllModFiles(MOD_DIR)) {
            ModInfo info = ModInfo.ReadModInfo(f);
            if (info != null) {
                if (modInfos.stream().noneMatch(i -> i.ID == null || i.ID.equals(info.ID))) {
                    modInfos.add(info);
                }
            }
        }

        BiConsumer<File, Boolean> lambda = (f, beta) -> {
            ModInfo info = ModInfo.ReadModInfo(f);
            if (info != null) {
                // Disable the update json url for workshop content
                info.UpdateJSON = null;
                info.isWorkshop = true;

                // If the workshop item is a newer version, use it instead of the local mod
                boolean doAdd = true;
                Iterator<ModInfo> it = modInfos.iterator();
                while (it.hasNext()) {
                    ModInfo modInfo = it.next();
                    if (modInfo.ID != null && modInfo.ID.equals(info.ID)) {
                        if (modInfo.ModVersion == null || info.ModVersion == null) {
                            doAdd = false;
                            break;
                        }
                        if (info.ModVersion.isGreaterThan(modInfo.ModVersion)) {
                            it.remove();
                        } else {
                            doAdd = false;
                            break;
                        }
                    }
                }
                if (doAdd) {
                    modInfos.add(info);
                }
            }
        };
        // Workshop content
        for (SteamSearch.WorkshopInfo workshopInfo : workshopInfos) {
            // Normal
            for (File f : getAllModFiles(workshopInfo.getInstallPath())) {
                lambda.accept(f, false);
            }
            // Beta
            if (STS_BETA) {
                for (File f : getAllModFiles(Paths.get(workshopInfo.getInstallPath(), BETA_SUBDIR).toString())) {
                    lambda.accept(f, true);
                }
            }
        }

        modInfos.sort(Comparator.comparing(m -> m.Name));

        return modInfos.toArray(new ModInfo[0]);
    }

    public static void printMTSInfo(PrintStream out)
    {
        out.println("Version Info:");
        out.printf(" - Java version (%s)\n", System.getProperty("java.version"));
        out.printf(" - Slay the Spire (%s)", STS_VERSION);
        if (STS_BETA) {
            out.printf(" BETA");
        }
        out.printf("\n");
        out.printf(" - ModTheSpire (%s)\n", MTS_VERSION);
        out.printf("Mod list:\n");
        for (ModInfo info : MODINFOS) {
            out.printf(" - %s", info.getIDName());
            if (info.ModVersion != null) {
                out.printf(" (%s)", info.ModVersion);
            }
            out.println();
        }
        out.println();
    }

    private static void checkDependencies(ModInfo[] modinfos) throws MissingDependencyException, DuplicateModIDException
    {
        Map<String, ModInfo> dependencyMap = new HashMap<>();
        for (final ModInfo info : modinfos) {
            if (info.ID != null) {
                if (!dependencyMap.containsKey(info.ID)) {
                    dependencyMap.put(info.ID, info);
                } else {
                    throw new DuplicateModIDException(dependencyMap.get(info.ID), info);
                }
            }
        }

        for (final ModInfo info : modinfos) {
            for (String dependency : info.Dependencies) {
                boolean has = false;
                for (final ModInfo dependinfo : modinfos) {
                    if (dependinfo.ID != null && dependinfo.ID.equals(dependency)) {
                        has = true;
                        break;
                    }
                }
                if (!has) {
                    throw new MissingDependencyException(info, dependency);
                }
            }
        }
    }

    private static int findDependencyIndex(ModInfo[] modInfos, String dependencyID)
    {
        for (int i=0; i<modInfos.length; ++i) {
            if (modInfos[i] != null && modInfos[i].ID != null) {
                if (modInfos[i].ID.equals(dependencyID)) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static ModInfo[] orderDependencies(ModInfo[] modInfos) throws CyclicDependencyException
    {
        GraphTS<ModInfo> g = new GraphTS<>();

        for (final ModInfo info : modInfos) {
            g.addVertex(info);
        }

        for (int i=0; i<modInfos.length; ++i) {
            for (String dependency : modInfos[i].Dependencies) {
                g.addEdge(findDependencyIndex(modInfos, dependency), i);
            }
            for (String optionalDependency : modInfos[i].OptionalDependencies) {
                int idx = findDependencyIndex(modInfos, optionalDependency);
                if (idx != -1) {
                    g.addEdge(idx, i);
                }
            }
        }

        g.tsortStable();

        return g.sortedArray.toArray(new ModInfo[g.sortedArray.size()]);
    }

    private static void checkFileInfo(File file)
    {
        System.out.printf(file.getName() + ": ");
        System.out.println(file.exists() ? "Exists" : "Does not exist");

        if (file.exists()) {
            System.out.printf("Type: ");
            if (file.isFile()) {
                System.out.println("File");
            } else if (file.isDirectory()) {
                System.out.println("Directory");
                System.out.println("Contents:");
                for (File subfile : Objects.requireNonNull(file.listFiles())) {
                    System.out.println("  " + subfile.getName());
                }
            } else {
                System.out.println("Unknown");
            }
        }
    }

    private static void convertOldWorkshopInfoFiles(List<SteamSearch.WorkshopInfo> workshopInfos)
    {
        if (workshopInfos.isEmpty()) {
            // don't attempt conversion if steam isn't on
            return;
        }

        try {
            String pathUpdated = SpireConfig.makeFilePath(null, "WorkshopUpdated", "json");
            String pathLocations = SpireConfig.makeFilePath(null, "WorkshopLocations", "json");
            Files.deleteIfExists(Paths.get(pathUpdated));
            Files.deleteIfExists(Paths.get(pathLocations));

            Gson gson = new GsonBuilder().setPrettyPrinting().create();
            String data = gson.toJson(workshopInfos);
            Files.write(Paths.get(SpireConfig.makeFilePath(null, "WorkshopInfo", "json")), data.getBytes());
        } catch (IOException e) {
            // TODO
            e.printStackTrace();
        }
    }
}
