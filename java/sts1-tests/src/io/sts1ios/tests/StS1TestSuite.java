package io.sts1ios.tests;

import com.evacipated.cardcrawl.modthespire.MTSClassLoader;
import com.evacipated.cardcrawl.modthespire.ModInfo;
import com.evacipated.cardcrawl.modthespire.MTSClassPool;
import com.evacipated.cardcrawl.modthespire.ReflectionHelper;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.characters.AbstractPlayer;
import com.megacrit.cardcrawl.core.DisplayConfig;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.screens.DisplayOption;
import io.sts1ios.autocompact.ModCompatRewriter;
import io.sts1ios.autocompact.ModControlStore;
import io.sts1ios.autocompact.ModCrashSentinel;
import io.sts1ios.boot.StS1SystemClassLoader;
import io.sts1ios.compat.DisplayFullscreenPatches;
import io.sts1ios.compat.SaveRescueAndMemoryPatches;
import io.sts1ios.compat.StS1CompatMod;
import io.sts1ios.compat.TouchCardPlayPatches;
import io.sts1ios.gdx.FragmentShaderCompat;
import io.sts1ios.gdx.GdxSdlFiles;
import javassist.ClassPool;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import java.util.zip.ZipEntry;

/**
 * Automated JVM verification suite for SlayTheSpire-iOS Java/ModTheSpire/AutoCompat/Compat layers.
 * Runs cleanly on CI without desktop-1.0.jar, plus performs extended real-JAR checks if
 * -Dsts1.test.desktop_jar=<path> is supplied locally.
 */
public final class StS1TestSuite {
    private static int passed = 0;

    public static void main(String[] args) throws Throwable {
        System.out.println("=== SlayTheSpire-iOS Java Verification Suite ===");
        testFragmentShaderCompat();
        testGdxFilePathNormalization();
        testTouchAndDisplayCompat();
        testSaveRescueBackup();
        testCrashSentinelCycle();
        testAutoCompatRewriterAndCache();
        testSystemClassLoaderAndModInfo();
        testDesktopJarShadersAndMtsScanIfPresent();
        System.out.println("=== ALL TESTS PASSED (" + passed + " suites) ===");
    }

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Test assertion failed: " + msg);
        }
    }

    private static void pass(String name) {
        passed++;
        System.out.println("[PASS] " + name);
    }

    private static void testFragmentShaderCompat() {
        String desktopFrag = "#version 120\n"
                + "varying vec2 v_texCoords;\n"
                + "uniform sampler2D u_texture;\n"
                + "void main() {\n"
                + "    vec4 c = texture2D(u_texture, v_texCoords);\n"
                + "    gl_FragColor = c * 1.0f;\n"
                + "}\n";
        String out = FragmentShaderCompat.normalizeFragmentShader(desktopFrag);
        check(!out.contains("#version 120"), "Desktop #version 120 should be replaced: " + out);
        check(out.contains("precision mediump float;") || out.contains("precision highp float;"),
                "Fragment shader should have precision float: " + out);
        check(!out.contains("1.0f"), "Java float suffix 1.0f should be stripped: " + out);

        String vert330 = "#version 330 core\n"
                + "layout(location = 0) in vec4 a_position;\n"
                + "out vec2 v_tc;\n"
                + "void main() { gl_Position = a_position; }\n";
        String vout = FragmentShaderCompat.normalizeVertexShader(vert330);
        check(!vout.contains("#version 330"), "Desktop #version 330 should be stripped: " + vout);
        check(!vout.contains("layout("), "layout qualifier should be converted: " + vout);
        check(vout.contains("attribute") || vout.contains("#version 300 es"),
                "Vertex shader should target ES 1.00 or ES 3.00: " + vout);

        pass("FragmentShaderCompat desktop GLSL -> OpenGL ES translation");
    }

    private static void testGdxFilePathNormalization() throws Exception {
        check("images/ui/btn.png".equals(GdxSdlFiles.normalizePath("images\\ui\\\\btn.png")),
                "Backslashes and duplicate slashes must normalize");
        check("assets/test.json".equals(GdxSdlFiles.normalizePath("./assets/foo/../test.json")),
                "Relative dot segments should resolve");

        File tmpRoot = Files.createTempDirectory("sts1-fs-test").toFile();
        try {
            System.setProperty("sts1.ios.documents", tmpRoot.getAbsolutePath());
            File nested = new File(tmpRoot, "localization/zhs");
            nested.mkdirs();
            File f = new File(nested, "Cards.json");
            Files.write(f.toPath(), "{}".getBytes(StandardCharsets.UTF_8));

            GdxSdlFiles files = new GdxSdlFiles();
            check(files.local("localization\\ZHS\\cards.json").exists(),
                    "Case-insensitive + backslash local lookup should find Cards.json");
        } finally {
            deleteRecursive(tmpRoot);
        }
        pass("GdxSdlFiles backslash & case-insensitive path resolution");
    }

    private static void testTouchAndDisplayCompat() {
        System.setProperty("sts1.touch.tap_to_lift", "true");
        System.setProperty("sts1.touch.card_lift_pct", "80");
        System.setProperty("sts1.touch.card_retap_action", "play");
        System.setProperty("sts1.touch.hide_enemy_intent", "true");
        StS1CompatMod.initialize();
        check(Settings.isTouchScreen, "Settings.isTouchScreen must mirror sts1.touch.tap_to_lift=true");

        float baseLift = TouchCardPlayPatches.computeLiftedTargetY(260f, 35, 1.0f);
        float highLift = TouchCardPlayPatches.computeLiftedTargetY(260f, 80, 1.0f);
        check(highLift > baseLift, "80% lift height (" + highLift + ") must exceed 35% lift height (" + baseLift + ")");
        check(TouchCardPlayPatches.RetapAction.fromProperty() == TouchCardPlayPatches.RetapAction.PLAY,
                "RetapAction PLAY should parse");

        AbstractPlayer player = new AbstractPlayer();
        player.isDraggingCard = true;
        check(TouchCardPlayPatches.shouldHideEnemyIntent(player),
                "Enemy intent tooltip should hide when dragging card");
        player.isDraggingCard = false;
        check(!TouchCardPlayPatches.shouldHideEnemyIntent(player),
                "Enemy intent tooltip should show when idle");

        // Responsive fullscreen math on iPad 4:3, iPhone 19.5:9, Duo
        DisplayConfig cfg = DisplayFullscreenPatches.createDisplayConfig(2556, 1179, 60);
        check(cfg != null && cfg.getWidth() == 2556 && cfg.getHeight() == 1179 && cfg.getMaxFPS() == 60,
                "DisplayFullscreenPatches.createDisplayConfig must construct private-ctor DisplayConfig via reflection");
        DisplayFullscreenPatches.applyResponsiveMetrics(2048, 1536, true);
        check(!Settings.isLetterbox && Settings.WIDTH == 2048 && Settings.HEIGHT == 1536,
                "iPad 4:3 should run fullscreen without letterboxing");
        DisplayFullscreenPatches.applyResponsiveMetrics(2556, 1179, true);
        check(!Settings.isLetterbox && Settings.WIDTH == 2556 && Settings.HEIGHT == 1179 && Settings.scale > 0.5f,
                "iPhone 19.5:9 wide screen should keep valid UI scale");
        ArrayList<DisplayOption> opts = DisplayFullscreenPatches.ensureLiveDisplayOptions(new ArrayList<>(), 2868, 1320);
        check(opts.size() == 1 && opts.get(0).width == 2868 && opts.get(0).height == 1320,
                "ensureLiveDisplayOptions must populate live iPhone resolution");

        // Restore defaults
        System.clearProperty("sts1.touch.card_retap_action");
        pass("TouchCardPlayPatches & DisplayFullscreenPatches");
    }

    private static void testSaveRescueBackup() throws Exception {
        File dir = Files.createTempDirectory("sts1-save-test").toFile();
        try {
            File saveFile = new File(dir, "IRONCLAD.autosave");
            byte[] payload = "{\"name\":\"Ironclad\",\"floor_num\":25}".getBytes(StandardCharsets.UTF_8);
            Files.write(saveFile.toPath(), payload);
            SaveRescueAndMemoryPatches.writeBackup(saveFile);

            // Simulate truncated/corrupted save from sudden jetsam terminate
            Files.write(saveFile.toPath(), new byte[0]);
            boolean rescued = SaveRescueAndMemoryPatches.rescueBackupIfCorrupt(saveFile);
            check(rescued, "Should rescue truncated save from .bak");
            byte[] restored = Files.readAllBytes(saveFile.toPath());
            check(new String(restored, StandardCharsets.UTF_8).contains("\"floor_num\":25"),
                    "Rescued save should match backup payload");
        } finally {
            deleteRecursive(dir);
        }
        pass("SaveRescueAndMemoryPatches .bak auto-recovery");
    }

    private static void testCrashSentinelCycle() throws Exception {
        File docs = Files.createTempDirectory("sts1-sentinel-test").toFile();
        try {
            ModControlStore store = new ModControlStore(docs);
            ModCrashSentinel s1 = new ModCrashSentinel(docs, store);
            check(s1.recoverPreviousCrashIfAny() == null, "Clean startup should not quarantine");

            // Simulate mod init crash
            s1.markPhase("broken_test_mod", "initialize");

            ModCrashSentinel s2 = new ModCrashSentinel(docs, store);
            String quarantined = s2.recoverPreviousCrashIfAny();
            check("broken_test_mod".equals(quarantined),
                    "Should auto-quarantine broken_test_mod, got " + quarantined);
            ModControlStore.ModControlJSON ctrl = store.loadControl();
            check(ctrl.quarantined.containsKey("broken_test_mod"),
                    "mods_control.json must persist quarantine record");

            // Healthy startup commit clears pending sentinel
            s2.markPhase("good_mod", "initialize");
            s2.commitHealthy();
            ModCrashSentinel s3 = new ModCrashSentinel(docs, store);
            check(s3.recoverPreviousCrashIfAny() == null,
                    "Committed healthy launch should not quarantine");
        } finally {
            deleteRecursive(docs);
        }
        pass("ModCrashSentinel crash quarantine & clean commit cycle");
    }

    private static void testAutoCompatRewriterAndCache() throws Exception {
        File docs = Files.createTempDirectory("sts1-autocompact-test").toFile();
        try {
            File inputJar = new File(docs, "FakeDesktopMod.jar");
            buildSampleModJar(inputJar);

            ModCompatRewriter rewriter = new ModCompatRewriter(docs);
            ModCompatRewriter.RewriteResult r1 = rewriter.prepareModJar(inputJar, "fakedesktopmod");
            check(!r1.cacheHit, "First rewrite must not be a cache hit");
            check(r1.totalClassRewrites > 0, "Should rewrite Swing/Desktop/Windows-backslash instructions");
            check(r1.totalShaderRewrites > 0, "Should rewrite desktop GLSL shader");
            check(r1.outputJar != null && r1.outputJar.isFile(), "Rewritten output JAR must exist");

            // Verify second call hits disk SHA-256 cache cleanly
            ModCompatRewriter.RewriteResult r2 = rewriter.prepareModJar(inputJar, "fakedesktopmod");
            check(r2.cacheHit, "Second call on identical JAR must hit disk cache");
            check(r1.outputJar.equals(r2.outputJar), "Cached JAR path must match");

            // Actually load and invoke the rewritten class! If Swing/Desktop wasn't neutralized, this would throw or popup.
            try (URLClassLoader ucl = new URLClassLoader(
                    new URL[]{r1.outputJar.toURI().toURL()}, StS1TestSuite.class.getClassLoader())) {
                Class<?> modCls = ucl.loadClass("fake.mod.DesktopOnlySample");
                Method m = modCls.getMethod("runSample");
                Object res = m.invoke(null);
                check("images/ui/panel.png".equals(res),
                        "Expected normalized resource path from rewritten class, got: " + res);
            }
        } finally {
            deleteRecursive(docs);
        }
        pass("ModCompatRewriter ASM bytecode + shader rewrite, SHA-256 cache & safe execution");
    }

    private static void buildSampleModJar(File outJar) throws Exception {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "fake/mod/DesktopOnlySample", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "runSample", "()Ljava/lang/String;", null, null);
        mv.visitCode();
        // Call JOptionPane.showMessageDialog(null, "hi")
        mv.visitInsn(Opcodes.ACONST_NULL);
        mv.visitLdcInsn("hi");
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "javax/swing/JOptionPane", "showMessageDialog",
                "(Ljava/lang/Object;Ljava/lang/Object;)V", false); // intentional or standard Component sig below
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "java/awt/Desktop", "isDesktopSupported", "()Z", false);
        mv.visitInsn(Opcodes.POP);
        mv.visitLdcInsn("images\\ui\\panel.png");
        mv.visitInsn(Opcodes.ARETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();

        // Also test exact Component signature of showMessageDialog
        ClassWriter cw2 = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        cw2.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "fake/mod/DesktopOnlySample", null, "java/lang/Object", null);
        MethodVisitor mv2 = cw2.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "runSample", "()Ljava/lang/String;", null, null);
        mv2.visitCode();
        mv2.visitInsn(Opcodes.ACONST_NULL);
        mv2.visitLdcInsn("hello ios");
        mv2.visitMethodInsn(Opcodes.INVOKESTATIC, "javax/swing/JOptionPane", "showMessageDialog",
                "(Ljava/awt/Component;Ljava/lang/Object;)V", false);
        mv2.visitMethodInsn(Opcodes.INVOKESTATIC, "java/awt/Desktop", "isDesktopSupported", "()Z", false);
        mv2.visitInsn(Opcodes.POP);
        mv2.visitLdcInsn("images\\ui\\panel.png");
        mv2.visitInsn(Opcodes.ARETURN);
        mv2.visitMaxs(0, 0);
        mv2.visitEnd();
        cw2.visitEnd();

        try (JarOutputStream jos = new JarOutputStream(new FileOutputStream(outJar))) {
            jos.putNextEntry(new ZipEntry("fake/mod/DesktopOnlySample.class"));
            jos.write(cw2.toByteArray());
            jos.closeEntry();

            jos.putNextEntry(new ZipEntry("shaders/test.frag"));
            jos.write("#version 120\nvarying vec2 v_uv;\nvoid main(){ gl_FragColor = vec4(1.0f); }\n"
                    .getBytes(StandardCharsets.UTF_8));
            jos.closeEntry();
        }
    }

    private static void testSystemClassLoaderAndModInfo() throws Exception {
        StS1SystemClassLoader cl = new StS1SystemClassLoader(StS1TestSuite.class.getClassLoader());
        File compatJar = new File("java/build/sts1-runtime-compat.jar");
        check(compatJar.isFile(), "sts1-runtime-compat.jar must exist in java/build/");
        cl.addURL(compatJar.toURI().toURL());

        ModInfo info = ModInfo.ReadModInfo(compatJar);
        check(info != null && "sts1ioscompat".equals(info.ID),
                "ModInfo.ReadModInfo must parse sts1-runtime-compat.jar ID=sts1ioscompat");

        try (InputStream coreIn = StS1TestSuite.class.getResourceAsStream("/corepatches.jar");
             MTSClassLoader mtsCl = new MTSClassLoader(coreIn, new URL[]{compatJar.toURI().toURL()}, cl)) {
            ClassPool cp = new MTSClassPool(mtsCl);
            check(cp.get("io.sts1ios.compat.StS1CompatMod") != null,
                    "MTSClassPool should resolve StS1CompatMod");
        }

        // Verify static final field mutation works on JDK 17+ via Unsafe-backed ReflectionHelper
        java.lang.reflect.Field f = SampleFinalHolder.class.getDeclaredField("FLAG");
        ReflectionHelper.setStaticFinalField(f, "MUTATED_OK");
        f.setAccessible(true);
        check("MUTATED_OK".equals(SampleFinalHolder.getFlag()) && "MUTATED_OK".equals(f.get(null)),
                "ReflectionHelper.setStaticFinalField must mutate static final field on JDK 17+");

        java.lang.reflect.Field fa = SampleFinalHolder.class.getDeclaredField("VALUES");
        ReflectionHelper.setStaticFinalField(fa, new String[]{"X", "Y"});
        check(SampleFinalHolder.VALUES.length == 2 && "Y".equals(SampleFinalHolder.VALUES[1]),
                "ReflectionHelper.setStaticFinalField must mutate static final array");
        pass("StS1SystemClassLoader, MTSClassLoader, ModInfo, MTSClassPool & Unsafe ReflectionHelper");
    }

    public static final class SampleFinalHolder {
        // Non-constant initializers prevent javac compile-time inlining
        private static final String FLAG = new StringBuilder("INITIAL").toString();
        public static final String[] VALUES = new String[]{"A"};
        public static String getFlag() { return FLAG; }
    }

    private static void testDesktopJarShadersAndMtsScanIfPresent() throws Exception {
        String jarPath = System.getProperty("sts1.test.desktop_jar", "");
        if (jarPath.isEmpty()) {
            System.out.println("[SKIP] Extended desktop-1.0.jar test skipped (pass -Dsts1.test.desktop_jar=...)");
            return;
        }
        File desktopJar = new File(jarPath);
        check(desktopJar.isFile(), "Missing desktop jar at " + jarPath);

        int shaderCount = 0;
        try (JarFile jf = new JarFile(desktopJar)) {
            Enumeration<JarEntry> en = jf.entries();
            byte[] buf = new byte[8192];
            while (en.hasMoreElements()) {
                JarEntry e = en.nextElement();
                String n = e.getName().toLowerCase();
                if (!e.isDirectory() && (n.endsWith(".frag") || n.endsWith(".fs") || n.endsWith(".vert") || n.endsWith(".vs"))) {
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    try (InputStream in = jf.getInputStream(e)) {
                        int k;
                        while ((k = in.read(buf)) > 0) baos.write(buf, 0, k);
                    }
                    String src = new String(baos.toByteArray(), StandardCharsets.UTF_8);
                    String out = (n.endsWith(".vert") || n.endsWith(".vs"))
                            ? FragmentShaderCompat.normalizeVertexShader(src)
                            : FragmentShaderCompat.normalizeFragmentShader(src);
                    check(out != null && !out.isEmpty(), "Empty shader output for " + n);
                    if (n.endsWith(".fs") || n.endsWith(".frag")) {
                        check(out.contains("precision mediump float;") || out.contains("precision highp float;"),
                                "GLES fragment shader must declare float precision: " + n);
                    }
                    shaderCount++;
                }
            }
        }
        check(shaderCount > 0, "Expected real shaders in desktop-1.0.jar");
        pass("Verified all " + shaderCount + " real V2.3.3 desktop-1.0.jar shaders via FragmentShaderCompat");

        int auditedClasses = BytecodeVisibilityVerifier.verifyAgainstDesktopJar(desktopJar);
        check(auditedClasses > 20, "Expected bytecode audit to scan built iOS/MTS/compat classes");
        pass("Verified ASM member visibility across all " + auditedClasses + " built classes vs real desktop-1.0.jar");

        // Verify LiveDisplayConfigPatch / DisplayFullscreenPatches against REAL DisplayConfig inside desktop-1.0.jar
        try (URLClassLoader realGameCl = new URLClassLoader(new URL[]{
                new File("java/build/gdx-ios-sdl2.jar").toURI().toURL(),
                new File("java/build/modthespire.jar").toURI().toURL(),
                new File("java/build/sts1-runtime-compat.jar").toURI().toURL(),
                desktopJar.toURI().toURL()
        }, StS1TestSuite.class.getClassLoader().getParent())) {
            Class<?> patchesCls = Class.forName("io.sts1ios.compat.DisplayFullscreenPatches", true, realGameCl);
            Object realCfg = patchesCls.getMethod("createDisplayConfig", int.class, int.class, int.class)
                    .invoke(null, 2556, 1179, 60);
            check(realCfg != null, "Real desktop-1.0.jar DisplayConfig reflective construction must succeed");
            int realW = (Integer) realCfg.getClass().getMethod("getWidth").invoke(realCfg);
            int realH = (Integer) realCfg.getClass().getMethod("getHeight").invoke(realCfg);
            check(realW == 2556 && realH == 1179,
                    "Expected real DisplayConfig dimensions 2556x1179, got " + realW + "x" + realH);

            @SuppressWarnings("unchecked")
            ArrayList<Object> realOpts = (ArrayList<Object>) patchesCls
                    .getMethod("ensureLiveDisplayOptions", ArrayList.class, int.class, int.class)
                    .invoke(null, new ArrayList<>(), 2868, 1320);
            check(realOpts != null && realOpts.size() == 1,
                    "Expected 1 DisplayOption from real desktop-1.0.jar, got " + realOpts);
            Object opt0 = realOpts.get(0);
            String label = (String) opt0.getClass().getMethod("uiString").invoke(opt0);
            check(label != null && label.contains("2868") && label.contains("1320"),
                    "Expected DisplayOption uiString for 2868x1320, got: " + label);
        }
        pass("Verified reflective DisplayConfig & DisplayOption instantiation against real desktop-1.0.jar");

        // Run real end-to-end StS1BootMain + ModTheSpire patching dry-run in clean child JVM
        // mirroring iOS main_bridge.m classpath (sts1-boot : gdx-ios-sdl2 : modthespire — NO stubs, NO desktop jar!)
        File tmpDocs = Files.createTempDirectory("sts1-e2e-mts").toFile();
        try {
            File modsDir = new File(tmpDocs, "mods");
            modsDir.mkdirs();
            File bootJar = new File("java/build/sts1-boot.jar").getAbsoluteFile();
            File gdxIosJar = new File("java/build/gdx-ios-sdl2.jar").getAbsoluteFile();
            File mtsJar = new File("java/build/modthespire.jar").getAbsoluteFile();
            File compatJar = new File("java/build/sts1-runtime-compat.jar").getAbsoluteFile();
            check(bootJar.isFile() && gdxIosJar.isFile() && mtsJar.isFile() && compatJar.isFile(),
                    "Built production JARs must exist for E2E MTS dry-run");

            String cp = bootJar.getAbsolutePath() + File.pathSeparator
                    + gdxIosJar.getAbsolutePath() + File.pathSeparator
                    + mtsJar.getAbsolutePath();
            String javaBin = System.getProperty("java.home") + File.separator + "bin" + File.separator + "java";
            ProcessBuilder pb = new ProcessBuilder(
                    javaBin,
                    "-Djava.awt.headless=true",
                    "-Djava.system.class.loader=io.sts1ios.boot.StS1SystemClassLoader",
                    "--add-opens=java.base/java.lang=ALL-UNNAMED",
                    "--add-opens=java.base/java.lang.reflect=ALL-UNNAMED",
                    "--add-opens=java.base/java.util=ALL-UNNAMED",
                    "--add-opens=java.base/java.io=ALL-UNNAMED",
                    "--add-opens=java.base/java.net=ALL-UNNAMED",
                    "--add-opens=java.base/jdk.internal.reflect=ALL-UNNAMED",
                    "--add-exports=java.base/jdk.internal.reflect=ALL-UNNAMED",
                    "--add-opens=java.base/jdk.internal.misc=ALL-UNNAMED",
                    "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED",
                    "-Dsun.misc.unsafe.memory.access=allow",
                    "-Dsts1.ios.documents=" + tmpDocs.getAbsolutePath(),
                    "-Dsts1.ios.mods=" + modsDir.getAbsolutePath(),
                    "-Dsts1.ios.desktop_jar=" + desktopJar.getAbsolutePath(),
                    "-Dsts1.ios.compat_mod=" + compatJar.getAbsolutePath(),
                    "-Dsts1.mts.dry_run=true",
                    "-Dsts1.mts.dry_run_verify_compat=true",
                    "-cp", cp,
                    "io.sts1ios.boot.StS1BootMain"
            );
            pb.directory(tmpDocs);
            pb.redirectErrorStream(true);
            Process p = pb.start();
            ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
            try (InputStream is = p.getInputStream()) {
                byte[] b = new byte[4096];
                int r;
                while ((r = is.read(b)) > 0) outBuf.write(b, 0, r);
            }
            int code = p.waitFor();
            String logText = new String(outBuf.toByteArray(), StandardCharsets.UTF_8);
            check(code == 0 && logText.contains("[MTS-iOS] Dry-run complete before DesktopLauncher.")
                    && logText.contains("[MTS-iOS] Verified SteamUtils & DesktopControllerManager bytecode shims.")
                    && !logText.contains("Skipped broken @SpirePatch class io.sts1ios."),
                    "E2E StS1BootMain + ModTheSpire dry-run failed (exit=" + code + "):\n" + logText);

            // Second run must hit patched-delta cache!
            Process p2 = pb.start();
            ByteArrayOutputStream outBuf2 = new ByteArrayOutputStream();
            try (InputStream is = p2.getInputStream()) {
                byte[] b = new byte[4096];
                int r;
                while ((r = is.read(b)) > 0) outBuf2.write(b, 0, r);
            }
            int code2 = p2.waitFor();
            String logText2 = new String(outBuf2.toByteArray(), StandardCharsets.UTF_8);
            check(code2 == 0 && logText2.contains("Hit patched-delta cache:")
                    && logText2.contains("[MTS-iOS] Verified SteamUtils & DesktopControllerManager bytecode shims."),
                    "Second E2E run should hit patched-delta cache (exit=" + code2 + "):\n" + logText2);
        } finally {
            deleteRecursive(tmpDocs);
        }
        pass("End-to-end StS1BootMain + ModTheSpire patching + patched-delta cache on real desktop-1.0.jar");
    }

    private static void deleteRecursive(File f) {
        if (f == null || !f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) deleteRecursive(c);
        }
        f.delete();
    }
}
