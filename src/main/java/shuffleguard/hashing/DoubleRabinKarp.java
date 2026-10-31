package shuffleguard.hashing;

public final class DoubleRabinKarp {
    private final RandomizedRabinKarp first,second;
    public DoubleRabinKarp(long seed){this(RandomizedRabinKarp.chooseLargePrime(seed),seed);}
    public DoubleRabinKarp(long modulus,long seed){
        first=new RandomizedRabinKarp(modulus,seed);
        second=new RandomizedRabinKarp(modulus,seed^0x9e3779b97f4a7c15L);
    }
    public HashPair hash(int[] symbols,int start,int k){return new HashPair(first.hash(symbols,start,k),second.hash(symbols,start,k));}
    public HashPair slide(HashPair previous,int outgoing,int incoming,int k){
        return new HashPair(first.slide(previous.first(),outgoing,incoming,k),second.slide(previous.second(),outgoing,incoming,k));
    }
    public long firstBase(){return first.base();}
    public long secondBase(){return second.base();}
    public long modulus(){return first.modulus();}
}
