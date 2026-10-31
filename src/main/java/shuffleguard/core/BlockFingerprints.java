package shuffleguard.core;

import shuffleguard.l1.Winnower;
import java.util.*;

public final class BlockFingerprints {
    private final Winnower winnower;
    public BlockFingerprints(Winnower winnower){this.winnower=Objects.requireNonNull(winnower);}
    public Set<Long> fingerprints(Block block){return Set.copyOf(new HashSet<>(winnower.fingerprints(block.tokens())));}
    public Map<Integer,Set<Long>> fingerprints(List<Block> blocks){
        Map<Integer,Set<Long>> out=new LinkedHashMap<>();for(Block block:blocks)out.put(block.index(),fingerprints(block));return Collections.unmodifiableMap(out);
    }
}
