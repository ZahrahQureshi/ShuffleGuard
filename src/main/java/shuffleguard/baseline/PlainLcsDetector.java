package shuffleguard.baseline;

import shuffleguard.core.Document;
import java.util.List;

public class PlainLcsDetector implements Detector {
    @Override public String name() { return "plain_lcs"; }

    @Override public double score(Document a, Document b) {
        List<String> x = a.tokens(), y = b.tokens();
        if (x.equals(y)) return 1.0;
        if (x.isEmpty()) return 0.0;
        if (y.size() > x.size()) { List<String> swap=x; x=y; y=swap; }
        int[] prev = new int[y.size()+1];
        int[] curr = new int[y.size()+1];
        for (String token : x) {
            for (int j=1;j<=y.size();j++)
                curr[j] = token.equals(y.get(j-1)) ? prev[j-1]+1 : Math.max(prev[j],curr[j-1]);
            int[] tmp=prev; prev=curr; curr=tmp;
            java.util.Arrays.fill(curr,0);
        }
        return (double)prev[y.size()] / a.size();
    }
}
