package pnnh.mctradingpartners.shop.codec;

/**
 * Minimal JSON5 → JSON: strip line/block comments and trailing commas before }} or ]].
 * Sufficient for .tshop authoring with comments; not a full JSON5 parser.
 */
public final class Json5Preprocessor {
    private Json5Preprocessor() {
    }

    public static String toStrictJson(String json5) {
        if (json5 == null || json5.isBlank()) {
            return "{}";
        }
        String noComments = stripComments(json5);
        return stripTrailingCommas(noComments);
    }

    static String stripComments(String input) {
        StringBuilder out = new StringBuilder(input.length());
        boolean inString = false;
        boolean escape = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (inString) {
                out.append(c);
                if (escape) {
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
                out.append(c);
                continue;
            }
            if (c == '/' && i + 1 < input.length()) {
                char n = input.charAt(i + 1);
                if (n == '/') {
                    i += 2;
                    while (i < input.length() && input.charAt(i) != '\n') {
                        i++;
                    }
                    if (i < input.length()) {
                        out.append('\n');
                    }
                    continue;
                }
                if (n == '*') {
                    i += 2;
                    while (i + 1 < input.length() && !(input.charAt(i) == '*' && input.charAt(i + 1) == '/')) {
                        i++;
                    }
                    i++; // skip '/'
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    static String stripTrailingCommas(String input) {
        StringBuilder out = new StringBuilder(input.length());
        boolean inString = false;
        boolean escape = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (inString) {
                out.append(c);
                if (escape) {
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
                out.append(c);
                continue;
            }
            if (c == ',') {
                int j = i + 1;
                while (j < input.length() && Character.isWhitespace(input.charAt(j))) {
                    j++;
                }
                if (j < input.length() && (input.charAt(j) == '}' || input.charAt(j) == ']')) {
                    continue; // drop trailing comma
                }
            }
            out.append(c);
        }
        return out.toString();
    }
}
