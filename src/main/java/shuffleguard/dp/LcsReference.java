package shuffleguard.dp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Full-table LCS reference used for small exact checks and benchmarks.
public final class LcsReference {
    private LcsReference() { }

    public static LcsAlignment align(List<String> left,List<String> right) {
        int n=left.size(),m=right.size();int[][] dp=new int[n+1][m+1];
        for(int i=1;i<=n;i++)for(int j=1;j<=m;j++)
            dp[i][j]=left.get(i-1).equals(right.get(j-1))?dp[i-1][j-1]+1:Math.max(dp[i-1][j],dp[i][j-1]);
        List<IndexMatch> matches=new ArrayList<>();int i=n,j=m;
        while(i>0&&j>0){
            if(left.get(i-1).equals(right.get(j-1))){matches.add(new IndexMatch(i-1,j-1));i--;j--;}
            else if(dp[i-1][j]>=dp[i][j-1])i--;else j--;
        }
        Collections.reverse(matches);
        return new LcsAlignment(matches,4L*(n+1)*(m+1));
    }
}
