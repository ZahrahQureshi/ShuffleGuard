package shuffleguard.matching;

import org.junit.jupiter.api.Test;
import shuffleguard.core.Block;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class Level3ScorerTest {
    @Test void verifiedCoverageUsesOnlyMatchedPairsAndKeepsFingerprintFallback(){
        List<Block> source=List.of(new Block("a",0,0,2,List.of("a","b","c")),new Block("a",1,3,5,List.of("d","e","f")));
        List<Block> query=List.of(new Block("b",0,0,2,List.of("a","b","x")),new Block("b",1,3,5,List.of("z","y","x")));
        MatchingResult matching=new MatchingResult(List.of(new BlockPairMatch(0,0,.5)),.5);
        Level3Result result=Level3Scorer.score(source,query,matching);
        assertEquals(2,result.verifiedTokens());assertEquals(2.0/6.0,result.verifiedCoverage(),1e-12);
        assertEquals(.25,result.fingerprintCoverage(),1e-12);assertEquals(1,result.localRegions().size());
    }
}
