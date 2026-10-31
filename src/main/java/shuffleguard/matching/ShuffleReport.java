package shuffleguard.matching;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public record ShuffleReport(List<Integer> permutation, long kendallTau, int crossings) {
    public ShuffleReport { permutation=List.copyOf(permutation); }
    public static ShuffleReport from(MatchingResult matching) {
        List<BlockPairMatch> ordered=new ArrayList<>(matching.pairs());
        ordered.sort(Comparator.comparingInt(BlockPairMatch::left));
        List<Integer> permutation=ordered.stream().map(BlockPairMatch::right).toList();long inversions=0;
        for(int i=0;i<permutation.size();i++)for(int j=i+1;j<permutation.size();j++)if(permutation.get(i)>permutation.get(j))inversions++;
        return new ShuffleReport(permutation,inversions,Math.toIntExact(inversions));
    }
}
