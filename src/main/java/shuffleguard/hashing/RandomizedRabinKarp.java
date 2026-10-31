package shuffleguard.hashing;

import java.math.BigInteger;
import java.util.concurrent.ConcurrentHashMap;
import java.util.SplittableRandom;

public final class RandomizedRabinKarp {
    private static final long[] LARGE_PRIMES={1_000_000_007L,2_147_483_647L};
    private final long modulus,base;
    private final ConcurrentHashMap<Integer,Long> leadingPowers=new ConcurrentHashMap<>();

    public RandomizedRabinKarp(long seed){this(chooseLargePrime(seed),seed^0x243f6a8885a308d3L);}

    public RandomizedRabinKarp(long modulus,long seed){
        if(modulus<5||modulus>Integer.MAX_VALUE||!BigInteger.valueOf(modulus).isProbablePrime(40))throw new IllegalArgumentException("modulus must be a prime in [5, 2^31-1]");
        this.modulus=modulus;this.base=new SplittableRandom(seed).nextLong(1,modulus);
    }

    private RandomizedRabinKarp(long modulus,long base,boolean fixed){
        if(modulus<5||modulus>Integer.MAX_VALUE||!BigInteger.valueOf(modulus).isProbablePrime(40)||base<1||base>=modulus)throw new IllegalArgumentException("invalid field parameters");
        this.modulus=modulus;this.base=base;
    }

    public static RandomizedRabinKarp withBase(long modulus,long base){return new RandomizedRabinKarp(modulus,base,true);}
    public static long chooseLargePrime(long seed){return LARGE_PRIMES[new SplittableRandom(seed).nextInt(LARGE_PRIMES.length)];}
    public long modulus(){return modulus;}
    public long base(){return base;}

    public long hash(int[] symbols,int start,int length){
        if(start<0||length<0||start+length>symbols.length)throw new IndexOutOfBoundsException();
        long value=0;
        for(int i=start;i<start+length;i++)value=(value*base+symbol(symbols[i]))%modulus;
        return value;
    }

    public long[] hashAll(int[] symbols,int k){
        if(k<1||k>symbols.length)return new long[0];
        long[] hashes=new long[symbols.length-k+1];
        long value=hash(symbols,0,k),power=leadingPower(k);
        hashes[0]=value;
        for(int i=k;i<symbols.length;i++){
            long removed=(symbol(symbols[i-k])*power)%modulus;
            value=(value-removed+modulus)%modulus;
            value=(value*base+symbol(symbols[i]))%modulus;
            hashes[i-k+1]=value;
        }
        return hashes;
    }

    public long slide(long previousHash,int outgoing,int incoming,int k){
        if(k<1)throw new IllegalArgumentException("k must be positive");
        long power=leadingPower(k);
        long removed=symbol(outgoing)*power%modulus;
        return (((previousHash-removed+modulus)%modulus)*base+symbol(incoming))%modulus;
    }

    private long symbol(int value){if(value<0||value>=modulus)throw new IllegalArgumentException("symbol must be in [0, modulus)");return value;}
    private long leadingPower(int k){return leadingPowers.computeIfAbsent(k,key->{long power=1;for(int i=1;i<key;i++)power=power*base%modulus;return power;});}
}
