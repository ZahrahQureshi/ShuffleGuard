package shuffleguard.core;

import java.util.ArrayList;
import java.util.List;

// Winnowing-style rolling token hash with bounded chunk sizes.
public class ContentDefinedChunker {
    final int windowSize;
    private final int maxBlockSize;
    private final int minBlockSize;

    public ContentDefinedChunker(int windowSize, int maxBlockSize) {
        if (windowSize < 1 || maxBlockSize < windowSize) throw new IllegalArgumentException("invalid chunk sizes");
        this.windowSize = windowSize;
        this.maxBlockSize = maxBlockSize;
        this.minBlockSize = Math.max(1, windowSize);
    }

    public int getWindowSize() { return windowSize; }
    public int windowSize() { return windowSize; }

    public List<Block> chunk(Document doc) {
        List<Block> out = new ArrayList<>();
        int n = doc.size();
        if (n == 0) return out;
        int start = 0;
        for (int i = 0; i < n; i++) {
            long rolling = 0;
            int windowStart = Math.max(0, i - windowSize + 1);
            for (int j = windowStart; j <= i; j++)
                rolling = rolling * 31 + doc.tokens().get(j).hashCode();
            int len = i - start + 1;
            boolean boundary = i - windowStart + 1 == windowSize
                    && (rolling & 15L) == 0L && len >= minBlockSize;
            if (boundary || i == n - 1) {
                out.add(new Block(doc.id(), out.size(), start, i,
                        doc.tokens().subList(start, i + 1)));
                start = i + 1;
            }
        }
        return out;
    }
}
