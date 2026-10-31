package shuffleguard.corpus;

import shuffleguard.core.Document;
import java.util.*;

// Splits a document list into three disjoint partitions:
//   indexDocs  -- 60% -- stored in the plagiarism-detector's index
//   posSources -- 20% -- originals used to generate positive injected pairs
//   negQuery   -- 20% -- genuine (non-copied) query documents
//
// The split is deterministic given the seed. No document appears in
// more than one partition (no index / query leakage).
public class CorpusSplit {

    public final List<Document> indexDocs;
    public final List<Document> posSources;
    public final List<Document> negQuery;

    public CorpusSplit(List<Document> all, long seed) {
        List<Document> shuffled = new ArrayList<>(all);
        Collections.shuffle(shuffled, new Random(seed));

        int n   = shuffled.size();
        int i60 = n >= 3 ? Math.max(1, Math.min(n - 2, (int) Math.floor(n * 0.60))) : (int) Math.round(n * 0.60);
        int i80 = n >= 3 ? Math.max(i60 + 1, Math.min(n - 1, (int) Math.floor(n * 0.80))) : (int) Math.round(n * 0.80);

        this.indexDocs  = Collections.unmodifiableList(shuffled.subList(0,   i60));
        this.posSources = Collections.unmodifiableList(shuffled.subList(i60, i80));
        this.negQuery   = Collections.unmodifiableList(shuffled.subList(i80, n));
    }

    // True iff no document id appears in more than one partition.
    public boolean noLeakage() {
        Set<String> seen = new HashSet<>();
        for (Document d : indexDocs)  seen.add(d.id());
        for (Document d : posSources) if (!seen.add(d.id())) return false;
        for (Document d : negQuery)   if (!seen.add(d.id())) return false;
        return true;
    }

    public int totalSize() {
        return indexDocs.size() + posSources.size() + negQuery.size();
    }
}
