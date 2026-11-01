package shuffleguard;

import org.junit.jupiter.api.Test;
import shuffleguard.core.Tokenizer;
import java.nio.file.Path;
import java.nio.file.Files;
import static org.junit.jupiter.api.Assertions.*;

class CompareFilesServiceTest {
    private final CompareFilesService service=new CompareFilesService();

    @Test void movedPublicDomainParagraphsProduceRealScoresAndMatchedOffsets()throws Exception{
        var result=service.compare(Path.of("sample_data/text/alice_adventures_excerpt.txt"),
                Path.of("sample_data/text/alice_paragraphs_reordered.txt"));
        assertTrue(result.plainLcs()>0&&result.plainLcs()<1,"plain="+result.plainLcs()+", moss="+result.fingerprintOverlap()+", sg="+result.shuffleGuard());
        assertTrue(result.fingerprintOverlap()>0);
        assertTrue(result.shuffleGuard()>0);
        assertFalse(result.spans().isEmpty());
        assertTrue(result.shuffleReport().kendallTau()>0);
    }

    @Test void reorderedRenamedJdkMethodsProduceRealCodeMatches()throws Exception{
        var result=service.compare(Path.of("sample_data/java/Writer.java"),
                Path.of("sample_data/java/Writer_reordered_renamed.java"));
        assertTrue(result.plainLcs()>0&&result.plainLcs()<1,"plain="+result.plainLcs()+", moss="+result.fingerprintOverlap()+", sg="+result.shuffleGuard());
        assertTrue(result.fingerprintOverlap()>0);
        assertTrue(result.shuffleGuard()>0);
        assertTrue(result.shuffleReport().kendallTau()>0,"the deliberately moved method must appear in the shuffle report");
        assertFalse(result.spans().isEmpty());
        assertTrue(result.spans().stream().allMatch(span->span.firstEnd()>span.firstStart()&&span.secondEnd()>span.secondStart()));
    }

    @Test void persistedCheckReturnsTheSamePairScoreAsFileComparison()throws Exception{
        Path db=Files.createTempFile("phase9b-demo", ".sqlite");Files.deleteIfExists(db);
        Path source=Path.of("sample_data/text/alice_adventures_excerpt.txt");
        Path query=Path.of("sample_data/text/alice_paragraphs_reordered.txt");
        Path code=Path.of("sample_data/java/Writer.java");
        try(var index=new shuffleguard.realtime.SqliteShuffleGuard(db)){
            index.ingest("source",source.toAbsolutePath().toString(),"text",Files.readString(source));
            index.ingest("code",code.toAbsolutePath().toString(),"code",Files.readString(code));
            var result=index.check("text",Files.readString(query));
            assertEquals(1,result.matches().size());
            assertEquals(service.compare(source,query).shuffleGuard(),result.matches().get(0).score(),1e-12);
        }finally{Files.deleteIfExists(db);Files.deleteIfExists(Path.of(db+"-wal"));Files.deleteIfExists(Path.of(db+"-shm"));}
    }

    @Test void pastedStringsUseTheSameScoresAndHighlightsAsFiles()throws Exception{
        Path source=Path.of("sample_data/text/alice_adventures_excerpt.txt");
        Path query=Path.of("sample_data/text/alice_paragraphs_reversed.txt");
        String sourceText=Files.readString(source),queryText=Files.readString(query);
        var files=service.compare(source,query);
        var pasted=service.compareText("Text A",sourceText,"Text B",queryText,Tokenizer.Mode.TEXT);

        assertEquals(files.plainLcs(),pasted.plainLcs(),1e-12);
        assertEquals(files.fingerprintOverlap(),pasted.fingerprintOverlap(),1e-12);
        assertEquals(files.shuffleGuard(),pasted.shuffleGuard(),1e-12);
        assertEquals(files.shuffleReport(),pasted.shuffleReport());
        assertFalse(pasted.spans().isEmpty());
        assertTrue(pasted.spans().stream().allMatch(span->span.firstEnd()<=sourceText.length()&&span.secondEnd()<=queryText.length()));
    }
}
