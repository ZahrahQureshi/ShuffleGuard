package shuffleguard.l1;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class WinnowerTest {
    @Test void plantedSharedRunsAlwaysShareFingerprint(){
        int k=5,w=4,run=k+w-1;Winnower win=new Winnower(k,w,1_000_003,4004L);Random random=new Random(4005L);
        for(int trial=0;trial<5000;trial++){
            List<String> shared=new ArrayList<>();for(int i=0;i<run;i++)shared.add("common"+trial+"_"+i);
            List<String>a=withRandomEnds(random,shared),b=withRandomEnds(random,shared);
            Set<Long> fa=new HashSet<>(win.fingerprints(a)),fb=new HashSet<>(win.fingerprints(b));fa.retainAll(fb);
            assertFalse(fa.isEmpty(),"counterexample at trial "+trial);
        }
    }

    @Test void indexCountsSharedFingerprintsAndReturnsTopC(){
        Winnower w=new Winnower(2,2,1009,55L);InvertedFingerprintIndex index=new InvertedFingerprintIndex(w);
        List<String> source=List.of("a","b","c","d","e","f");index.add("source",source);index.add("other",List.of("x","y","z","u","v"));
        List<Candidate> all=index.query(source,1,10);assertEquals("source",all.get(0).docId());
        assertEquals(1,index.query(source,1,1).size());
        assertEquals(2,index.documentCount());assertTrue(index.postingCount()>=index.fingerprintCount());assertTrue(index.estimatedSizeBytes()>0);
    }

    @Test void minimumTiesChooseTheRightmostKGram(){
        Winnower w=new Winnower(2,3,1009,9L);List<Long> selected=w.fingerprints(List.of("x","x","x","x","x"));
        assertEquals(2,selected.size());
        assertEquals(selected.get(0),selected.get(1));
    }

    private List<String> withRandomEnds(Random r,List<String> shared){
        List<String> out=new ArrayList<>();int left=r.nextInt(20),right=r.nextInt(20);
        for(int i=0;i<left;i++)out.add("pre"+r.nextInt());out.addAll(shared);
        for(int i=0;i<right;i++)out.add("post"+r.nextInt());return out;
    }
}
