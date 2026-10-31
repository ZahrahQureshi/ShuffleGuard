package shuffleguard.matching;

import shuffleguard.core.Block;
import shuffleguard.core.BlockFingerprints;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record BlockMatchGraph(int leftSize, int rightSize, List<BlockMatchEdge> edges) {
    public BlockMatchGraph {
        if (leftSize < 0 || rightSize < 0) throw new IllegalArgumentException("negative side size");
        edges = List.copyOf(edges);
        for (BlockMatchEdge edge : edges)
            if (edge.left() >= leftSize || edge.right() >= rightSize)
                throw new IllegalArgumentException("edge endpoint outside graph");
    }

    public static BlockMatchGraph fromBlocks(List<Block> left, List<Block> right,
                                             BlockFingerprints fingerprints, double threshold) {
        if (threshold < 0 || threshold > 1) throw new IllegalArgumentException("threshold outside [0,1]");
        Map<Integer, Set<Long>> a = fingerprints.fingerprints(left);
        Map<Integer, Set<Long>> b = fingerprints.fingerprints(right);
        return fromFingerprintSets(left,right,a,b,threshold);
    }

    public static BlockMatchGraph fromFingerprintSets(List<Block> left,List<Block> right,
                                                       Map<Integer,Set<Long>> a,Map<Integer,Set<Long>> b,
                                                       double threshold) {
        if (threshold < 0 || threshold > 1) throw new IllegalArgumentException("threshold outside [0,1]");
        List<BlockMatchEdge> edges = new ArrayList<>();
        for (int i = 0; i < left.size(); i++) {
            Set<Long> af = a.get(left.get(i).index());
            if (af.isEmpty()) continue;
            for (int j = 0; j < right.size(); j++) {
                Set<Long> bf = b.get(right.get(j).index());
                int common = 0;
                for (long fingerprint : af) if (bf.contains(fingerprint)) common++;
                double weight = common / (double) af.size();
                if (weight >= threshold && common > 0) edges.add(new BlockMatchEdge(i, j, weight));
            }
        }
        return new BlockMatchGraph(left.size(), right.size(), edges);
    }
}
