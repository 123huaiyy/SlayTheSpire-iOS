package com.evacipated.cardcrawl.modthespire;

import java.io.File;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/** Headless iOS stub replacing desktop XML/Swing mod list helper. */
public class ModList {
    public static String DEFAULT_LIST = "<Default>";
    private String name = DEFAULT_LIST;

    public ModList(String name) {
        this.name = name;
    }

    public ModList(String name, Collection<?> mods) {
        this.name = name;
    }

    public static String getDefaultList() { return DEFAULT_LIST; }
    public static Collection<String> getAllModListNames() { return Collections.singletonList(DEFAULT_LIST); }
    public static ModList loadModLists() { return new ModList(DEFAULT_LIST); }
    public static void save(String listName, List<File> mods) {}
    public String getName() { return name; }
}
