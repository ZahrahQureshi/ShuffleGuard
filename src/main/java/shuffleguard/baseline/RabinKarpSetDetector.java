package shuffleguard.baseline;

import shuffleguard.core.Document;
import java.util.HashSet;
import java.util.Set;

public class RabinKarpSetDetector implements Detector {
    private final int k;
    public RabinKarpSetDetector() { this(5); }
    public RabinKarpSetDetector(int k) { if(k<1)throw new IllegalArgumentException();this.k=k; }
    @Override public String name() { return "rk_kgram_set"; }
    @Override public double score(Document a,Document b) {
        if(a.tokens().equals(b.tokens()))return 1.0;
        Set<Long> fa=new HashSet<>(TokenHashes.grams(a,k));
        Set<Long> fb=new HashSet<>(TokenHashes.grams(b,k));
        return Detector.containment(fa,fb);
    }
}
