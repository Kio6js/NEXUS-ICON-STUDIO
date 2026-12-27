package io.nexus.retroicons;

import java.text.Normalizer;
import java.util.Locale;

/** Local developer-tools gate, not authentication for APKs. */
final class DevKey {
    private DevKey() {}
    static boolean accepts(String input) {
        if (input == null || input.length() > 128) return false;
        String s = Normalizer.normalize(input, Normalizer.Form.NFKC);
        StringBuilder out = new StringBuilder();
        boolean space = false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            // Directional formatting may be inserted by RTL keyboards.
            if (ch == '\u061c' || ch == '\u200e' || ch == '\u200f' ||
                (ch >= '\u202a' && ch <= '\u202e') ||
                (ch >= '\u2066' && ch <= '\u2069')) continue;
            if (Character.isWhitespace(ch) || Character.isSpaceChar(ch)) {
                if (out.length() != 0) space = true;
            } else {
                if (space) out.append(' ');
                space = false;
                out.append(ch);
            }
        }
        String key = out.toString().toLowerCase(Locale.ROOT);
        // Keep the original easter egg and its common spelling.
        return key.equals("peigon tea") || key.equals("pigeon tea");
    }
}
