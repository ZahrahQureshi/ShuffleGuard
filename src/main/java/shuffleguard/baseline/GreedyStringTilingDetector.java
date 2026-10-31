package shuffleguard.baseline;

import shuffleguard.core.Document;
import java.util.*;

public class GreedyStringTilingDetector implements Detector {
    private final int minMatch;
    public GreedyStringTilingDetector() { this(8); }
    public GreedyStringTilingDetector(int minMatch) { if(minMatch<1)throw new IllegalArgumentException();this.minMatch=minMatch; }
    @Override public String name() { return "greedy_string_tiling"; }

    @Override public double score(Document a,Document b) {
        List<String> x=a.tokens(), y=b.tokens();
        if(x.equals(y))return 1.0;
        if(x.isEmpty())return 0.0;
        boolean[] markedX=new boolean[x.size()],markedY=new boolean[y.size()];
        int total=0;
        while(true){
            int max=minMatch;
            List<int[]> tiles=new ArrayList<>();
            for(int i=0;i<x.size();i++)if(!markedX[i]){
                for(int j=0;j<y.size();j++)if(!markedY[j]){
                    int len=0;
                    while(i+len<x.size()&&j+len<y.size()&&!markedX[i+len]&&!markedY[j+len]
                            &&x.get(i+len).equals(y.get(j+len)))len++;
                    if(len<minMatch)continue;
                    if(len>max){max=len;tiles.clear();}
                    if(len==max)tiles.add(new int[]{i,j,len});
                }
            }
            if(tiles.isEmpty())break;
            boolean markedAny=false;
            for(int[] tile:tiles){
                int i=tile[0],j=tile[1],len=tile[2];
                boolean free=true;
                for(int z=0;z<len;z++)if(markedX[i+z]||markedY[j+z]){free=false;break;}
                if(!free)continue;
                for(int z=0;z<len;z++){markedX[i+z]=true;markedY[j+z]=true;}
                total+=len;markedAny=true;
            }
            if(!markedAny)break;
        }
        return (double)total/a.size();
    }
}
