package shuffleguard.core;

import java.util.List;
import java.util.function.Function;

public final class LineChunker extends SegmentChunker {
    public LineChunker(Function<Document, List<List<String>>> lines) {
        super(lines);
    }
}
