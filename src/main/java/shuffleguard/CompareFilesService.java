package shuffleguard;

import shuffleguard.baseline.MossStyleDetector;
import shuffleguard.baseline.PlainLcsDetector;
import shuffleguard.core.Block;
import shuffleguard.core.BlockFingerprints;
import shuffleguard.core.ContentDefinedChunker;
import shuffleguard.core.Document;
import shuffleguard.core.Tokenizer;
import shuffleguard.dp.HirschbergLcs;
import shuffleguard.dp.IndexMatch;
import shuffleguard.hashing.NormalizationOptions;
import shuffleguard.hashing.Normalizer;
import shuffleguard.l1.Winnower;
import shuffleguard.matching.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Runs the same Phase 2 and Phase 7 detectors used by the benchmark. */
public final class CompareFilesService {
    private static final long MODULUS=1_000_000_007L;
    // Match the production SQLite engine so both demo tabs score a pair identically.
    private static final long SEED=9009L;
    private static final double TAU2=.10;
    private final Normalizer normalizer=new Normalizer();
    private final PlainLcsDetector plainLcs=new PlainLcsDetector();
    private final MossStyleDetector moss=new MossStyleDetector(5,4);

    public record MatchSpan(int number,int firstStart,int firstEnd,int secondStart,int secondEnd) { }
    public record Result(Path first,Path second,String firstContent,String secondContent,
                         double plainLcs,double fingerprintOverlap,double shuffleGuard,
                         ShuffleReport shuffleReport,long shuffleGuardNanos,List<MatchSpan> spans) {
        public Result { spans=List.copyOf(spans); }
    }

    public Result compare(Path first,Path second)throws IOException{
        Tokenizer.Mode mode=mode(first);
        if(mode!=mode(second))throw new IllegalArgumentException("Compare files of the same modality (text or Java code).");
        String rawA=Files.readString(first,StandardCharsets.UTF_8),rawB=Files.readString(second,StandardCharsets.UTF_8);
        return compareContent(first,second,rawA,rawB,mode);
    }

    public Result compareText(String firstLabel,String rawA,String secondLabel,String rawB,Tokenizer.Mode mode){
        return compareContent(Path.of(firstLabel),Path.of(secondLabel),rawA,rawB,mode);
    }

    public boolean hasFingerprints(String raw,Tokenizer.Mode mode){
        return normalizer.normalize(raw,mode,NormalizationOptions.standard()).size()>=5;
    }

    private Result compareContent(Path first,Path second,String rawA,String rawB,Tokenizer.Mode mode){
        List<Normalizer.TokenSpan> spansA=normalizer.normalizeWithOffsets(rawA,mode,NormalizationOptions.standard());
        List<Normalizer.TokenSpan> spansB=normalizer.normalizeWithOffsets(rawB,mode,NormalizationOptions.standard());
        List<String> a=spansA.stream().map(Normalizer.TokenSpan::token).toList();
        List<String> b=spansB.stream().map(Normalizer.TokenSpan::token).toList();
        Document docA=new Document(first.toString(),first.toString(),a),docB=new Document(second.toString(),second.toString(),b);
        double lcsScore=plainLcs.score(docA,docB),fingerprintScore=moss.score(docA,docB);

        long start=System.nanoTime();
        ContentDefinedChunker chunker=mode==Tokenizer.Mode.CODE
                ?new ContentDefinedChunker(3,8,64,64,MODULUS,SEED)
                :new ContentDefinedChunker(5,8,64,32,MODULUS,SEED);
        List<Block> blocksA=chunker.chunk(docA),blocksB=chunker.chunk(docB);
        BlockFingerprints fingerprints=new BlockFingerprints(new Winnower(5,4,MODULUS,SEED));
        BlockMatchGraph graph=BlockMatchGraph.fromBlocks(blocksA,blocksB,fingerprints,TAU2);
        MatchingResult matching=new GreedyMatcher().match(graph);
        Level3Result score=Level3Scorer.score(blocksA,blocksB,matching);
        List<BlockPairMatch> ordered=new ArrayList<>(matching.pairs());ordered.sort(Comparator.comparingInt(BlockPairMatch::left));
        List<MatchSpan> highlights=new ArrayList<>();int number=0;
        for(BlockPairMatch pair:ordered){
            Block left=blocksA.get(pair.left()),right=blocksB.get(pair.right());
            List<IndexMatch> alignment=HirschbergLcs.align(left.tokens(),right.tokens()).matches();
            if(alignment.isEmpty())continue;number++;
            for(IndexMatch point:alignment){
                Normalizer.TokenSpan tokenA=spansA.get(left.tokenStart()+point.left());
                Normalizer.TokenSpan tokenB=spansB.get(right.tokenStart()+point.right());
                highlights.add(new MatchSpan(number,tokenA.start(),tokenA.end(),tokenB.start(),tokenB.end()));
            }
        }
        long elapsed=System.nanoTime()-start;
        return new Result(first,second,rawA,rawB,lcsScore,fingerprintScore,score.verifiedCoverage(),
                ShuffleReport.from(matching),elapsed,highlights);
    }

    public static Tokenizer.Mode mode(Path path){return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".java")?Tokenizer.Mode.CODE:Tokenizer.Mode.TEXT;}
}
