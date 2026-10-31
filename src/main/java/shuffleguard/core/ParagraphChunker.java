package shuffleguard.core;

import java.util.List;
import java.util.function.Function;

public final class ParagraphChunker extends SegmentChunker {
    public ParagraphChunker(Function<Document, List<List<String>>> paragraphs) {
        super(paragraphs);
    }
}
