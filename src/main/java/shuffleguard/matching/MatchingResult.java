package shuffleguard.matching;

import java.util.List;

public record MatchingResult(List<BlockPairMatch> pairs, double totalWeight) {
    public MatchingResult {
        pairs = List.copyOf(pairs);
    }
    public int size() { return pairs.size(); }
}
