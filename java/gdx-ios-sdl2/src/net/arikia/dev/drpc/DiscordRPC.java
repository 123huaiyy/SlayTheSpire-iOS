package net.arikia.dev.drpc;

import java.io.File;

public final class DiscordRPC {
    public enum DiscordReply {
        NO(0), YES(1), IGNORE(2);
        public final int reply;
        DiscordReply(int reply) { this.reply = reply; }
    }

    public static void discordInitialize(String appId, DiscordEventHandlers handlers, boolean autoRegister) {}
    public static void discordInitialize(String appId, DiscordEventHandlers handlers, boolean autoRegister, String steamId) {}
    public static void discordInitialize(String appId, DiscordEventHandlers handlers, boolean autoRegister, String steamId, File dllDir) {}
    public static void discordRegister(String appId, String command) {}
    public static void discordRegisterSteam(String appId, String steamId) {}
    public static void discordUpdateEventHandlers(DiscordEventHandlers handlers) {}
    public static void discordShutdown() {}
    public static void discordRunCallbacks() {}
    public static void discordUpdatePresence(DiscordRichPresence presence) {}
    public static void discordClearPresence() {}
    public static void discordRespond(String userId, DiscordReply reply) {}
}
