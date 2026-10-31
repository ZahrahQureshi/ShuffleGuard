package shuffleguard.baseline;

import shuffleguard.core.Document;
import java.util.*;

public interface Detector {
    String name();
    double score(Document a, Document b);

    default List<RankedMatch> query(Document doc, List<Document> db) {
        List<RankedMatch> ranked = new ArrayList<>(db.size());
        for (Document candidate : db) ranked.add(new RankedMatch(candidate, score(doc, candidate)));
        ranked.sort(Comparator.comparingDouble(RankedMatch::score).reversed()
                .thenComparing(x -> x.document().id()));
        return ranked;
    }

    static double containment(Set<Long> a, Set<Long> b) {
        if (a.isEmpty()) return 0.0;
        int shared = 0;
        for (long fingerprint : a) if (b.contains(fingerprint)) shared++;
        return (double) shared / a.size();
    }
}
