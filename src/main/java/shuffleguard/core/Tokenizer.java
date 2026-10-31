package shuffleguard.core;

import java.util.List;

// All tokenizers implement this. Two modes: natural language text and source code.
// Implementations must be deterministic and stateless.
public interface Tokenizer {

    enum Mode { TEXT, CODE }

    // Break raw input into a list of normalised token strings.
    List<String> tokenize(String input);

    // Report which mode this tokenizer operates in.
    Mode mode();
}
