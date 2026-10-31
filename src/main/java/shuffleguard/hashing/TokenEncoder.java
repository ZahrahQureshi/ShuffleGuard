package shuffleguard.hashing;

import java.util.*;

// Assigns stable, distinct field symbols within this encoder's vocabulary.
public final class TokenEncoder {
    private final long modulus;
    private final Map<String, Integer> ids = new HashMap<>();
    private int next = 1;

    public TokenEncoder(long modulus) {
        if (modulus < 5 || modulus > Integer.MAX_VALUE)
            throw new IllegalArgumentException("modulus outside supported range");
        this.modulus = modulus;
    }

    public synchronized int id(String token) {
        Objects.requireNonNull(token);
        Integer existing = ids.get(token);
        if (existing != null) return existing;
        if (next >= modulus) throw new IllegalStateException("token vocabulary exceeds field symbols");
        int assigned = next++;
        ids.put(token, assigned);
        return assigned;
    }

    public synchronized int size() { return ids.size(); }

    public synchronized void register(String token, int id) {
        Objects.requireNonNull(token);
        if (id < 1 || id >= modulus) throw new IllegalArgumentException("ID outside field symbols");
        Integer oldId = ids.get(token);
        if (oldId != null && oldId != id) throw new IllegalArgumentException("token already has another ID");
        if (ids.entrySet().stream().anyMatch(e -> e.getValue() == id && !e.getKey().equals(token)))
            throw new IllegalArgumentException("ID already belongs to another token");
        ids.put(token, id);
        next = Math.max(next, id + 1);
    }

    public synchronized Map<String, Integer> entries() { return Map.copyOf(ids); }

    public static int[][] encodeTogether(List<List<String>> sequences,long modulus){
        TreeSet<String> vocabulary=new TreeSet<>();for(List<String> sequence:sequences)vocabulary.addAll(sequence);
        if(vocabulary.size()>=modulus)throw new IllegalArgumentException("token vocabulary must fit below the modulus");
        Map<String,Integer> ids=new HashMap<>();int next=1;for(String token:vocabulary)ids.put(token,next++);
        int[][] out=new int[sequences.size()][];
        for(int i=0;i<sequences.size();i++){List<String> sequence=sequences.get(i);out[i]=new int[sequence.size()];for(int j=0;j<sequence.size();j++)out[i][j]=ids.get(sequence.get(j));}
        return out;
    }
}
