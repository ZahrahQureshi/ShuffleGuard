package shuffleguard.inject;

import shuffleguard.core.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class InjectorTest {

    static Document textDoc(String id, int n) {
        String[] words = {"the", "quick", "brown", "fox", "jumped", "over",
                "lazy", "dog", "and", "ran", "through", "forest",
                "finding", "treasure", "hidden", "beneath", "ancient", "stones"};
        Random r = new Random(42);
        List<String> toks = new ArrayList<>();
        for (int i = 0; i < n; i++) toks.add(words[r.nextInt(words.length)]);
        return new Document(id, "test.txt", toks);
    }

    @Test
    void shuffleOnlyPreservesTokenCount() {
        PlagiarismInjector inj = new PlagiarismInjector(new TextTokenizer());
        Document doc = textDoc("d1", 200);
        InjectedPair pair = inj.inject(doc, RecipeParams.shuffleOnly(), new Random(1L));
        assertEquals(doc.size(), pair.copy().size());
    }

    @Test
    void shufflePermutationIsValidBijection() {
        PlagiarismInjector inj = new PlagiarismInjector(new TextTokenizer());
        Document doc = textDoc("d2", 200);
        InjectedPair pair = inj.inject(doc, RecipeParams.shuffleOnly(), new Random(2L));
        int k = pair.originalBlocks().size();
        int[] perm = pair.permutation();
        assertEquals(k, perm.length);
        Set<Integer> seen = new HashSet<>();
        for (int p : perm) {
            assertTrue(p >= 0 && p < k, "perm value out of range: " + p);
            assertTrue(seen.add(p), "duplicate in permutation: " + p);
        }
    }

    @Test
    void junkOnlyIncreasesCopyLength() {
        PlagiarismInjector inj = new PlagiarismInjector(new TextTokenizer());
        Document doc = textDoc("d3", 200);
        InjectedPair pair = inj.inject(doc, RecipeParams.junkOnly(), new Random(3L));
        assertTrue(pair.copy().size() > doc.size());
    }

    @Test
    void renameOnlyPreservesTokenCount() {
        PlagiarismInjector inj = new PlagiarismInjector(new TextTokenizer());
        Document doc = textDoc("d4", 200);
        InjectedPair pair = inj.inject(doc, RecipeParams.renameOnly(), new Random(4L));
        assertEquals(doc.size(), pair.copy().size());
    }

    @Test
    void hardRecipeChangesCopyContent() {
        PlagiarismInjector inj = new PlagiarismInjector(new TextTokenizer());
        Document doc = textDoc("d5", 300);
        InjectedPair pair = inj.inject(doc, RecipeParams.hard(), new Random(5L));
        assertNotEquals(doc.tokens(), pair.copy().tokens());
    }

    @Test
    void deterministicGivenSameSeed() {
        PlagiarismInjector inj = new PlagiarismInjector(new TextTokenizer());
        Document doc = textDoc("d6", 150);
        InjectedPair p1 = inj.inject(doc, RecipeParams.medium(), new Random(7L));
        InjectedPair p2 = inj.inject(doc, RecipeParams.medium(), new Random(7L));
        assertEquals(p1.copy().tokens(), p2.copy().tokens());
    }

    @Test
    void emptyDocumentDoesNotCrash() {
        PlagiarismInjector inj = new PlagiarismInjector(new TextTokenizer());
        Document doc = new Document("empty", "t", List.of());
        assertDoesNotThrow(() -> inj.inject(doc, RecipeParams.hard(), new Random(9L)));
    }
}
