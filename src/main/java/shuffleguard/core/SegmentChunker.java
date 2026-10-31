package shuffleguard.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

abstract class SegmentChunker implements Chunker {
    private final Function<Document, List<List<String>>> segments;

    SegmentChunker(Function<Document, List<List<String>>> segments) {
        this.segments = segments;
    }

    @Override
    public List<Block> chunk(Document document) {
        List<List<String>> groups = segments.apply(document);
        List<String> flattened = groups.stream().flatMap(List::stream).toList();
        if (!flattened.equals(document.tokens()))
            throw new IllegalArgumentException("segments must reconstruct document tokens");
        List<Block> blocks = new ArrayList<>();
        int start = 0;
        for (List<String> group : groups) {
            if (!group.isEmpty()) {
                blocks.add(new Block(document.id(), blocks.size(), start,
                        start + group.size() - 1, group));
                start += group.size();
            }
        }
        return List.copyOf(blocks);
    }
}
