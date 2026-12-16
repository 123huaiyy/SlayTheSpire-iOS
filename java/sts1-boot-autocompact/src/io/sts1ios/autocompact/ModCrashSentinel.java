package io.sts1ios.autocompact;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/**
 * Tracks mod initialization / patching breadcrumbs synchronously on disk.
 * If the JVM aborts before commitHealthy(), the next launch automatically quarantines
 * the offending mod in mods_control.json so the user never gets stuck in a boot loop.
 */
public final class ModCrashSentinel {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String SENTINEL_FILENAME = ".sts1_sentinel_pending.json";

    public static final class PendingState {
        public String activeModId = "";
        public String phase = "";
        public String candidateList = "";
        public long timestamp;
    }

    private final File sentinelFile;
    private final ModControlStore store;

    public ModCrashSentinel(File documentsDir, ModControlStore store) {
        this.sentinelFile = new File(documentsDir, SENTINEL_FILENAME);
        this.store = store;
    }

    /**
     * Checks whether a previous startup crashed while initializing or patching a mod,
     * and quarantines that mod immediately before continuing.
     * @return quarantined modId or null if previous startup completed cleanly
     */
    public String recoverPreviousCrashIfAny() {
        if (!sentinelFile.isFile() || sentinelFile.length() == 0) {
            return null;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(sentinelFile), StandardCharsets.UTF_8)) {
            PendingState prev = GSON.fromJson(reader, PendingState.class);
            if (prev != null && prev.activeModId != null && !prev.activeModId.isEmpty()
                && !"sts1ioscompat".equalsIgnoreCase(prev.activeModId)) {
                String msg = "上次启动在 [" + prev.phase + "] 阶段异常退出，崩溃哨兵已自动隔离可疑模组：" + prev.activeModId;
                System.err.println("[Sentinel] " + msg);
                store.quarantineMod(prev.activeModId, prev.phase, msg);
                ModControlStore.ModCompatReportJSON report = store.loadReport();
                ModControlStore.ModCompatEntryJSON entry = report.mods.computeIfAbsent(prev.activeModId, k -> {
                    ModControlStore.ModCompatEntryJSON e = new ModControlStore.ModCompatEntryJSON();
                    e.id = prev.activeModId;
                    e.name = prev.activeModId;
                    return e;
                });
                entry.status = "quarantined";
                entry.summary = msg;
                entry.errors.add(msg);
                store.saveReport(report);
                sentinelFile.delete();
                return prev.activeModId;
            }
        } catch (Throwable ignored) {
        }
        sentinelFile.delete();
        return null;
    }

    public void markPhase(String modId, String phase) {
        PendingState st = new PendingState();
        st.activeModId = modId == null ? "" : modId;
        st.phase = phase == null ? "" : phase;
        st.timestamp = System.currentTimeMillis() / 1000L;
        ModControlStore.writeAtomic(sentinelFile, GSON.toJson(st));
    }

    public void commitHealthy() {
        if (sentinelFile.exists()) {
            sentinelFile.delete();
        }
    }
}
