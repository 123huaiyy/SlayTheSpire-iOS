package io.sts1ios.autocompact;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared JSON persistence (Documents/mods_control.json & Documents/mods_compat_report.json)
 * aligned 1:1 with SwiftUI StS1WorkshopCore.swift.
 */
public final class ModControlStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static final class QuarantinedModRecord {
        public String reason = "";
        public String phase = "";
        public long timestamp;

        public QuarantinedModRecord() {}

        public QuarantinedModRecord(String reason, String phase, long timestamp) {
            this.reason = reason;
            this.phase = phase;
            this.timestamp = timestamp;
        }
    }

    public static final class ModControlJSON {
        public boolean autoCompatEnabled = true;
        public boolean workshopEnabled = true;
        public boolean userAuthorizedMods = false;
        public List<String> disabledModIds = new ArrayList<>();
        public Map<String, QuarantinedModRecord> quarantined = new LinkedHashMap<>();
    }

    public static final class ModCompatEntryJSON {
        public String id = "";
        public String name = "";
        public String version = "";
        public String minGameVersion = "";
        public String source = "local";
        public String path = "";
        public String status = "pending"; // loaded | adapted | warning | quarantined | failed | disabled
        public String summary = "";
        public int rewrites = 0;
        public List<String> actions = new ArrayList<>();
        public List<String> warnings = new ArrayList<>();
        public List<String> errors = new ArrayList<>();
    }

    public static final class ModCompatReportJSON {
        public String gameVersion = "V2.3.3";
        public int engineVersion = 1;
        public long updatedAt = 0;
        public Map<String, ModCompatEntryJSON> mods = new LinkedHashMap<>();
    }

    private final File documentsDir;
    private final File controlFile;
    private final File reportFile;

    public ModControlStore(File documentsDir) {
        this.documentsDir = documentsDir;
        this.controlFile = new File(documentsDir, "mods_control.json");
        this.reportFile = new File(documentsDir, "mods_compat_report.json");
    }

    public static File resolveDocumentsDir() {
        String p = System.getProperty("sts1.ios.documents", System.getProperty("user.dir", "."));
        return new File(p);
    }

    public synchronized ModControlJSON loadControl() {
        if (controlFile.isFile() && controlFile.length() > 0 && controlFile.length() < 2 * 1024 * 1024) {
            try (Reader reader = new InputStreamReader(new FileInputStream(controlFile), StandardCharsets.UTF_8)) {
                ModControlJSON parsed = GSON.fromJson(reader, ModControlJSON.class);
                if (parsed != null) {
                    if (parsed.disabledModIds == null) parsed.disabledModIds = new ArrayList<>();
                    if (parsed.quarantined == null) parsed.quarantined = new LinkedHashMap<>();
                    return parsed;
                }
            } catch (Throwable ignored) {
            }
        }
        return new ModControlJSON();
    }

    public synchronized void saveControl(ModControlJSON control) {
        writeAtomic(controlFile, GSON.toJson(control));
    }

    public synchronized ModCompatReportJSON loadReport() {
        if (reportFile.isFile() && reportFile.length() > 0 && reportFile.length() < 8 * 1024 * 1024) {
            try (Reader reader = new InputStreamReader(new FileInputStream(reportFile), StandardCharsets.UTF_8)) {
                ModCompatReportJSON parsed = GSON.fromJson(reader, ModCompatReportJSON.class);
                if (parsed != null) {
                    if (parsed.mods == null) parsed.mods = new LinkedHashMap<>();
                    return parsed;
                }
            } catch (Throwable ignored) {
            }
        }
        return new ModCompatReportJSON();
    }

    public synchronized void saveReport(ModCompatReportJSON report) {
        report.updatedAt = System.currentTimeMillis() / 1000L;
        writeAtomic(reportFile, GSON.toJson(report));
    }

    public boolean isModDisabledOrQuarantined(ModControlJSON control, String modId) {
        if (modId == null) return false;
        if (control.quarantined != null) {
            for (String k : control.quarantined.keySet()) {
                if (k.equalsIgnoreCase(modId)) return true;
            }
        }
        if (control.disabledModIds != null) {
            for (String d : control.disabledModIds) {
                if (d != null && d.equalsIgnoreCase(modId)) return true;
            }
        }
        return false;
    }

    public void quarantineMod(String modId, String phase, String reason) {
        if (modId == null || modId.isEmpty()) return;
        ModControlJSON ctrl = loadControl();
        ctrl.quarantined.put(modId, new QuarantinedModRecord(
            reason == null ? "启动加载或补丁阶段发生崩溃，已自动安全隔离。" : reason,
            phase == null ? "boot" : phase,
            System.currentTimeMillis() / 1000L
        ));
        saveControl(ctrl);
    }

    public static void writeAtomic(File target, String content) {
        try {
            File parent = target.getParentFile();
            if (parent != null && !parent.exists()) parent.mkdirs();
            File tmp = new File(target.getParentFile(), target.getName() + ".tmp." + System.nanoTime());
            try (Writer fw = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
                fw.write(content);
                fw.flush();
            }
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Throwable t) {
            try (Writer fw = new OutputStreamWriter(new FileOutputStream(target), StandardCharsets.UTF_8)) {
                fw.write(content);
            } catch (Throwable ignored) {}
        }
    }
}
