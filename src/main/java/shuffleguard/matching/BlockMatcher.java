package shuffleguard.matching;

public interface BlockMatcher {
    String name();
    MatchingResult match(BlockMatchGraph graph);
}
