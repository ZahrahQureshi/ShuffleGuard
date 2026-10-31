package shuffleguard.matching;

import shuffleguard.core.Block;
import java.util.List;

public final class BlockCoverage {
    private BlockCoverage() { }
    public static double score(List<Block> source, MatchingResult matching) {
        int length=source.stream().mapToInt(Block::size).sum();if(length==0)return 0;
        double covered=0;for(BlockPairMatch pair:matching.pairs())covered+=pair.weight()*source.get(pair.left()).size();
        return covered/length;
    }
}
