package shuffleguard.l1;

import java.nio.charset.StandardCharsets;
import java.util.*;

public final class InvertedFingerprintIndex {
    private final Winnower winnower;
    private record Posting(int documentOrdinal,int count) {}
    private final Map<Long,List<Posting>> postings=new HashMap<>();
    private final Map<String,Integer> ordinals=new HashMap<>();
    private final List<String> docIds=new ArrayList<>();

    public InvertedFingerprintIndex(Winnower winnower){this.winnower=Objects.requireNonNull(winnower);}

    public void add(String docId,List<String> tokens){
        if(ordinals.containsKey(docId))throw new IllegalArgumentException("duplicate doc id: "+docId);
        int ordinal=docIds.size();ordinals.put(docId,ordinal);docIds.add(docId);
        Map<Long,Integer> counts=winnower.counts(tokens);
        for(var entry:counts.entrySet())postings.computeIfAbsent(entry.getKey(),k->new ArrayList<>()).add(new Posting(ordinal,entry.getValue()));
    }

    public List<Candidate> query(List<String> tokens,int threshold,int topC){
        if(threshold<1||topC<1)throw new IllegalArgumentException("threshold and topC must be positive");
        Map<Long,Integer> queryCounts=winnower.counts(tokens);Map<Integer,Integer> shared=new HashMap<>();
        for(var entry:queryCounts.entrySet()){
            List<Posting> docs=postings.get(entry.getKey());if(docs==null)continue;
            for(Posting doc:docs)shared.merge(doc.documentOrdinal(),Math.min(entry.getValue(),doc.count()),Integer::sum);
        }
        List<Candidate> result=new ArrayList<>();
        for(var entry:shared.entrySet())if(entry.getValue()>=threshold)result.add(new Candidate(docIds.get(entry.getKey()),entry.getValue()));
        result.sort(Comparator.comparingInt(Candidate::sharedFingerprints).reversed().thenComparing(Candidate::docId));
        if(result.size()>topC)return List.copyOf(result.subList(0,topC));
        return List.copyOf(result);
    }

    public int documentCount(){return docIds.size();}
    public int fingerprintCount(){return postings.size();}
    public long postingCount(){long n=0;for(List<Posting> docs:postings.values())n+=docs.size();return n;}
    public Set<String> docIds(){return Collections.unmodifiableSet(ordinals.keySet());}
    public long estimatedSizeBytes(){
        long bytes=16L*postings.size();for(List<Posting> docs:postings.values())bytes+=8L*docs.size();for(String id:docIds)bytes+=id.getBytes(StandardCharsets.UTF_8).length;
        return bytes;
    }
}
