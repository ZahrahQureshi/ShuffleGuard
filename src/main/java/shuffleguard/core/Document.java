package shuffleguard.core;

import java.util.List;

// A document is a stable id, a source label, and an immutable token sequence.
// All pipeline stages work on Document objects rather than raw strings.
public record Document(String id, String source, List<String> tokens) {

    // Compact constructor: defensively copy so callers can't mutate the list.
    public Document {
        tokens = List.copyOf(tokens);
    }

    public int size() {
        return tokens.size();
    }

    @Override
    public String toString() {
        return "Document[id=" + id + ", source=" + source + ", len=" + tokens.size() + "]";
    }
}
