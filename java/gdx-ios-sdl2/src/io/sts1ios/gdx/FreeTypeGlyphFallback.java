package io.sts1ios.gdx;

/**
 * Prevents FreeType font rasterization crashes on iOS when desktop TTF fonts
 * lack a glyph for unusual Unicode symbols, CJK extensions, or emojis.
 */
public final class FreeTypeGlyphFallback {
    private FreeTypeGlyphFallback() {
    }

    public static char sanitizeCharacter(char c) {
        // Surrogates and control chars that break desktop bitmap packers
        if (Character.isSurrogate(c)) {
            return '?';
        }
        return c;
    }

    public static String sanitizeText(String s) {
        if (s == null || s.isEmpty()) return s;
        boolean dirty = false;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isSurrogate(s.charAt(i))) {
                dirty = true;
                break;
            }
        }
        if (!dirty) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isHighSurrogate(c) && i + 1 < s.length() && Character.isLowSurrogate(s.charAt(i + 1))) {
                sb.append('?');
                i++;
            } else if (Character.isSurrogate(c)) {
                sb.append('?');
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
