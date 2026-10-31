package shuffleguard.core;

import org.junit.jupiter.api.Test;
import shuffleguard.l1.Winnower;
import java.util.*;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;

class Phase05ChunkerTest {
    private List<String> tokens(int n){return IntStream.range(0,n).mapToObj(i->"word"+i).toList();}

    @Test void contentDefinedModeHonorsBoundsAndReconstructs(){
        Document doc=new Document("d","d.txt",tokens(300));ContentDefinedChunker cdc=new ContentDefinedChunker(5,8,24,1_000_000_000,1_000_000_007,5L);
        List<Block> blocks=cdc.chunk(doc);List<String> reconstructed=blocks.stream().flatMap(b->b.tokens().stream()).toList();
        assertEquals(doc.tokens(),reconstructed);assertTrue(blocks.stream().allMatch(b->b.size()<=24));assertTrue(blocks.stream().filter(b->b.tokenEnd()<doc.size()-1).allMatch(b->b.size()>=8));
    }

    @Test void structureModeAddsClassAndMethodCuts(){
        List<String> code=List.of("package","p",";","class","A","{","int","x",";","public","int","one","(",")","{","return","x",";","}","private","int","two","(",")","{","return","x",";","}","}");
        Document doc=new Document("d","A.java",code);ContentDefinedChunker cdc=new ContentDefinedChunker(3,3,40,1000,1_000_000_007,9L);
        List<Block> blocks=cdc.chunk(doc,ContentDefinedChunker.Mode.STRUCTURE);
        assertTrue(blocks.stream().anyMatch(b->b.tokenEnd()==8),blocks.toString());
        assertTrue(blocks.stream().anyMatch(b->b.tokenEnd()==18));
        assertEquals(code,blocks.stream().flatMap(b->b.tokens().stream()).toList());
    }

    @Test void blockFingerprintSetsMatchForIdenticalBlocks(){
        List<String> content=tokens(80);Block a=new Block("a",0,0,79,content),b=new Block("b",3,10,89,content);
        BlockFingerprints fp=new BlockFingerprints(new Winnower(5,4,1_000_000_007,42));
        assertEquals(fp.fingerprints(a),fp.fingerprints(b));
    }
}
