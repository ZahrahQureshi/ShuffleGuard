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

    @Test void minOneNoMaxBoundaryPredicateResynchronizesAfterInsertionsAndDeletions(){
        Random random=new Random(52026);int m=4;ContentDefinedChunker cdc=new ContentDefinedChunker(m,1,Integer.MAX_VALUE,7,1_000_000_007,73L);
        for(int trial=0;trial<500;trial++){
            List<String> original=new ArrayList<>();for(int i=0;i<160;i++)original.add("t"+random.nextInt(30));
            int at=2+random.nextInt(original.size()-4);String inserted="inserted"+trial;
            List<String> afterInsert=new ArrayList<>(original);afterInsert.add(at,inserted);
            Set<Integer> oldCuts=naturalCuts(cdc,new Document("old","old.txt",original));
            Set<Integer> insertCuts=naturalCuts(cdc,new Document("new","new.txt",afterInsert));
            for(int boundary=at+m+1;boundary<afterInsert.size();boundary++)
                assertEquals(oldCuts.contains(boundary-1),insertCuts.contains(boundary),"insert trial "+trial+" boundary "+boundary);

            List<String> afterDelete=new ArrayList<>(original);afterDelete.remove(at);
            Set<Integer> deleteCuts=naturalCuts(cdc,new Document("del","del.txt",afterDelete));
            for(int boundary=at+m;boundary<afterDelete.size();boundary++)
                assertEquals(oldCuts.contains(boundary+1),deleteCuts.contains(boundary),"delete trial "+trial+" boundary "+boundary);
        }
    }

    @Test void chunkersCanBeSwappedBehindOneInterface(){
        List<String> all=List.of("a","b","c","d","e","f");Document doc=new Document("d","x.txt",all);
        List<List<String>> lines=List.of(List.of("a","b"),List.of("c","d","e","f"));
        List<Block> fixed=new FixedSizeChunker(3).chunk(doc);
        List<Block> line=new LineChunker(d->lines).chunk(doc);
        List<Block> paragraph=new ParagraphChunker(d->lines).chunk(doc);
        Chunker cdc=new ContentDefinedChunker(2,1,10,2,1_000_000_007,4);
        assertEquals(2,fixed.size());assertEquals(2,line.size());assertEquals(2,paragraph.size());
        assertEquals(all,cdc.chunk(doc).stream().flatMap(b->b.tokens().stream()).toList());
    }

    private Set<Integer> naturalCuts(ContentDefinedChunker chunker,Document document){
        List<Block> blocks=chunker.chunk(document);Set<Integer> cuts=new HashSet<>();
        for(Block block:blocks){int boundary=block.tokenEnd()+1;if(boundary<document.size())cuts.add(boundary);}
        return cuts;
    }
}
