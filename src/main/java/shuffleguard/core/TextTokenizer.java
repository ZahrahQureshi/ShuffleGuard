package shuffleguard.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Natural-language tokenizer: split on whitespace, lowercase, strip punctuation.
// "Hello, World!" -> ["hello", "world"]
public class TextTokenizer implements Tokenizer {

    @Override
    public Mode mode() {
        return Mode.TEXT;
    }

    @Override
    public List<String> tokenize(String input) {
        if (input == null || input.isBlank()) return List.of();

        String[] words = input.split("\\s+");
        List<String> result = new ArrayList<>(words.length);
        for (String w : words) {
            // keep only alphanumeric characters
            String clean = w.replaceAll("[^a-zA-Z0-9]", "").toLowerCase(Locale.ROOT);
            if (!clean.isEmpty()) result.add(clean);
        }
        return result;
    }
}
