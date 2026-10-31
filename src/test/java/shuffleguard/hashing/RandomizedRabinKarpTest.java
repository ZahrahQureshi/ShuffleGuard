package shuffleguard.hashing;

import org.junit.jupiter.api.Test;
import shuffleguard.core.Tokenizer;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class RandomizedRabinKarpTest {
    @Test void rollingAndSlidingHashesMatchDirectRecomputationForTenThousandWindows(){
        Random random=new Random(3003L);RandomizedRabinKarp hash=new RandomizedRabinKarp(1_000_003L,3004L);
        int[] symbols=new int[700];for(int i=0;i<symbols.length;i++)symbols[i]=1+random.nextInt(900_000);
        for(int trial=0;trial<10_000;trial++){
            int k=1+random.nextInt(64),start=random.nextInt(symbols.length-k);
            long expected=hash.hash(symbols,start,k);long[] all=hash.hashAll(symbols,k);
            assertEquals(expected,all[start],"rolling array at trial "+trial);
            if(start+k<symbols.length)assertEquals(hash.hash(symbols,start+1,k),hash.slide(expected,symbols[start],symbols[start+k],k),"slide at trial "+trial);
        }
    }

    @Test void normalizerMapsRenamedIdentifiersAndHashesThemTheSame(){
        Normalizer normalizer=new Normalizer();NormalizationOptions options=NormalizationOptions.standard();
        List<String>a=normalizer.normalize("public int total = 17; return total + 1; // note",Tokenizer.Mode.CODE,options);
        List<String>b=normalizer.normalize("public int amount=99;return amount+7;/* note */",Tokenizer.Mode.CODE,options);
        assertEquals(a,b);
        int[][] ids=TokenEncoder.encodeTogether(List.of(a,b),1_000_003L);
        RandomizedRabinKarp hash=new RandomizedRabinKarp(1_000_003L,77L);
        assertArrayEquals(hash.hashAll(ids[0],3),hash.hashAll(ids[1],3));
    }

    @Test void exactDictionaryAssignsDifferentIdsToDifferentTokens(){
        TokenEncoder encoder=new TokenEncoder(1_000_003L);
        assertEquals(encoder.id("Aa"),encoder.id("Aa"));
        assertNotEquals(encoder.id("Aa"),encoder.id("BB"));
        assertEquals("Aa".hashCode(),"BB".hashCode());
        assertEquals(2,encoder.size());
    }

    @Test void normalizationOffsetsRecoverTheSameTokensAsThePipeline(){
        Normalizer normalizer=new Normalizer();String code="int renamedValue = 42; // note\nreturn renamedValue;";
        List<Normalizer.TokenSpan> spans=normalizer.normalizeWithOffsets(code,Tokenizer.Mode.CODE,NormalizationOptions.standard());
        assertEquals(normalizer.normalize(code,Tokenizer.Mode.CODE,NormalizationOptions.standard()),spans.stream().map(Normalizer.TokenSpan::token).toList());
        assertTrue(spans.stream().allMatch(span->span.start()>=0&&span.end()>span.start()&&span.end()<=code.length()));
        assertTrue(spans.stream().anyMatch(span->code.substring(span.start(),span.end()).equals("renamedValue")));
    }

    @Test void codeNormalizationPreservesKeywordsAndOperatorsAndCanKeepComments(){
        Normalizer n=new Normalizer();
        List<String> normalized=n.normalize("class Box { int count=1; // c\n count += 2; }",Tokenizer.Mode.CODE,NormalizationOptions.standard());
        assertTrue(normalized.contains("class"));assertTrue(normalized.contains("int"));assertTrue(normalized.contains("+="));assertTrue(normalized.contains("ID"));
        NormalizationOptions raw=new NormalizationOptions(false,false,false,false,false,false);
        List<String> withComments=n.normalize("class Box { // c\n }",Tokenizer.Mode.CODE,raw);
        assertTrue(withComments.stream().anyMatch(x->x.startsWith("COMMENT:")));
        assertTrue(withComments.contains("WS"));
    }

    @Test void doubleHashUsesTwoBasesAndSlidesBothHashes(){
        DoubleRabinKarp hash=new DoubleRabinKarp(1009,15);int[] symbols={1,4,7,10,12};
        HashPair first=hash.hash(symbols,0,3);
        assertEquals(hash.hash(symbols,1,3),hash.slide(first,1,10,3));
        assertNotEquals(hash.firstBase(),hash.secondBase());
    }
}
