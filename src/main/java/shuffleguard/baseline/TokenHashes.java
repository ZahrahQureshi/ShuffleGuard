package shuffleguard.baseline;

import shuffleguard.core.Document;
import java.util.*;

final class TokenHashes {
    private TokenHashes() {}

    static List<Long> grams(Document doc, int k) {
        List<String> t=doc.tokens();
        List<Long> out=new ArrayList<>(Math.max(0,t.size()-k+1));
        if(t.size()<k)return out;
        long power=1;
        for(int i=0;i<k;i++)power*=31;
        long hash=0;
        for(int i=0;i<t.size();i++){
            hash=hash*31+tokenHash(t.get(i));
            if(i>=k)hash-=tokenHash(t.get(i-k))*power;
            if(i>=k-1)out.add(hash);
        }
        return out;
    }

    private static long tokenHash(String token) {
        long h=0xcbf29ce484222325L;
        for(int i=0;i<token.length();i++){h^=token.charAt(i);h*=0x100000001b3L;}
        return h;
    }

    static Set<Long> winnow(List<Long> grams, int window) {
        Set<Long> out=new HashSet<>();
        if(grams.isEmpty())return out;
        if(grams.size()<=window){
            long min=grams.get(0);
            for(long h:grams)if(Long.compareUnsigned(h,min)<0)min=h;
            out.add(min);return out;
        }
        int last=-1;
        for(int start=0;start+window<=grams.size();start++){
            int min=start;
            for(int i=start+1;i<start+window;i++) if(Long.compareUnsigned(grams.get(i),grams.get(min))<=0) min=i;
            if(min!=last){out.add(grams.get(min));last=min;}
        }
        return out;
    }
}
