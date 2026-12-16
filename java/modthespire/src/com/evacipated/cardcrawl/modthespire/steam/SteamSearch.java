package com.evacipated.cardcrawl.modthespire.steam;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** iOS SteamSearch stub (Workshop mounting & discovery runs natively in SwiftUI / StS1BootMain). */
public class SteamSearch {
    public static class WorkshopInfo {
        private String title;
        private String id;
        private String installPath;
        private int timeUpdated;
        private List<String> tags = new ArrayList<>();

        public WorkshopInfo(String title, String id, String installPath, String timeUpdated, String tagsCsv) {
            this.title = title;
            this.id = id;
            this.installPath = installPath;
            try { this.timeUpdated = Integer.parseInt(timeUpdated); } catch (Exception e) { this.timeUpdated = 0; }
        }

        public String getTitle() { return title; }
        public String getID() { return id; }
        public String getInstallPath() { return installPath; }
        public int getTimeUpdated() { return timeUpdated; }
        public List<String> getTags() { return tags; }
        public boolean hasTag(String tag) { return tags.contains(tag); }
    }

    public static String findDesktopJar() {
        return System.getProperty("sts1.mts.desktop_jar", "desktop-1.0.jar");
    }

    public static String findJRE() {
        return new File(System.getProperty("java.home", "."), "bin/java").getAbsolutePath();
    }
}
