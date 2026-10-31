package shuffleguard.inject;

import shuffleguard.core.Block;
import shuffleguard.core.Document;
import java.util.List;

// One plagiarised pair with ground-truth alignment.
//
// permutation[i] = index of the original block that occupies the i-th
// structural (non-junk) position in the copy.
// Length == originalBlocks.size() when shuffle is applied.
public record InjectedPair(
        Document original,
        Document copy,
        List<Block> originalBlocks,
        int[] permutation,
        List<Integer> tokenBlockAlignment,
        RecipeParams recipe,
        long seed
) {
    public InjectedPair { originalBlocks = List.copyOf(originalBlocks); permutation = permutation.clone(); tokenBlockAlignment = List.copyOf(tokenBlockAlignment); }
}
