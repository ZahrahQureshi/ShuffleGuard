package shuffleguard.baseline;

import shuffleguard.core.Document;
import java.util.Set;

public class MossStyleDetector implements Detector {
    private final int k, window;
    public MossStyleDetector() { this(5,4); }
    public MossStyleDetector(int k,int window) { if(k<1||window<1)throw new IllegalArgumentException();this.k=k;this.window=window; }
    @Override public String name() { return "moss_winnowing"; }
    @Override public double score(Document a,Document b) {
        if(a.tokens().equals(b.tokens()))return 1.0;
        Set<Long> fa=TokenHashes.winnow(TokenHashes.grams(a,k),window);
        Set<Long> fb=TokenHashes.winnow(TokenHashes.grams(b,k),window);
        return Detector.containment(fa,fb);
    }
}
