package shuffleguard.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import shuffleguard.hashing.RandomizedRabinKarp;
import shuffleguard.hashing.TokenEncoder;

// Cuts are triggered by a local rolling-token hash; min/max keep blocks bounded.
public class ContentDefinedChunker implements Chunker {
    final int windowSize;
    private final int maxBlockSize;
    private final int minBlockSize;
    private final int modulusTrigger;
    private final RandomizedRabinKarp hasher;
    private final TokenEncoder encoder;
    private final boolean legacy;
    public enum Mode { CONTENT, STRUCTURE }

    // Retained for the earlier Phase 1 tests and API.
    public ContentDefinedChunker(int windowSize, int maxBlockSize) {
        if (windowSize < 1 || maxBlockSize < windowSize) throw new IllegalArgumentException("invalid chunk sizes");
        this.windowSize = windowSize;
        this.maxBlockSize = maxBlockSize;
        this.minBlockSize = Math.max(1, windowSize);
        this.modulusTrigger = 16;
        this.hasher = new RandomizedRabinKarp(1_000_000_007L,42L);
        this.encoder = new TokenEncoder(1_000_000_007L);
        this.legacy = true;
    }

    public ContentDefinedChunker(int windowSize,int minBlockSize,int maxBlockSize,
                                 int modulusTrigger,long hashModulus,long seed){
        if(windowSize<1||minBlockSize<1||maxBlockSize<minBlockSize||modulusTrigger<1)
            throw new IllegalArgumentException("invalid chunk parameters");
        this.windowSize=windowSize;this.minBlockSize=minBlockSize;this.maxBlockSize=maxBlockSize;
        this.modulusTrigger=modulusTrigger;this.hasher=new RandomizedRabinKarp(hashModulus,seed);this.legacy=false;
        this.encoder=new TokenEncoder(hashModulus);
    }

    public int getWindowSize() { return windowSize; }
    public int windowSize() { return windowSize; }
    public void registerTokenId(String token,int id){encoder.register(token,id);}
    public java.util.Map<String,Integer> tokenIds(){return encoder.entries();}

    @Override
    public List<Block> chunk(Document doc) {
        return chunk(doc,Mode.CONTENT);
    }

    public List<Block> chunk(Document doc,Mode mode){
        if(legacy)return legacyChunk(doc);
        if(mode==Mode.STRUCTURE&&doc.source().toLowerCase().endsWith(".java"))return structureChunk(doc);
        return contentChunk(doc);
    }

    private List<Block> legacyChunk(Document doc){
        List<Block> out = new ArrayList<>();
        int n = doc.size();
        if (n == 0) return out;
        int[] symbols = symbols(doc.tokens());
        long[] hashes = n < windowSize ? new long[0] : hasher.hashAll(symbols, windowSize);
        int start = 0;
        for (int i = 0; i < n; i++) {
            int len = i - start + 1;
            boolean boundary = i >= windowSize - 1 && len >= minBlockSize
                    && hashes[i - windowSize + 1] % modulusTrigger == 0;
            if (boundary || i == n - 1) {
                out.add(new Block(doc.id(), out.size(), start, i,
                        doc.tokens().subList(start, i + 1)));
                start = i + 1;
            }
        }
        return out;
    }

    private List<Block> contentChunk(Document doc){
        List<Block> out=new ArrayList<>();int n=doc.size();if(n==0)return out;
        int[] symbols=symbols(doc.tokens());long[] hashes=n<windowSize?new long[0]:hasher.hashAll(symbols,windowSize);
        int start=0;
        for(int i=0;i<n;i++){
            int size=i-start+1;boolean hit=false;
            if(size>=minBlockSize&&i>=windowSize-1)hit=hashes[i-windowSize+1]%modulusTrigger==0;
            if(hit||size>=maxBlockSize||i==n-1){
                out.add(block(doc,out.size(),start,i));start=i+1;
            }
        }
        return out;
    }

    private List<Block> structureChunk(Document doc){
        List<Block> out=new ArrayList<>();int n=doc.size();if(n==0)return out;Set<Integer> hints=structureHints(doc.tokens());
        int[] symbols=symbols(doc.tokens());long[] hashes=n<windowSize?new long[0]:hasher.hashAll(symbols,windowSize);int start=0;
        for(int i=0;i<n;i++){
            if(hints.contains(i)&&i-start>=minBlockSize){out.add(block(doc,out.size(),start,i-1));start=i;}
            int size=i-start+1;boolean contentCut=size>=minBlockSize&&i>=windowSize-1&&hashes[i-windowSize+1]%modulusTrigger==0;
            if(contentCut||size>=maxBlockSize||i==n-1){out.add(block(doc,out.size(),start,i));start=i+1;}
        }
        return out;
    }

    private Set<Integer> structureHints(List<String> tokens){
        Set<Integer> hints=new HashSet<>();int depth=0;boolean memberStart=false;
        for(int i=0;i<tokens.size();i++){
            String t=tokens.get(i);
            if(depth==0&&Set.of("class","interface","enum","record").contains(t)&&i>0)hints.add(i);
            if(depth==1&&memberStart){
                if(looksLikeMethod(tokens,i)){hints.add(i);memberStart=false;}
                else if(!Set.of("public","private","protected","static","final","abstract","synchronized","native","default","strictfp").contains(t))memberStart=false;
            }
            if(t.equals("{")){depth++;if(depth==1)memberStart=true;else memberStart=false;}
            else if(t.equals("}")){depth--;if(depth==1)memberStart=true;}
            else if(depth==1&&t.equals(";"))memberStart=true;
        }
        return hints;
    }

    private boolean looksLikeMethod(List<String> tokens,int start){
        int limit=Math.min(tokens.size(),start+40),paren=0;boolean sawOpen=false;
        for(int i=start;i<limit;i++){
            String t=tokens.get(i);
            if(t.equals("="))return false;
            if(t.equals(";"))return false;
            if(t.equals("(")){sawOpen=true;paren++;}
            else if(t.equals(")")&&sawOpen){paren--;if(paren==0){for(int j=i+1;j<limit;j++){String next=tokens.get(j);if(next.equals("{"))return true;if(next.equals(";")||next.equals("="))return false;}return false;}}
            else if(t.equals("{")&&!sawOpen)return false;
        }
        return false;
    }

    private int[] symbols(List<String> tokens){
        int[] out=new int[tokens.size()];for(int i=0;i<tokens.size();i++)out[i]=encoder.id(tokens.get(i));return out;
    }
    private Block block(Document doc,int index,int start,int end){return new Block(doc.id(),index,start,end,doc.tokens().subList(start,end+1));}
}
