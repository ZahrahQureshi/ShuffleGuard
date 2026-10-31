package shuffleguard.matching;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class MatchingTest {
    @Test void randomizedTinyGraphsAgreeWithBruteForceAndGreedyBound() {
        Random random=new Random(62026);BlockMatcher greedy=new GreedyMatcher(),hungarian=new HungarianMatcher(),hk=new HopcroftKarpMatcher();
        for(int trial=0;trial<300;trial++){
            int left=1+random.nextInt(5),right=1+random.nextInt(5);List<BlockMatchEdge> edges=new ArrayList<>();
            for(int i=0;i<left;i++)for(int j=0;j<right;j++)if(random.nextDouble()<.58)edges.add(new BlockMatchEdge(i,j,(1+random.nextInt(10))/10.0));
            BlockMatchGraph graph=new BlockMatchGraph(left,right,edges);double optimum=brute(graph,0,0);
            assertEquals(optimum,hungarian.match(graph).totalWeight(),1e-9,"Hungarian trial "+trial);
            assertTrue(greedy.match(graph).totalWeight()+1e-9>=.5*optimum,"greedy trial "+trial);
            List<BlockMatchEdge> unweighted=new ArrayList<>();for(BlockMatchEdge e:edges)unweighted.add(new BlockMatchEdge(e.left(),e.right(),1));
            BlockMatchGraph plain=new BlockMatchGraph(left,right,unweighted);
            assertEquals(hungarian.match(plain).size(),hk.match(plain).size(),"Hopcroft-Karp trial "+trial);
        }
    }

    @Test void shuffleReportRecoversKnownPermutationKendallTau() {
        int[] permutation={2,0,3,1};List<BlockPairMatch> pairs=new ArrayList<>();
        for(int i=0;i<permutation.length;i++)pairs.add(new BlockPairMatch(i,permutation[i],1));
        ShuffleReport report=ShuffleReport.from(new MatchingResult(pairs,4));
        assertEquals(List.of(2,0,3,1),report.permutation());assertEquals(3,report.kendallTau());assertEquals(3,report.crossings());
    }

    @Test void greedyRatioCanApproachOneHalf() {
        double eps=1e-4;BlockMatchGraph graph=new BlockMatchGraph(2,2,List.of(
                new BlockMatchEdge(0,0,1),new BlockMatchEdge(0,1,1-eps),new BlockMatchEdge(1,0,1-eps)));
        double ratio=new GreedyMatcher().match(graph).totalWeight()/new HungarianMatcher().match(graph).totalWeight();
        assertTrue(ratio>=.5&&ratio<.501);
    }

    private double brute(BlockMatchGraph graph,int left,int usedRight){
        if(left==graph.leftSize())return 0;double best=brute(graph,left+1,usedRight);
        for(BlockMatchEdge edge:graph.edges())if(edge.left()==left&&(usedRight&(1<<edge.right()))==0)
            best=Math.max(best,edge.weight()+brute(graph,left+1,usedRight|(1<<edge.right())));
        return best;
    }
}
