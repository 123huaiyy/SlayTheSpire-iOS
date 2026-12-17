package io.sts1ios.boot;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.sts1ios.autocompact.ModCompatRewriter;
import io.sts1ios.autocompact.ModControlStore;
import io.sts1ios.autocompact.ModCrashSentinel;
import io.sts1ios.gdx.GdxSdlNatives;
import java.io.File;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Primary Java entrypoint launched by native/main_bridge.m via JNI_CreateJavaVM.
 * Coordinates Crash Sentinel recovery, mod discovery, ASM/shader AutoCompat caching,
 * ModTheSpire invocation (--skip-launcher), and bundled StS1RuntimeCompat activation.
 */
public final class StS1BootMain {
    public static final String PROP_OVERRIDE_JARS = "sts1.mts.override_jars";
    public static final String PROP_COMPAT_REPORT_FILE = "sts1.mts.compat_report";

    private static volatile ModCrashSentinel activeSentinel;

    public static void markGameHealthy() {
        ModCrashSentinel s = activeSentinel;
        if (s != null) {
            s.commitHealthy();
            GdxSdlNatives.log("Crash Sentinel committed healthy startup.");
        }
    }

    public static void markSentinelPhase(String modId, String phase) {
        ModCrashSentinel s = activeSentinel;
        if (s != null) {
            s.markPhase(modId, phase);
        }
    }

    private static final class DiscoveredJar {
        String id;
        String name;
        String version = "";
        String minGameVersion = "";
        boolean isWorkshop;
        File rawFile;
        File effectiveFile;
    }

    public static void main(String[] args) throws Throwable {
        GdxSdlNatives.setLoadingProgress(35, "正在检查模组安全哨兵与自动兼容...");

        File docsDir = ModControlStore.resolveDocumentsDir();
        File modsDir = new File(System.getProperty("sts1.ios.mods", new File(docsDir, "mods").getAbsolutePath()));
        if (!modsDir.exists()) modsDir.mkdirs();

        String desktopJarPath = System.getProperty("sts1.ios.desktop_jar",
            new File(System.getProperty("sts1.ios.bundle", "."), "desktop-1.0.jar").getAbsolutePath());
        String compatJarPath = System.getProperty("sts1.ios.compat_mod",
            new File(System.getProperty("sts1.ios.bundle", "."), "sts1-runtime-compat.jar").getAbsolutePath());

        ModControlStore store = new ModControlStore(docsDir);
        ModCrashSentinel sentinel = new ModCrashSentinel(docsDir, store);
        activeSentinel = sentinel;

        String recovered = sentinel.recoverPreviousCrashIfAny();
        if (recovered != null) {
            GdxSdlNatives.log("Crash Sentinel quarantined suspect mod: " + recovered);
        }

        ModControlStore.ModControlJSON control = store.loadControl();
        ModControlStore.ModCompatReportJSON report = new ModControlStore.ModCompatReportJSON();

        List<DiscoveredJar> discovered = scanModJars(modsDir);
        ModCompatRewriter rewriter = new ModCompatRewriter(docsDir);

        List<File> activeModJars = new ArrayList<>();
        List<String> activeModIds = new ArrayList<>();

        // Always bundle our StS1 iOS Runtime Compat mod (Tap-to-Lift cards, CJK lag fix, Duo fullscreen, SaveRescue)
        File compatJarFile = new File(compatJarPath);
        if (compatJarFile.isFile()) {
            activeModJars.add(compatJarFile);
            activeModIds.add("sts1ioscompat");
        }

        int idx = 0;
        int total = Math.max(discovered.size(), 1);
        for (DiscoveredJar jar : discovered) {
            idx++;
            int pct = 35 + (int) Math.round((idx * 15.0) / total);
            GdxSdlNatives.setLoadingProgress(pct, "正在体检模组 (" + idx + "/" + discovered.size() + "): " + jar.name);

            ModControlStore.ModCompatEntryJSON diag = new ModControlStore.ModCompatEntryJSON();
            diag.id = jar.id;
            diag.name = jar.name;
            diag.version = jar.version;
            diag.minGameVersion = jar.minGameVersion;
            diag.source = jar.isWorkshop ? "workshop" : "local";
            diag.path = jar.rawFile.getAbsolutePath();

            if (!control.workshopEnabled && jar.isWorkshop) {
                diag.status = "disabled";
                diag.summary = "创意工坊挂载已关闭";
                report.mods.put(jar.id, diag);
                continue;
            }
            if (store.isModDisabledOrQuarantined(control, jar.id)) {
                boolean isQ = control.quarantined != null && control.quarantined.containsKey(jar.id);
                diag.status = isQ ? "quarantined" : "disabled";
                diag.summary = isQ ? control.quarantined.get(jar.id).reason : "已在模组管理中关闭";
                report.mods.put(jar.id, diag);
                continue;
            }

            if (control.autoCompatEnabled) {
                try {
                    ModCompatRewriter.RewriteResult rw = rewriter.prepareModJar(jar.rawFile, jar.id);
                    jar.effectiveFile = rw.outputJar;
                    diag.rewrites = rw.totalClassRewrites + rw.totalShaderRewrites;
                    diag.actions.addAll(rw.actions);
                    diag.warnings.addAll(rw.warnings);
                    diag.status = diag.rewrites > 0 ? "adapted" : "loaded";
                    diag.summary = diag.rewrites > 0
                        ? ("已自动应用 " + diag.rewrites + " 项 iOS 兼容适配")
                        : (rw.cacheHit ? "已加载（命中兼容缓存）" : "兼容检测通过");
                } catch (Throwable t) {
                    jar.effectiveFile = jar.rawFile;
                    diag.status = "warning";
                    diag.warnings.add("自动重写跳过: " + t.getMessage());
                    diag.summary = "按原包加载";
                }
            } else {
                jar.effectiveFile = jar.rawFile;
                diag.status = "loaded";
                diag.summary = "AutoCompat 已关闭，按原包加载";
            }

            report.mods.put(jar.id, diag);
            activeModJars.add(jar.effectiveFile);
            activeModIds.add(jar.id);
        }

        store.saveReport(report);

        // Configure ModTheSpire overrides for headless iOS environment
        System.setProperty("sts1.mts.desktop_jar", desktopJarPath);
        System.setProperty("sts1.mts.mods_dir", modsDir.getAbsolutePath());
        System.setProperty("sts1.mts.cache_dir", new File(docsDir, "mods/.sts1compat_cache/mts_cache").getAbsolutePath());
        System.setProperty("sts1.mts.tolerant_patches", String.valueOf(control.autoCompatEnabled));
        File overrideListFile = new File(docsDir, "mods/.sts1compat_cache/active_jars.txt");
        StringBuilder sb = new StringBuilder();
        for (File f : activeModJars) {
            sb.append(f.getAbsolutePath()).append('\n');
        }
        ModControlStore.writeAtomic(overrideListFile, sb.toString());
        System.setProperty(PROP_OVERRIDE_JARS, overrideListFile.getAbsolutePath());

        // Prioritize sts1ioscompat first if present, keep others in stable topological/name order
        StringBuilder modsCsv = new StringBuilder();
        for (int i = 0; i < activeModIds.size(); i++) {
            if (i > 0) modsCsv.append(',');
            modsCsv.append(activeModIds.get(i));
        }

        sentinel.markPhase(activeModIds.size() > 1 ? activeModIds.get(activeModIds.size() - 1) : "", "modthespire_boot");
        GdxSdlNatives.setLoadingProgress(55, "正在通过 ModTheSpire 加载引擎...");
        GdxSdlNatives.log("Launching ModTheSpire with mods=[" + modsCsv + "] desktopJar=" + desktopJarPath);

        try {
            Class<?> loaderCls = Class.forName("com.evacipated.cardcrawl.modthespire.Loader");
            Method mainMid = loaderCls.getMethod("main", String[].class);
            String[] mtsArgs = new String[]{"--skip-launcher", "--mods", modsCsv.toString()};
            mainMid.invoke(null, (Object) mtsArgs);
        } catch (Throwable t) {
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            cause.printStackTrace();
            GdxSdlNatives.showFatalError("ModTheSpire 启动失败", formatThrowableChain(cause));
            throw cause;
        }
    }

    private static String formatThrowableChain(Throwable t) {
        StringBuilder sb = new StringBuilder();
        Throwable cur = t;
        int depth = 0;
        while (cur != null && depth < 5) {
            if (depth > 0) sb.append("\nCaused by: ");
            sb.append(cur.toString());
            cur = cur.getCause();
            depth++;
        }
        return sb.toString();
    }

    private static List<DiscoveredJar> scanModJars(File modsDir) {
        Map<String, DiscoveredJar> byId = new LinkedHashMap<>();
        scanWalk(modsDir, 0, false, byId);
        List<DiscoveredJar> list = new ArrayList<>(byId.values());
        list.sort((a, b) -> {
            // Put BaseMod & StSLib early cleanly
            int pa = priorityRank(a.id);
            int pb = priorityRank(b.id);
            if (pa != pb) return Integer.compare(pa, pb);
            return a.name.compareToIgnoreCase(b.name);
        });
        return list;
    }

    private static int priorityRank(String id) {
        if ("basemod".equalsIgnoreCase(id)) return 0;
        if ("stslib".equalsIgnoreCase(id)) return 1;
        return 2;
    }

    private static void scanWalk(File dir, int depth, boolean workshop, Map<String, DiscoveredJar> out) {
        if (dir == null || !dir.isDirectory() || depth > 3) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        boolean dirIsWs = workshop || dir.getName().startsWith("steam-workshop-");
        for (File f : files) {
            String name = f.getName();
            if (name.startsWith(".") || "__MACOSX".equals(name)) continue;
            if (f.isDirectory()) {
                scanWalk(f, depth + 1, dirIsWs, out);
            } else if (name.toLowerCase(Locale.ROOT).endsWith(".jar")) {
                String low = name.toLowerCase(Locale.ROOT);
                if ("desktop-1.0.jar".equals(low) || "modthespire.jar".equals(low)
                    || "mts-launcher.jar".equals(low) || "sts1-runtime-compat.jar".equals(low)) {
                    continue;
                }
                DiscoveredJar d = readJarMetadata(f, dirIsWs);
                if (d != null && d.id != null && !d.id.isEmpty()) {
                    out.putIfAbsent(d.id.toLowerCase(Locale.ROOT), d);
                }
            }
        }
    }

    private static DiscoveredJar readJarMetadata(File jarFile, boolean isWorkshop) {
        DiscoveredJar info = new DiscoveredJar();
        info.rawFile = jarFile;
        info.effectiveFile = jarFile;
        info.isWorkshop = isWorkshop;
        String stem = jarFile.getName();
        if (stem.toLowerCase(Locale.ROOT).endsWith(".jar")) {
            stem = stem.substring(0, stem.length() - 4);
        }
        info.id = stem;
        info.name = stem;

        try (JarFile jf = new JarFile(jarFile)) {
            JarEntry je = jf.getJarEntry("ModTheSpire.json");
            if (je == null) {
                je = Collections.list(jf.entries()).stream()
                    .filter(e -> "modthespire.json".equalsIgnoreCase(e.getName()))
                    .findFirst().orElse(null);
            }
            if (je != null) {
                try (InputStreamReader r = new InputStreamReader(jf.getInputStream(je), StandardCharsets.UTF_8)) {
                    JsonElement el = JsonParser.parseReader(r);
                    if (el != null && el.isJsonObject()) {
                        JsonObject obj = el.getAsJsonObject();
                        if (obj.has("modid") && !obj.get("modid").isJsonNull()) info.id = obj.get("modid").getAsString();
                        if (obj.has("name") && !obj.get("name").isJsonNull()) info.name = obj.get("name").getAsString();
                        if (obj.has("version") && !obj.get("version").isJsonNull()) info.version = obj.get("version").getAsString();
                        if (obj.has("sts_version") && !obj.get("sts_version").isJsonNull()) info.minGameVersion = obj.get("sts_version").getAsString();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return info;
    }
}
