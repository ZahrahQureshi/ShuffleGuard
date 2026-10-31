package shuffleguard.realtime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class SqliteShuffleGuardTest {
    @TempDir Path temp;

    @Test void ingestThenRestartRetainsIdenticalCheckResults() throws Exception {
        Path db=temp.resolve("index.sqlite");List<String> source=tokens("shared",80);
        SqliteShuffleGuard.CheckResult before;
        try(SqliteShuffleGuard index=new SqliteShuffleGuard(db)){
            index.ingestTokens("planted","planted.txt","text",source);
            before=index.checkTokens("text",source,1);
            assertEquals("planted",before.matches().get(0).docId());
            assertEquals(1.0,before.matches().get(0).score());
        }
        try(SqliteShuffleGuard restarted=new SqliteShuffleGuard(db)){
            SqliteShuffleGuard.CheckResult after=restarted.checkTokens("text",source,1);
            assertEquals(before.matches(),after.matches());
        }
    }

    @Test void deleteAndRebuildKeepPersistentRowsConsistent() throws Exception {
        Path db=temp.resolve("maintenance.sqlite");
        try(SqliteShuffleGuard index=new SqliteShuffleGuard(db)){
            index.ingestTokens("one","one.txt","text",tokens("one",60));
            index.ingestTokens("two","two.txt","text",tokens("two",60));
            assertEquals(2,index.documentCount());
            index.rebuild();
            assertEquals("two",index.checkTokens("text",tokens("two",60),2).matches().get(0).docId());
            assertTrue(index.delete("one"));
            assertEquals(1,index.documentCount());
            assertFalse(index.delete("missing"));
        }
    }

    @Test void aSeparateCliProcessFindsTheSamePlantedCopyAfterRestart() throws Exception {
        Path db=temp.resolve("process-restart.sqlite"),query=temp.resolve("query.txt");
        String raw=String.join(" ",tokens("restart",70));Files.writeString(query,raw,StandardCharsets.UTF_8);
        SqliteShuffleGuard.CheckResult before;
        try(SqliteShuffleGuard index=new SqliteShuffleGuard(db)){
            index.ingest("planted","source.txt","text",raw);
            before=index.check("text",raw);
            assertEquals(1.0,before.matches().get(0).score());
        }
        String java=Path.of(System.getProperty("java.home"),"bin","java.exe").toString();
        Process process=new ProcessBuilder(java,"-cp",System.getProperty("java.class.path"),"shuffleguard.Main",
                "check","--db",db.toString(),"--mode","text","--file",query.toString())
                .redirectErrorStream(true).start();
        String output=new String(process.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        assertEquals(0,process.waitFor(),output);
        assertTrue(output.contains("planted score=1.000000"),output);
    }

    @Test void concurrentChecksRemainSafeWhileDocumentsAreIngested() throws Exception {
        Path db=temp.resolve("concurrent.sqlite");
        try(SqliteShuffleGuard index=new SqliteShuffleGuard(db)){
            List<String> base=tokens("base",70);index.ingestTokens("base","base.txt","text",base);
            ExecutorService pool=Executors.newFixedThreadPool(5);
            try{
                List<Future<?>> reads=new ArrayList<>();
                for(int i=0;i<4;i++)reads.add(pool.submit(()->{
                    try{for(int j=0;j<15;j++)assertFalse(index.checkTokens("text",base,2).matches().isEmpty());}
                    catch(Exception e){throw new RuntimeException(e);}
                }));
                Future<?> write=pool.submit(()->{
                    try{index.ingestTokens("new","new.txt","text",tokens("new",70));}
                    catch(Exception e){throw new RuntimeException(e);}
                });
                for(Future<?> read:reads)read.get(30,TimeUnit.SECONDS);
                write.get(30,TimeUnit.SECONDS);
                assertEquals(2,index.documentCount());
            } finally {pool.shutdownNow();}
        }
    }

    private List<String> tokens(String prefix,int size){
        List<String> out=new ArrayList<>();for(int i=0;i<size;i++)out.add(prefix+"_word_"+i);return List.copyOf(out);
    }
}
