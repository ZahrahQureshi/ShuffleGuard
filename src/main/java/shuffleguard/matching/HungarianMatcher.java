package shuffleguard.matching;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class HungarianMatcher implements BlockMatcher {
    @Override public String name() { return "hungarian"; }
    @Override public MatchingResult match(BlockMatchGraph graph) {
        int n=Math.max(graph.leftSize(),graph.rightSize());if(n==0)return new MatchingResult(List.of(),0);
        double[][] weight=new double[n][n];
        for(BlockMatchEdge edge:graph.edges())weight[edge.left()][edge.right()]=edge.weight();
        double[] u=new double[n+1],v=new double[n+1];int[] p=new int[n+1],way=new int[n+1];
        for(int i=1;i<=n;i++){
            p[0]=i;int j0=0;double[] minv=new double[n+1];Arrays.fill(minv,Double.POSITIVE_INFINITY);boolean[] used=new boolean[n+1];
            do{used[j0]=true;int i0=p[j0],j1=0;double delta=Double.POSITIVE_INFINITY;
                for(int j=1;j<=n;j++)if(!used[j]){double cur=-weight[i0-1][j-1]-u[i0]-v[j];if(cur<minv[j]){minv[j]=cur;way[j]=j0;}if(minv[j]<delta){delta=minv[j];j1=j;}}
                for(int j=0;j<=n;j++)if(used[j]){u[p[j]]+=delta;v[j]-=delta;}else minv[j]-=delta;j0=j1;
            }while(p[j0]!=0);
            do{int j1=way[j0];p[j0]=p[j1];j0=j1;}while(j0!=0);
        }
        List<BlockPairMatch> pairs=new ArrayList<>();double total=0;
        for(int j=1;j<=n;j++){int i=p[j]-1,right=j-1;if(i>=0&&i<graph.leftSize()&&right<graph.rightSize()&&weight[i][right]>0){pairs.add(new BlockPairMatch(i,right,weight[i][right]));total+=weight[i][right];}}
        return new MatchingResult(pairs,total);
    }
}
