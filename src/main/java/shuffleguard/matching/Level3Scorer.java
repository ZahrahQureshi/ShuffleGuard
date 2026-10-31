package shuffleguard.matching;

import java.util.ArrayList;
import java.util.List;
import shuffleguard.core.Block;
import shuffleguard.dp.HirschbergLcs;
import shuffleguard.dp.LocalAlignmentResult;
import shuffleguard.dp.SmithWaterman;

public final class Level3Scorer {
    private Level3Scorer() { }

    public static Level3Result score(List<Block> source,List<Block> query,MatchingResult matching) {
        int sourceTokens=source.stream().mapToInt(Block::size).sum();int exact=0;List<LocalAlignmentResult> regions=new ArrayList<>();
        for(BlockPairMatch pair:matching.pairs()){
            List<String> a=source.get(pair.left()).tokens(),b=query.get(pair.right()).tokens();
            exact+=HirschbergLcs.align(a,b).length();regions.add(SmithWaterman.align(a,b));
        }
        double verified=sourceTokens==0?0:exact/(double)sourceTokens;
        return new Level3Result(verified,BlockCoverage.score(source,matching),exact,sourceTokens,regions);
    }
}
