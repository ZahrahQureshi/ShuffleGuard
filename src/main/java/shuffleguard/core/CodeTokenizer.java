package shuffleguard.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Source-code tokenizer: character-by-character scan.
// Identifiers -> lowercased (rename-resistant).
// Numeric literals -> "NUM" (value-change-resistant).
// String/char literals -> "STR" (content-change-resistant).
// Line comments (//) and block comments (/* ... */) are skipped.
// Operators and punctuation become single-character tokens.
public class CodeTokenizer implements Tokenizer {

    @Override
    public Mode mode() {
        return Mode.CODE;
    }

    @Override
    public List<String> tokenize(String input) {
        if (input == null || input.isBlank()) return List.of();

        List<String> tokens = new ArrayList<>();
        char[] src = input.toCharArray();
        int i = 0;
        int n = src.length;

        while (i < n) {
            char c = src[i];

            // --- whitespace ---
            if (Character.isWhitespace(c)) { i++; continue; }

            // --- line comment ---
            if (c == '/' && i + 1 < n && src[i + 1] == '/') {
                while (i < n && src[i] != '\n') i++;
                continue;
            }

            // --- block comment ---
            if (c == '/' && i + 1 < n && src[i + 1] == '*') {
                i += 2;
                while (i + 1 < n && !(src[i] == '*' && src[i + 1] == '/')) i++;
                i += 2; // consume */
                continue;
            }

            // --- identifier or keyword ---
            if (Character.isLetter(c) || c == '_') {
                int start = i;
                while (i < n && (Character.isLetterOrDigit(src[i]) || src[i] == '_')) i++;
                tokens.add(input.substring(start, i).toLowerCase(Locale.ROOT));
                continue;
            }

            // --- numeric literal ---
            if (Character.isDigit(c)) {
                // consume int or float, ignore hex/binary details
                while (i < n && (Character.isLetterOrDigit(src[i]) || src[i] == '.' || src[i] == '_')) i++;
                tokens.add("NUM");
                continue;
            }

            // --- string literal (double-quoted) ---
            if (c == '"') {
                i++;
                while (i < n && src[i] != '"') {
                    if (src[i] == '\\') i++; // skip escaped char
                    i++;
                }
                if (i < n) i++; // consume closing "
                tokens.add("STR");
                continue;
            }

            // --- char literal (single-quoted) ---
            if (c == '\'') {
                i++;
                while (i < n && src[i] != '\'') {
                    if (src[i] == '\\') i++;
                    i++;
                }
                if (i < n) i++; // consume closing '
                tokens.add("STR");
                continue;
            }

            // --- single-character operator / punctuation ---
            tokens.add(String.valueOf(c));
            i++;
        }

        return tokens;
    }
}
