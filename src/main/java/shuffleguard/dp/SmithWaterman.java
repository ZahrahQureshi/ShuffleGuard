package shuffleguard.dp;

import java.util.List;

// Local alignment with match +2, mismatch -1, and gap -1.
public final class SmithWaterman {
    private static final byte DIAGONAL=1,UP=2,LEFT=3;
    private SmithWaterman() { }

    public static LocalAlignmentResult align(List<String> left,List<String> right) {
        int n=left.size(),m=right.size();int[][] previous=new int[n+1][m+1];byte[][] direction=new byte[n+1][m+1];
        int best=0,bestI=0,bestJ=0;
        for(int i=1;i<=n;i++)for(int j=1;j<=m;j++){
            int diag=previous[i-1][j-1]+(left.get(i-1).equals(right.get(j-1))?2:-1);
            int up=previous[i-1][j]-1,side=previous[i][j-1]-1;int value=0;byte dir=0;
            if(diag>value){value=diag;dir=DIAGONAL;}if(up>value){value=up;dir=UP;}if(side>value){value=side;dir=LEFT;}
            previous[i][j]=value;direction[i][j]=dir;if(value>best){best=value;bestI=i;bestJ=j;}
        }
        int i=bestI,j=bestJ,matches=0;while(i>0&&j>0&&direction[i][j]!=0){byte dir=direction[i][j];if(dir==DIAGONAL){if(left.get(i-1).equals(right.get(j-1)))matches++;i--;j--;}else if(dir==UP)i--;else j--;}
        return new LocalAlignmentResult(best,i,bestI,j,bestJ,matches);
    }
}
