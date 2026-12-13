package local.botpatcher.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal strict JSON reader and string writer.
 *
 * <p>The core is plain Java 8 without Android, so manifests and bot data files
 * are parsed here instead of {@code org.json}. Malformed input fails early:
 * duplicate keys, raw control characters, unpaired surrogates, deep nesting,
 * trailing data and oversized documents are all rejected.
 *
 * <p>Values map to {@code Map<String, Object>}, {@code List<Object>},
 * {@code String}, {@code Long}, {@code Double}, {@code Boolean} and
 * {@code null}.
 */
final class Json {
    static final int MAX_TEXT = 4 * 1024 * 1024;
    static final int MAX_DEPTH = 32;

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private Json() {}

    static Object parse(String text) {
        if (text == null) throw new IllegalArgumentException("json: text");
        if (text.length() > MAX_TEXT) throw new IllegalArgumentException("json: size");
        Parser parser = new Parser(text);
        parser.space();
        Object value = parser.value(0);
        parser.space();
        if (!parser.done()) throw parser.error("trailing data");
        return value;
    }

    static Map<String, Object> object(Object value, String field) {
        if (!(value instanceof Map)) throw new IllegalArgumentException("json: " + field + " object");
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) value;
        return map;
    }

    static List<Object> array(Object value, String field) {
        if (!(value instanceof List)) throw new IllegalArgumentException("json: " + field + " array");
        @SuppressWarnings("unchecked")
        List<Object> list = (List<Object>) value;
        return list;
    }

    static String string(Object value, String field) {
        if (!(value instanceof String)) throw new IllegalArgumentException("json: " + field + " string");
        return (String) value;
    }

    static long integer(Object value, String field) {
        if (!(value instanceof Long)) throw new IllegalArgumentException("json: " + field + " integer");
        return (Long) value;
    }

    static boolean bool(Object value, String field) {
        if (!(value instanceof Boolean)) throw new IllegalArgumentException("json: " + field + " boolean");
        return (Boolean) value;
    }

    static void string(StringBuilder out, String value) {
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"':
                    out.append("\\\"");
                    break;
                case '\\':
                    out.append("\\\\");
                    break;
                case '\b':
                    out.append("\\b");
                    break;
                case '\f':
                    out.append("\\f");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                default:
                    if (c < 0x20 || c == 0x2028 || c == 0x2029) {
                        out.append("\\u");
                        out.append(HEX[(c >> 12) & 0xF]);
                        out.append(HEX[(c >> 8) & 0xF]);
                        out.append(HEX[(c >> 4) & 0xF]);
                        out.append(HEX[c & 0xF]);
                    } else {
                        out.append(c);
                    }
            }
        }
        out.append('"');
    }

    private static final class Parser {
        private final String text;
        private int index;

        Parser(String text) {
            this.text = text;
        }

        boolean done() {
            return index >= text.length();
        }

        IllegalArgumentException error(String reason) {
            return new IllegalArgumentException("json: " + reason + " at " + index);
        }

        void space() {
            while (index < text.length()) {
                char c = text.charAt(index);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r') index++;
                else break;
            }
        }

        private boolean peek(char c) {
            return index < text.length() && text.charAt(index) == c;
        }

        Object value(int depth) {
            if (depth > MAX_DEPTH) throw error("depth");
            if (done()) throw error("value");
            char c = text.charAt(index);
            switch (c) {
                case '{':
                    return object(depth + 1);
                case '[':
                    return array(depth + 1);
                case '"':
                    return string();
                case 't':
                    literal("true");
                    return Boolean.TRUE;
                case 'f':
                    literal("false");
                    return Boolean.FALSE;
                case 'n':
                    literal("null");
                    return null;
                default:
                    return number();
            }
        }

        private Map<String, Object> object(int depth) {
            Map<String, Object> map = new LinkedHashMap<>();
            index++;
            space();
            if (peek('}')) {
                index++;
                return map;
            }
            while (true) {
                space();
                if (!peek('"')) throw error("key");
                String key = string();
                if (map.containsKey(key)) throw error("duplicate key");
                space();
                if (!peek(':')) throw error("colon");
                index++;
                space();
                map.put(key, value(depth));
                space();
                if (peek(',')) {
                    index++;
                    continue;
                }
                if (peek('}')) {
                    index++;
                    return map;
                }
                throw error("object");
            }
        }

        private List<Object> array(int depth) {
            List<Object> list = new java.util.ArrayList<>();
            index++;
            space();
            if (peek(']')) {
                index++;
                return list;
            }
            while (true) {
                space();
                list.add(value(depth));
                space();
                if (peek(',')) {
                    index++;
                    continue;
                }
                if (peek(']')) {
                    index++;
                    return list;
                }
                throw error("array");
            }
        }

        private String string() {
            index++;
            StringBuilder out = new StringBuilder();
            while (true) {
                if (done()) throw error("string");
                char c = text.charAt(index++);
                if (c == '"') break;
                if (c == '\\') {
                    if (done()) throw error("escape");
                    char e = text.charAt(index++);
                    switch (e) {
                        case '"':
                            out.append('"');
                            break;
                        case '\\':
                            out.append('\\');
                            break;
                        case '/':
                            out.append('/');
                            break;
                        case 'b':
                            out.append('\b');
                            break;
                        case 'f':
                            out.append('\f');
                            break;
                        case 'n':
                            out.append('\n');
                            break;
                        case 'r':
                            out.append('\r');
                            break;
                        case 't':
                            out.append('\t');
                            break;
                        case 'u':
                            if (index + 4 > text.length()) throw error("escape");
                            int value = 0;
                            for (int i = 0; i < 4; i++) {
                                int digit = Character.digit(text.charAt(index++), 16);
                                if (digit < 0) throw error("escape");
                                value = value * 16 + digit;
                            }
                            out.append((char) value);
                            break;
                        default:
                            throw error("escape");
                    }
                    continue;
                }
                if (c < 0x20) throw error("control");
                out.append(c);
            }
            String result = out.toString();
            if (!wellFormed(result)) throw error("surrogate");
            return result;
        }

        private Object number() {
            int start = index;
            if (peek('-')) index++;
            int digits = 0;
            while (!done() && isDigit(text.charAt(index))) {
                index++;
                digits++;
            }
            if (digits == 0) throw error("number");
            if (digits > 1 && text.charAt(start + (text.charAt(start) == '-' ? 1 : 0)) == '0')
                throw error("number");
            boolean integral = true;
            if (peek('.')) {
                integral = false;
                index++;
                int fraction = 0;
                while (!done() && isDigit(text.charAt(index))) {
                    index++;
                    fraction++;
                }
                if (fraction == 0) throw error("number");
            }
            if (peek('e') || peek('E')) {
                integral = false;
                index++;
                if (peek('+') || peek('-')) index++;
                int exponent = 0;
                while (!done() && isDigit(text.charAt(index))) {
                    index++;
                    exponent++;
                }
                if (exponent == 0) throw error("number");
            }
            String raw = text.substring(start, index);
            if (integral) {
                try {
                    return Long.parseLong(raw);
                } catch (NumberFormatException e) {
                    throw error("number");
                }
            }
            try {
                return Double.parseDouble(raw);
            } catch (NumberFormatException e) {
                throw error("number");
            }
        }

        private void literal(String word) {
            if (!text.startsWith(word, index)) throw error("literal");
            index += word.length();
        }

        private static boolean isDigit(char c) {
            return c >= '0' && c <= '9';
        }

        private static boolean wellFormed(String value) {
            for (int i = 0; i < value.length(); i++) {
                char c = value.charAt(i);
                if (Character.isHighSurrogate(c)) {
                    if (i + 1 >= value.length() || !Character.isLowSurrogate(value.charAt(i + 1)))
                        return false;
                    i++;
                } else if (Character.isLowSurrogate(c)) {
                    return false;
                }
            }
            return true;
        }
    }
}
