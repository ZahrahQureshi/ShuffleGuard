package shuffleguard.experiments;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Phase10AdversaryTest {
    @Test
    void budgetCountsInsertedDeletedAndSubstitutedTokensButNotReordering() {
        List<String> original = List.of("a", "b", "b", "c");
        assertEquals(0, Phase10Adversary.changeCost(original, List.of("c", "b", "a", "b")));
        assertEquals(1, Phase10Adversary.changeCost(original, List.of("a", "b", "c", "x")));
        assertEquals(2, Phase10Adversary.changeCost(original, List.of("a", "c")));
    }

    @Test
    void preservationUsesSourceTokenMultisetOverlap() {
        assertEquals(.5, Phase10Adversary.preserved(
                List.of("a", "b", "b", "c"), List.of("b", "b", "x")), 1e-12);
    }
}
