package shuffleguard.dp;

import java.util.ArrayList;
import java.util.List;

// Hirschberg alignment recovery with two rolling rows at each split.
public final class HirschbergLcs {
    private static final class Workspace { long peakBytes; }
    private HirschbergLcs() { }

    public static LcsAlignment align(List<String> left,List<String> right) {
        Workspace workspace=new Workspace();List<IndexMatch> matches;
        if(right.size()<=left.size())matches=solve(left,0,left.size(),right,0,right.size(),workspace);
        else {
            List<IndexMatch> swapped=solve(right,0,right.size(),left,0,left.size(),workspace);
            matches=new ArrayList<>(swapped.size());for(IndexMatch p:swapped)matches.add(new IndexMatch(p.right(),p.left()));
        }
        return new LcsAlignment(matches,workspace.peakBytes);
    }

    private static List<IndexMatch> solve(List<String> a,int a0,int a1,List<String> b,int b0,int b1,Workspace workspace) {
        int an=a1-a0,bn=b1-b0;List<IndexMatch> out=new ArrayList<>();
        if(an==0||bn==0)return out;
        if(an==1){for(int j=b0;j<b1;j++)if(a.get(a0).equals(b.get(j))){out.add(new IndexMatch(a0,j));break;}return out;}
        if(bn==1){for(int i=a0;i<a1;i++)if(a.get(i).equals(b.get(b0))){out.add(new IndexMatch(i,b0));break;}return out;}
        int amid=a0+an/2;int split=splitPoint(a,a0,amid,a1,b,b0,b1,workspace);
        out.addAll(solve(a,a0,amid,b,b0,b0+split,workspace));
        out.addAll(solve(a,amid,a1,b,b0+split,b1,workspace));
        return out;
    }

    private static int splitPoint(List<String> a,int a0,int amid,int a1,List<String> b,int b0,int b1,Workspace workspace) {
        int width=b1-b0;workspace.peakBytes=Math.max(workspace.peakBytes,8L*(width+1));
        int[] forward=rowForward(a,a0,amid,b,b0,b1);int[] backward=rowBackward(a,amid,a1,b,b0,b1);
        int best=-1,split=0;for(int k=0;k<=width;k++){int score=forward[k]+backward[k];if(score>best){best=score;split=k;}}
        return split;
    }

    private static int[] rowForward(List<String> a,int a0,int a1,List<String> b,int b0,int b1) {
        int width=b1-b0;int[] row=new int[width+1];
        for(int i=a0;i<a1;i++){int diagonal=0;for(int j=1;j<=width;j++){int old=row[j];row[j]=a.get(i).equals(b.get(b0+j-1))?diagonal+1:Math.max(row[j],row[j-1]);diagonal=old;}}
        return row;
    }

    private static int[] rowBackward(List<String> a,int a0,int a1,List<String> b,int b0,int b1) {
        int width=b1-b0;int[] row=new int[width+1];
        for(int i=a1-1;i>=a0;i--){int diagonal=0;for(int j=width-1;j>=0;j--){int old=row[j];row[j]=a.get(i).equals(b.get(b0+j))?diagonal+1:Math.max(row[j],row[j+1]);diagonal=old;}}
        return row;
    }
}
