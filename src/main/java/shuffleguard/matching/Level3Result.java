package shuffleguard.matching;

import java.util.List;
import shuffleguard.dp.LocalAlignmentResult;

public record Level3Result(double verifiedCoverage,double fingerprintCoverage,int verifiedTokens,
                           int sourceTokens,List<LocalAlignmentResult> localRegions) {
    public Level3Result { localRegions=List.copyOf(localRegions); }
}
