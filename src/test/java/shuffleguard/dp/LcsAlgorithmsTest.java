package shuffleguard.dp;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class LcsAlgorithmsTest {
    @Test void hirschbergMatchesReferenceAndReturnsValidSubsequenceOn1000Pairs(){
        Random random=new Random(72026);
        for(int trial=0;trial<1000;trial++){
            List<String> a=randomTokens(random,random.nextInt(41)),b=randomTokens(random,random.nextInt(41));
            LcsAlignment reference=LcsReference.align(a,b),linear=HirschbergLcs.align(a,b);
            assertEquals(reference.length(),linear.length(),"trial "+trial);
            int lastA=-1,lastB=-1;
            for(IndexMatch match:linear.matches()){
                assertTrue(match.left()>lastA&&match.right()>lastB,"alignment order at trial "+trial);
                assertEquals(a.get(match.left()),b.get(match.right()),"matched token at trial "+trial);
                lastA=match.left();lastB=match.right();
            }
            assertTrue(linear.peakWorkspaceBytes()<=8L*(Math.min(a.size(),b.size())+1));
        }
    }

    @Test void smithWatermanFindsCopiedRegionWithInternalEdit(){
        List<String> a=List.of("noise","red","green","blue","gold","silver","tail");
        List<String> b=List.of("start","red","green","blue","x","silver","finish");
        LocalAlignmentResult result=SmithWaterman.align(a,b);
        assertTrue(result.score()>0);assertTrue(result.matchedTokens()>=4);
        assertEquals("red",a.get(result.leftStart()));assertEquals("red",b.get(result.rightStart()));
    }

    private List<String> randomTokens(Random random,int size){List<String> out=new ArrayList<>(size);for(int i=0;i<size;i++)out.add("t"+random.nextInt(9));return out;}
}
