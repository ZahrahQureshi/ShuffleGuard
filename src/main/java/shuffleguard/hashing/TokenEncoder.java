package shuffleguard.hashing;

import java.util.*;

// Assigns one collision-free field symbol per token across a comparison set.
public final class TokenEncoder {
    private TokenEncoder() {}

    public static int[][] encodeTogether(List<List<String>> sequences,long modulus){
        TreeSet<String> vocabulary=new TreeSet<>();for(List<String> sequence:sequences)vocabulary.addAll(sequence);
        if(vocabulary.size()>=modulus)throw new IllegalArgumentException("token vocabulary must fit below the modulus");
        Map<String,Integer> ids=new HashMap<>();int next=1;for(String token:vocabulary)ids.put(token,next++);
        int[][] out=new int[sequences.size()][];
        for(int i=0;i<sequences.size();i++){List<String> sequence=sequences.get(i);out[i]=new int[sequence.size()];for(int j=0;j<sequence.size();j++)out[i][j]=ids.get(sequence.get(j));}
        return out;
    }
}
