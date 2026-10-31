package shuffleguard.corpus;

import shuffleguard.core.Document;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;

class CorpusSplitTest {

    static List<Document> makeDocs(int n) {
        return IntStream.range(0, n)
                .mapToObj(i -> new Document("d" + i, "src", List.of("tok" + i)))
                .collect(Collectors.toList());
    }

    @Test
    void noLeakageBetweenSplits() {
        CorpusSplit split = new CorpusSplit(makeDocs(100), 42L);
        assertTrue(split.noLeakage());
    }

    @Test
    void splitsCoversAllDocs() {
        List<Document> docs = makeDocs(100);
        CorpusSplit split = new CorpusSplit(docs, 42L);
        assertEquals(docs.size(), split.totalSize());
    }

    @Test
    void indexIsLargest() {
        CorpusSplit split = new CorpusSplit(makeDocs(100), 42L);
        assertTrue(split.indexDocs.size() >= split.posSources.size());
        assertTrue(split.indexDocs.size() >= split.negQuery.size());
    }

    @Test
    void deterministicWithSameSeed() {
        List<Document> docs = makeDocs(50);
        CorpusSplit s1 = new CorpusSplit(docs, 999L);
        CorpusSplit s2 = new CorpusSplit(docs, 999L);
        List<String> ids1 = s1.indexDocs.stream().map(Document::id).collect(Collectors.toList());
        List<String> ids2 = s2.indexDocs.stream().map(Document::id).collect(Collectors.toList());
        assertEquals(ids1, ids2);
    }

    @Test
    void smallCorpusDoesNotCrash() {
        CorpusSplit split = new CorpusSplit(makeDocs(3), 1L);
        assertEquals(3, split.totalSize());
    }
}
