package shuffleguard.baseline;

import org.junit.jupiter.api.Test;
import shuffleguard.core.Document;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BaselineDetectorTest {
    private final List<Detector> detectors=List.of(new PlainLcsDetector(),new MossStyleDetector(),
            new GreedyStringTilingDetector(),new RabinKarpSetDetector());
    private Document doc(String id,String... tokens){return new Document(id,"test",List.of(tokens));}

    @Test void identicalAndDisjointCases(){
        Document a=doc("a","alpha","beta","gamma","delta","epsilon","zeta","eta","theta");
        Document same=doc("same","alpha","beta","gamma","delta","epsilon","zeta","eta","theta");
        Document other=doc("other","one","two","three","four","five","six","seven","eight");
        for(Detector d:detectors){assertEquals(1.0,d.score(a,same),d.name());assertEquals(0.0,d.score(a,other),0.01,d.name());}
    }

    @Test void lcsFallsWhenHalfTheDocumentIsShuffled(){
        List<String> first=List.of("a","b","c","d","e","f","g","h","i","j");
        List<String> second=List.of("k","l","m","n","o","p","q","r","s","t");
        List<String> shuffled=new ArrayList<>(second);shuffled.addAll(first);
        List<String> original=new ArrayList<>(first);original.addAll(second);
        assertTrue(new PlainLcsDetector().score(new Document("a","",original),new Document("b","",shuffled))<0.6);
    }

    @Test void lcsMatchesBruteForceOnSeededRandomPairs(){
        Random random=new Random(2002L);PlainLcsDetector lcs=new PlainLcsDetector();
        for(int trial=0;trial<200;trial++){
            List<String>a=randomTokens(random,random.nextInt(12));List<String>b=randomTokens(random,random.nextInt(12));
            int expected=brute(a,b);double actual=lcs.score(new Document("a","",a),new Document("b","",b));
            double normalized=a.isEmpty()? (b.isEmpty()?1.0:0.0):(double)expected/a.size();
            assertEquals(normalized,actual,1e-12,"trial "+trial);
        }
    }

    @Test void queryReturnsDescendingScores(){
        Detector d=new PlainLcsDetector();Document query=doc("q","a","b","c");
        List<RankedMatch> ranked=d.query(query,List.of(doc("low","x","y","z"),doc("high","a","b","c")));
        assertEquals("high",ranked.get(0).document().id());
        assertTrue(ranked.get(0).score()>=ranked.get(1).score());
    }

    private List<String> randomTokens(Random r,int n){List<String> out=new ArrayList<>();for(int i=0;i<n;i++)out.add("t"+r.nextInt(5));return out;}
    private int brute(List<String>a,List<String>b){
        int best=0;
        for(int mask=0;mask<(1<<a.size());mask++){
            int length=Integer.bitCount(mask);if(length<=best)continue;
            int j=0;boolean matches=true;
            for(int i=0;i<a.size()&&matches;i++)if((mask&(1<<i))!=0){
                while(j<b.size()&&!a.get(i).equals(b.get(j)))j++;
                if(j==b.size())matches=false;else j++;
            }
            if(matches)best=length;
        }
        return best;
    }
}
