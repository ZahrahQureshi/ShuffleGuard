package shuffleguard.l1;

import shuffleguard.hashing.RandomizedRabinKarp;
import shuffleguard.hashing.TokenEncoder;
import java.util.*;

public final class Winnower {
    private final int k,window;
    private final long modulus;
    private final RandomizedRabinKarp hasher;
    private final TokenEncoder encoder;
    public Winnower(int k,int window,long modulus,long seed){
        if(k<1||window<1)throw new IllegalArgumentException("k and window must be positive");
        this.k=k;this.window=window;this.modulus=modulus;this.hasher=new RandomizedRabinKarp(modulus,seed);this.encoder=new TokenEncoder(modulus);
    }
    public int k(){return k;}
    public int window(){return window;}
    public void registerTokenId(String token,int id){encoder.register(token,id);}
    public Map<String,Integer> tokenIds(){return encoder.entries();}

    public List<Long> fingerprints(List<String> tokens){
        if(tokens.size()<k)return List.of();
        int[] symbols=new int[tokens.size()];for(int i=0;i<tokens.size();i++)symbols[i]=encoder.id(tokens.get(i));
        long[] hashes=hasher.hashAll(symbols,k);
        if(hashes.length==0)return List.of();
        List<Long> result=new ArrayList<>();ArrayDeque<Integer> min=new ArrayDeque<>();int lastSelected=-1;
        if(hashes.length<window){
            for(int i=0;i<hashes.length;i++){
                while(!min.isEmpty()&&Long.compareUnsigned(hashes[min.peekLast()],hashes[i])>=0)min.removeLast();
                min.addLast(i);
            }
            result.add(hashes[min.peekFirst()]);return List.copyOf(result);
        }
        for(int i=0;i<hashes.length;i++){
            while(!min.isEmpty()&&min.peekFirst()<=i-window)min.removeFirst();
            while(!min.isEmpty()&&Long.compareUnsigned(hashes[min.peekLast()],hashes[i])>=0)min.removeLast();
            min.addLast(i);
            if(i>=window-1){int selected=min.peekFirst();if(selected!=lastSelected){result.add(hashes[selected]);lastSelected=selected;}}
        }
        return List.copyOf(result);
    }

    public Map<Long,Integer> counts(List<String> tokens){Map<Long,Integer> counts=new HashMap<>();for(long h:fingerprints(tokens))counts.merge(h,1,Integer::sum);return counts;}

}
