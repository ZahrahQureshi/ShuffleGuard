package shuffleguard.core;

import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.stream.*;
import static org.junit.jupiter.api.Assertions.*;

class ContentDefinedChunkerTest {

    static Document makeDoc(String id, int numTokens) {
        List<String> toks = IntStream.range(0, numTokens)
                .mapToObj(i -> "tok" + i)
                .collect(Collectors.toList());
        return new Document(id, "test", toks);
    }

    @Test
    void chunksAreNonEmpty() {
        ContentDefinedChunker cdc = new ContentDefinedChunker(4, 16);
        List<Block> blocks = cdc.chunk(makeDoc("d1", 200));
        assertFalse(blocks.isEmpty());
        blocks.forEach(b -> assertTrue(b.size() > 0, "every block must be non-empty"));
    }

    @Test
    void blocksReconstructDocument() {
        ContentDefinedChunker cdc = new ContentDefinedChunker(4, 16);
        Document doc = makeDoc("d2", 150);
        List<Block> blocks = cdc.chunk(doc);
        List<String> reconstructed = blocks.stream()
                .flatMap(b -> b.tokens().stream())
                .collect(Collectors.toList());
        assertEquals(doc.tokens(), reconstructed, "concatenated blocks must equal original tokens");
    }

    @Test
    void blockIndicesAreContiguous() {
        ContentDefinedChunker cdc = new ContentDefinedChunker(4, 16);
        Document doc = makeDoc("d3", 100);
        List<Block> blocks = cdc.chunk(doc);
        assertEquals(0, blocks.get(0).tokenStart());
        assertEquals(doc.size() - 1, blocks.get(blocks.size() - 1).tokenEnd());
        for (int i = 0; i < blocks.size() - 1; i++) {
            assertEquals(blocks.get(i).tokenEnd() + 1, blocks.get(i + 1).tokenStart());
        }
    }

    @Test
    void shortDocumentYieldsOneBlock() {
        ContentDefinedChunker cdc = new ContentDefinedChunker(4, 32);
        Document doc = new Document("d4", "t", List.of("a", "b", "c"));
        List<Block> blocks = cdc.chunk(doc);
        assertEquals(1, blocks.size());
        assertEquals(List.of("a", "b", "c"), blocks.get(0).tokens());
    }

    @Test
    void emptyDocumentYieldsNoBlocks() {
        ContentDefinedChunker cdc = new ContentDefinedChunker(4, 32);
        Document doc = new Document("d5", "t", List.of());
        assertTrue(cdc.chunk(doc).isEmpty());
    }

    @Test
    void blockIndicesMatchTokenRange() {
        ContentDefinedChunker cdc = new ContentDefinedChunker(4, 16);
        Document doc = makeDoc("d6", 80);
        List<Block> blocks = cdc.chunk(doc);
        for (Block b : blocks) {
            assertEquals(b.tokenEnd() - b.tokenStart() + 1, b.size(),
                    "block size must match token range");
            assertEquals(b.tokens(), doc.tokens().subList(b.tokenStart(), b.tokenEnd() + 1),
                    "block tokens must match document slice");
        }
    }

    @Test
    void junkInsertionPreservesBlockContent() {
        // CDC property: unchanged region boundaries are stable.
        // Build doc2 = 10 junk tokens + doc1's tokens.
        // The blocks in doc2 starting at offset 10 should contain the same content
        // as blocks found in doc1 (after the window fills past the junk).
        ContentDefinedChunker cdc = new ContentDefinedChunker(4, 16);
        List<String> base = IntStream.range(0, 200).mapToObj(i -> "word" + i).collect(Collectors.toList());
        Document doc1 = new Document("orig", "t", base);

        List<String> tokens2 = new ArrayList<>();
        for (int i = 0; i < 10; i++) tokens2.add("junk" + i);
        tokens2.addAll(base);
        Document doc2 = new Document("junk", "t", tokens2);

        List<Block> blocks1 = cdc.chunk(doc1);
        List<Block> blocks2 = cdc.chunk(doc2);

        // blocks of doc2 whose start >= 10 + windowSize (= 14) are in the stable region
        int stable = 10 + cdc.windowSize;
        List<List<String>> stableContents = blocks2.stream()
                .filter(b -> b.tokenStart() >= stable)
                .map(Block::tokens)
                .collect(Collectors.toList());

        Set<List<String>> doc1Contents = blocks1.stream()
                .map(Block::tokens)
                .collect(Collectors.toSet());

        for (List<String> content : stableContents) {
            assertTrue(doc1Contents.contains(content),
                    "stable-region block content must appear in original doc's blocks");
        }
    }
}
