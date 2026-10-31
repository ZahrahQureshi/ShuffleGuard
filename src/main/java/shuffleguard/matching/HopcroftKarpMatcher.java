package shuffleguard.matching;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class HopcroftKarpMatcher implements BlockMatcher {
    private static final int INF = Integer.MAX_VALUE;
    @Override public String name() { return "hopcroft_karp"; }

    @Override public MatchingResult match(BlockMatchGraph graph) {
        List<List<BlockMatchEdge>> adj = new ArrayList<>();
        for (int i=0;i<graph.leftSize();i++) adj.add(new ArrayList<>());
        for (BlockMatchEdge edge : graph.edges()) adj.get(edge.left()).add(edge);
        int[] pairLeft=new int[graph.leftSize()],pairRight=new int[graph.rightSize()],distance=new int[graph.leftSize()];
        Arrays.fill(pairLeft,-1);Arrays.fill(pairRight,-1);
        int[] shortest={INF};
        while (bfs(adj,pairLeft,pairRight,distance,shortest))
            for(int u=0;u<pairLeft.length;u++)if(pairLeft[u]<0)dfs(u,adj,pairLeft,pairRight,distance,shortest[0]);
        List<BlockPairMatch> pairs=new ArrayList<>();double total=0;
        for(int u=0;u<pairLeft.length;u++)if(pairLeft[u]>=0){int v=pairLeft[u];double weight=weight(adj.get(u),v);pairs.add(new BlockPairMatch(u,v,weight));total+=weight;}
        return new MatchingResult(pairs,total);
    }

    private boolean bfs(List<List<BlockMatchEdge>> adj,int[] pl,int[] pr,int[] dist,int[] shortest){
        ArrayDeque<Integer> queue=new ArrayDeque<>();Arrays.fill(dist,INF);
        for(int u=0;u<pl.length;u++)if(pl[u]<0){dist[u]=0;queue.add(u);}
        shortest[0]=INF;
        while(!queue.isEmpty()){int u=queue.remove();if(dist[u]>=shortest[0])continue;for(BlockMatchEdge edge:adj.get(u)){int mate=pr[edge.right()];if(mate<0)shortest[0]=dist[u]+1;else if(dist[u]+1<shortest[0]&&dist[mate]==INF){dist[mate]=dist[u]+1;queue.add(mate);}}}
        return shortest[0]!=INF;
    }
    private boolean dfs(int u,List<List<BlockMatchEdge>> adj,int[] pl,int[] pr,int[] dist,int shortest){
        for(BlockMatchEdge edge:adj.get(u)){int v=edge.right(),mate=pr[v];
            if(mate<0&&dist[u]+1==shortest||mate>=0&&dist[mate]==dist[u]+1&&dfs(mate,adj,pl,pr,dist,shortest)){pl[u]=v;pr[v]=u;return true;}}
        dist[u]=INF;return false;
    }
    private double weight(List<BlockMatchEdge> edges,int right){for(BlockMatchEdge edge:edges)if(edge.right()==right)return edge.weight();throw new IllegalStateException();}
}
