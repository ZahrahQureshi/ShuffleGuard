package shuffleguard.experiments;

import shuffleguard.CompareFilesService;
import shuffleguard.realtime.SqliteShuffleGuard;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.security.MessageDigest;

/** Runs the desktop demo's real comparison and persistent-check paths on checked-in samples. */
public final class Phase09bDemoRun {
    private Phase09bDemoRun() { }

    public static void main(String[] args) throws Exception {
        Path out=Path.of("results","phase09b_demo");Files.createDirectories(out);
        Path textA=Path.of("sample_data","text","alice_adventures_excerpt.txt");
        Path textB=Path.of("sample_data","text","alice_paragraphs_reordered.txt");
        Path codeA=Path.of("sample_data","java","Writer.java");
        Path codeB=Path.of("sample_data","java","Writer_reordered_renamed.java");
        Path textReverse=Path.of("sample_data","text","alice_paragraphs_reversed.txt");
        Path codeReverse=Path.of("sample_data","java","Writer_methods_reversed.java");
        CompareFilesService comparer=new CompareFilesService();
        var text=comparer.compare(textA,textB);var code=comparer.compare(codeA,codeB);
        var reversedText=comparer.compare(textA,textReverse);var reversedCode=comparer.compare(codeA,codeReverse);
        StringBuilder report=new StringBuilder();
        report.append("ShuffleGuard Phase 9b sample run (production Java services)\n");
        report.append("Pair output columns: Plain LCS | Fingerprint overlap | ShuffleGuard | matches | tau | crossings\n");
        appendPair(report,"Alice paragraphs reordered",text);
        appendPair(report,"OpenJDK Writer reordered and renamed",code);
        appendPair(report,"Alice paragraphs fully reversed",reversedText);
        appendPair(report,"OpenJDK Writer outer methods reversed",reversedCode);

        Path db=out.resolve("demo.sqlite");
        for(String suffix:List.of("","-wal","-shm"))Files.deleteIfExists(Path.of(db+suffix));
        int indexed;
        try(SqliteShuffleGuard index=new SqliteShuffleGuard(db)){
            index.ingest(textA.toAbsolutePath().toString(),textA.toAbsolutePath().toString(),"text",Files.readString(textA,StandardCharsets.UTF_8));
            index.ingest(codeA.toAbsolutePath().toString(),codeA.toAbsolutePath().toString(),"code",Files.readString(codeA,StandardCharsets.UTF_8));
            indexed=index.documentCount();
            appendCheck(report,index,indexed,"text",textB);
            appendCheck(report,index,indexed,"code",codeB);
        }
        report.append("Database persisted at ").append(db).append('\n');
        String check40=checkFortyCodeDocuments(out,codeA,codeReverse);
        Files.writeString(out.resolve("check_40_code_docs.txt"),check40,StandardCharsets.UTF_8);
        Files.writeString(out.resolve("real_output.txt"),report,StandardCharsets.UTF_8);
        Properties metadata=new Properties();
        metadata.setProperty("timestamp_utc",Instant.now().toString());
        metadata.setProperty("git_head",gitHead());
        metadata.setProperty("working_tree_dirty",Boolean.toString(!gitClean()));
        metadata.setProperty("hash_modulus","1000000007");
        metadata.setProperty("cdc_and_l2_seed","9009");
        metadata.setProperty("text_source",textA.toString());metadata.setProperty("text_query",textB.toString());
        metadata.setProperty("code_source",codeA.toString());metadata.setProperty("code_query",codeB.toString());
        metadata.setProperty("text_reverse_query",textReverse.toString());metadata.setProperty("code_reverse_query",codeReverse.toString());
        metadata.setProperty("forty_document_check_query",codeReverse.toString());metadata.setProperty("forty_document_database_size","40 unique JDK 17 Java files");
        try(var writer=Files.newBufferedWriter(out.resolve("run_metadata.properties"),StandardCharsets.UTF_8)){
            metadata.store(writer,"Phase 9b real sample run configuration and revision");
        }
        System.out.print(report);
        System.out.print(check40);
    }

    private static void appendPair(StringBuilder out,String name,CompareFilesService.Result result){
        long matches=result.spans().stream().mapToLong(span->span.number()).max().orElse(0);
        out.append(String.format(Locale.ROOT,"%s: %.1f%% | %.1f%% | %.1f%% | %d | %d | %d | ShuffleGuard stage %.3f ms%n",
                name,result.plainLcs()*100,result.fingerprintOverlap()*100,result.shuffleGuard()*100,
                matches,result.shuffleReport().kendallTau(),result.shuffleReport().crossings(),result.shuffleGuardNanos()/1e6));
        out.append("  permutation=").append(result.shuffleReport().permutation()).append('\n');
    }

    private static void appendCheck(StringBuilder out,SqliteShuffleGuard index,int indexed,String mode,Path query)throws Exception{
        long start=System.nanoTime();
        var result=index.check(mode,Files.readString(query,StandardCharsets.UTF_8));
        long elapsed=System.nanoTime()-start;
        long comparable=index.storedDocuments().stream().filter(doc->doc.mode().equals(mode)).count();
        out.append(String.format(Locale.ROOT,"Check tab (%s): Checked against %d files in %.2f s (database total %d)%n",query.getFileName(),comparable,elapsed/1e9,indexed));
        for(var match:result.matches())out.append(String.format(Locale.ROOT,"  %s: %.1f%% (shared fingerprints=%d)%n",Path.of(match.docId()).getFileName(),match.score()*100,match.sharedFingerprints()));
        out.append(String.format(Locale.ROOT,"  Engine timings: L1 %.3f ms, L2+L3 %.3f ms%n",result.timings().l1Nanos()/1e6,result.timings().l2l3Nanos()/1e6));
    }

    private static String gitHead()throws Exception{
        Process process=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();
        String hash=new String(process.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();
        if(process.waitFor()!=0)throw new IllegalStateException("Could not read git HEAD: "+hash);
        return hash;
    }

    private static boolean gitClean()throws Exception{
        Process process=new ProcessBuilder("git","status","--porcelain").redirectErrorStream(true).start();
        String status=new String(process.getInputStream().readAllBytes(),StandardCharsets.UTF_8);
        if(process.waitFor()!=0)throw new IllegalStateException("Could not read git status: "+status);
        return status.isBlank();
    }

    private static String checkFortyCodeDocuments(Path out,Path source,Path query)throws Exception{
        Path db=out.resolve("demo_40_code.sqlite");
        for(String suffix:List.of("","-wal","-shm"))Files.deleteIfExists(Path.of(db+suffix));
        List<Path> unique=new java.util.ArrayList<>();java.util.Set<String> hashes=new java.util.HashSet<>();
        unique.add(source);hashes.add(hash(Files.readAllBytes(source)));
        try(var paths=Files.walk(Path.of("corpus","phase05","jdk17"))){
            for(Path path:paths.filter(p->p.toString().endsWith(".java")).sorted().toList()){
                String hash=hash(Files.readAllBytes(path));if(hashes.add(hash))unique.add(path);
                if(unique.size()==40)break;
            }
        }
        if(unique.size()!=40)throw new IllegalStateException("Expected 40 unique Java corpus files, found "+unique.size());
        long buildStart=System.nanoTime(),buildNanos;long checkNanos;SqliteShuffleGuard.CheckResult result;
        try(SqliteShuffleGuard index=new SqliteShuffleGuard(db)){
            for(Path path:unique){String id=path.toAbsolutePath().normalize().toString();
                index.ingest(id,id,"code",Files.readString(path,StandardCharsets.UTF_8));}
            if(index.documentCount()!=40)throw new IllegalStateException("Database did not contain 40 documents");
            buildNanos=System.nanoTime()-buildStart;long checkStart=System.nanoTime();
            result=index.check("code",Files.readString(query,StandardCharsets.UTF_8));
            checkNanos=System.nanoTime()-checkStart;
        }
        StringBuilder report=new StringBuilder(String.format(Locale.ROOT,
                "Real Check run: checked %s against 40 unique JDK 17 Java source files; Check call wall time %.3f s (index build/ingest %.3f s)%n",query.getFileName(),checkNanos/1e9,buildNanos/1e9));
        report.append(String.format(Locale.ROOT,"L1 %.3f ms; L2+L3 %.3f ms; candidates %d%n",result.timings().l1Nanos()/1e6,result.timings().l2l3Nanos()/1e6,result.timings().candidates()));
        for(var match:result.matches().stream().limit(5).toList())report.append(String.format(Locale.ROOT,"  %.1f%%  %s%n",match.score()*100,Path.of(match.docId()).getFileName()));
        report.append("Database: ").append(db).append('\n');return report.toString();
    }

    private static String hash(byte[] bytes)throws Exception{
        return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
}
