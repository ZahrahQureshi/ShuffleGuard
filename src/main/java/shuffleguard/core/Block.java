package shuffleguard.core;

import java.util.List;

// One CDC-delimited chunk of a document.
// index is the block's position in the document's block list (0-based).
// tokenStart / tokenEnd are inclusive token indices inside the parent document.
public record Block(String docId, int index, int tokenStart, int tokenEnd, List<String> tokens) {

    public Block {
        if (tokenEnd < tokenStart)
            throw new IllegalArgumentException("tokenEnd must be >= tokenStart");
        tokens = List.copyOf(tokens);
    }

    public int size() {
        return tokens.size();
    }

    @Override
    public String toString() {
        return "Block[doc=" + docId + ", idx=" + index
                + ", range=[" + tokenStart + "," + tokenEnd + "], len=" + tokens.size() + "]";
    }
}
