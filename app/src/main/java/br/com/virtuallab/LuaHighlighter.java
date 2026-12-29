package br.com.virtuallab;

import java.util.*;

/** Splits Lua source into colored pieces. Only colors: it never says whether the script is right. */
final class LuaHighlighter {
    static final int KEYWORD = 1, GG = 2, STRING = 3, NUMBER = 4, COMMENT = 5;
    static final int MAX_LINE = 2000;
    private static final Set<String> KEYWORDS = new HashSet<>(Arrays.asList("and", "break", "do", "else", "elseif", "end", "for",
        "function", "goto", "if", "in", "local", "not", "or", "repeat", "return", "then", "until", "while"));

    /** Pieces in text order, never overlapping. */
    static final class Tokens {
        int[] start = new int[256], end = new int[256], kind = new int[256]; int count;
        private void add(int from, int to, int type) {
            if (count == start.length) { start = Arrays.copyOf(start, count * 2); end = Arrays.copyOf(end, count * 2); kind = Arrays.copyOf(kind, count * 2); }
            start[count] = from; end[count] = to; kind[count++] = type;
        }
        /** First piece that ends after the position. */
        int from(int position) {
            int low = 0, high = count;
            while (low < high) { int middle = (low + high) >>> 1; if (end[middle] > position) high = middle; else low = middle + 1; }
            return low;
        }
    }

    private LuaHighlighter() { }

    static boolean longLines(String text) {
        for (int start = 0, end; start <= text.length(); start = end + 1) {
            end = text.indexOf('\n', start); if (end < 0) end = text.length();
            if (end - start > MAX_LINE) return true;
        }
        return false;
    }

    static Tokens scan(String text) {
        Tokens tokens = new Tokens(); int length = text.length(), i = 0;
        while (i < length) {
            char c = text.charAt(i); int start = i;
            if (c == '-' && i + 1 < length && text.charAt(i + 1) == '-') {
                int close = longBracket(text, i + 2);
                if (close < 0) { close = text.indexOf('\n', i); if (close < 0) close = length; }
                tokens.add(start, i = close, COMMENT);
            } else if (c == '"' || c == '\'') {
                i++;
                while (i < length && text.charAt(i) != c && text.charAt(i) != '\n') i += text.charAt(i) == '\\' ? 2 : 1;
                i = Math.min(length, i < length && text.charAt(i) == c ? i + 1 : i);
                tokens.add(start, i, STRING);
            } else if (c == '[' && longBracket(text, i) >= 0) {
                tokens.add(start, i = longBracket(text, i), STRING);
            } else if (c == '.' && i + 1 < length && text.charAt(i + 1) == '.') { while (i < length && text.charAt(i) == '.') i++;
            } else if (digit(c) || c == '.' && i + 1 < length && digit(text.charAt(i + 1))) {
                boolean hex = c == '0' && i + 1 < length && (text.charAt(i + 1) | 32) == 'x';
                i++;
                while (i < length) {
                    char n = text.charAt(i), p = (char) (text.charAt(i - 1) | 32);
                    if (n == '.' && i + 1 < length && text.charAt(i + 1) == '.') break; // 1..x joins text
                    if (word(n) || n == '.' || (n == '+' || n == '-') && p == (hex ? 'p' : 'e')) i++; else break;
                }
                tokens.add(start, i, NUMBER);
            } else if (word(c)) {
                i = wordEnd(text, i); String value = text.substring(start, i);
                boolean field = start > 0 && (text.charAt(start - 1) == '.' && !(start > 1 && text.charAt(start - 2) == '.') || text.charAt(start - 1) == ':');
                if (field) continue;
                if (value.equals("gg") && i + 1 < length && text.charAt(i) == '.' && word(text.charAt(i + 1))) tokens.add(start, i = wordEnd(text, i + 1), GG);
                else if (value.equals("true") || value.equals("false") || value.equals("nil")) tokens.add(start, i, NUMBER);
                else if (KEYWORDS.contains(value)) tokens.add(start, i, KEYWORD);
            } else i++;
        }
        return tokens;
    }

    /** End of [[...]] or [==[...]==] opened at the position; end of text when unclosed; -1 when it is not one. */
    private static int longBracket(String text, int at) {
        int length = text.length(), i = at;
        if (i >= length || text.charAt(i) != '[') return -1;
        i++; while (i < length && text.charAt(i) == '=') i++;
        if (i >= length || text.charAt(i) != '[') return -1;
        String close = "]" + text.substring(at + 1, i) + "]"; int end = text.indexOf(close, i + 1);
        return end < 0 ? length : end + close.length();
    }
    private static boolean digit(char c) { return c >= '0' && c <= '9'; }
    private static boolean word(char c) { return digit(c) || c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c == '_'; }
    private static int wordEnd(String text, int i) { while (i < text.length() && word(text.charAt(i))) i++; return i; }
}
