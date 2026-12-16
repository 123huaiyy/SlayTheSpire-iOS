package net.arikia.dev.drpc;

public class DiscordRichPresence {
    public String state, details, largeImageKey, largeImageText, smallImageKey, smallImageText;
    public long startTimestamp, endTimestamp;
    public static class Builder {
        private final DiscordRichPresence p = new DiscordRichPresence();
        public Builder(String state) { p.state = state; }
        public Builder setDetails(String d) { p.details = d; return this; }
        public Builder setBigImage(String k, String t) { p.largeImageKey = k; p.largeImageText = t; return this; }
        public Builder setSmallImage(String k, String t) { p.smallImageKey = k; p.smallImageText = t; return this; }
        public Builder setStartTimestamps(long s) { p.startTimestamp = s; return this; }
        public Builder setEndTimestamp(long e) { p.endTimestamp = e; return this; }
        public DiscordRichPresence build() { return p; }
    }
}
