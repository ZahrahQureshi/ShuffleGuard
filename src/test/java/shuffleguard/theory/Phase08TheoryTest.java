package shuffleguard.theory;

import org.junit.jupiter.api.Test;
import shuffleguard.core.Block;
import shuffleguard.core.BlockFingerprints;
import shuffleguard.l1.InvertedFingerprintIndex;
import shuffleguard.l1.Winnower;
import shuffleguard.matching.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class Phase08TheoryTest {
    @Test void aCompleteSharedBlockCreatesAnEdgeAndExactCredit() {
        List<String> tokens = List.of("a", "b", "c", "d", "e", "f", "g", "h");
        List<Block> a = List.of(new Block("a", 0, 0, 7, tokens));
        List<Block> b = List.of(new Block("b", 0, 0, 7, tokens));
        BlockFingerprints fps = new BlockFingerprints(new Winnower(5, 4, 1_000_003, 8));
        BlockMatchGraph graph = BlockMatchGraph.fromBlocks(a, b, fps, .10);
        assertEquals(1, graph.edges().size());
        assertEquals(1.0, graph.edges().get(0).weight());
        MatchingResult match = new GreedyMatcher().match(graph);
        assertEquals(1.0, Level3Scorer.score(a, b, match).verifiedCoverage());
    }

    @Test void aPositiveEdgeDoesNotMeanTheMatcherMustSelectThatEdge() {
        BlockMatchGraph graph = new BlockMatchGraph(2, 2, List.of(
                new BlockMatchEdge(0, 0, .2),
                new BlockMatchEdge(0, 1, .9),
                new BlockMatchEdge(1, 0, .9)));
        MatchingResult result = new GreedyMatcher().match(graph);
        assertFalse(result.pairs().stream().anyMatch(p -> p.left() == 0 && p.right() == 0));
    }

    @Test void topCCanDiscardAQualifyingSourceByRank() {
        Winnower w = new Winnower(2, 2, 1009, 91);
        InvertedFingerprintIndex index = new InvertedFingerprintIndex(w);
        List<String> tokens = List.of("a", "b", "c", "d", "e", "f");
        index.add("a-decoy", tokens);
        index.add("z-source", tokens);
        assertTrue(index.query(tokens, 1, 1).stream().noneMatch(c -> c.docId().equals("z-source")));
        assertTrue(index.query(tokens, 1, 10).stream().anyMatch(c -> c.docId().equals("z-source")));
    }

    @Test void oneInsertedSeparatorCanBreakTheSingleRunCertificate() {
        List<String> source = new ArrayList<>();
        for (int i = 0; i < 17; i++) source.add("t" + i);
        List<String> copy = new ArrayList<>(source);
        copy.add(8, "junk");
        assertEquals(17, source.size());
        assertTrue(longestCommonRun(source, copy) < 17);
    }

    private int longestCommonRun(List<String> a, List<String> b) {
        int best = 0;
        for (int i = 0; i < a.size(); i++) for (int j = 0; j < b.size(); j++) {
            int length = 0;
            while (i + length < a.size() && j + length < b.size()
                    && a.get(i + length).equals(b.get(j + length))) length++;
            best = Math.max(best, length);
        }
        return best;
    }
}
