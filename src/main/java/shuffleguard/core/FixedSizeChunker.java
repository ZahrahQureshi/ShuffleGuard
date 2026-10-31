package shuffleguard.core;

import java.util.ArrayList;
import java.util.List;

public final class FixedSizeChunker implements Chunker {
    private final int blockSize;

    public FixedSizeChunker(int blockSize) {
        if (blockSize < 1) throw new IllegalArgumentException("blockSize must be positive");
        this.blockSize = blockSize;
    }

    @Override
    public List<Block> chunk(Document document) {
        List<Block> blocks = new ArrayList<>();
        for (int start = 0; start < document.size(); start += blockSize) {
            int end = Math.min(document.size(), start + blockSize);
            blocks.add(new Block(document.id(), blocks.size(), start, end - 1,
                    document.tokens().subList(start, end)));
        }
        return List.copyOf(blocks);
    }
}
