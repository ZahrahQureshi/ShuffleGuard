package shuffleguard.matching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class GreedyMatcher implements BlockMatcher {
    @Override public String name() { return "greedy"; }
    @Override public MatchingResult match(BlockMatchGraph graph) {
        List<BlockMatchEdge> edges = new ArrayList<>(graph.edges());
        edges.sort(Comparator.comparingDouble(BlockMatchEdge::weight).reversed()
                .thenComparingInt(BlockMatchEdge::left).thenComparingInt(BlockMatchEdge::right));
        Set<Integer> left = new HashSet<>(), right = new HashSet<>();
        List<BlockPairMatch> pairs = new ArrayList<>(); double total = 0;
        for (BlockMatchEdge edge : edges) if (left.add(edge.left())) {
            if (right.add(edge.right())) { pairs.add(new BlockPairMatch(edge.left(), edge.right(), edge.weight())); total += edge.weight(); }
            else left.remove(edge.left());
        }
        return new MatchingResult(pairs, total);
    }
}
