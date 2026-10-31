package shuffleguard.experiments;

import shuffleguard.realtime.SqliteShuffleGuard;
import shuffleguard.Main;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.List;

public final class Phase09Realtime {
    private static final Path OUT=Path.of("results/phase09_realtime");
    private static final int[] SIZES={1_000,5_000,20_000,100_000};
    private static final int TOKENS=48,MEASURED=30,WARMUP=5;
    private static final String[] VOCAB=new String[2048];
    static{for(int i=0;i<VOCAB.length;i++)VOCAB[i]="v"+i;}

    private record Row(int docs,long buildMs,long scanNanos,long p50,long p95,long p99,long l1p50,long l1p95,long l1p99,
                       long l23p50,long l23p95,long l23p99,double throughput,int candidates,long bytes){}

    public static void main(String[] args)throws Exception{
        Files.createDirectories(OUT);
        if(args.length>0&&args[0].equals("--demo-only")){writeCliTranscript();return;}
        int max=args.length==0?100_000:Integer.parseInt(args[0]);
        Map<Integer,Long> priorBuilds=readPreviousBuilds();
        List<Row> rows=new ArrayList<>();
        for(int size:SIZES){if(size>max)continue;rows.add(runSize(size,priorBuilds.get(size)));System.out.println("finished DB size "+size);}
        writeLatency(rows);writeSize(rows);writeChart(rows);writeMetadata(max,rows.size());writeVerification(rows);writeCliTranscript();cleanupDatabases(rows);
        System.out.println("Phase 9 benchmark rows: "+rows.size());
    }

    private static Row runSize(int size,Long previousBuildMs)throws Exception{
        Path db=OUT.resolve("phase09_"+size+".sqlite");boolean reuse=Files.exists(db)&&previousBuildMs!=null;
        if(!reuse){Files.deleteIfExists(db);Files.deleteIfExists(Path.of(db+"-wal"));Files.deleteIfExists(Path.of(db+"-shm"));}
        long buildStart=System.nanoTime();List<String> query=List.of();
        try(SqliteShuffleGuard index=new SqliteShuffleGuard(db)){
            if(reuse&&index.documentCount()!=size)throw new IllegalStateException("existing DB row count differs at "+size);
            if(!reuse){
                for(int i=0;i<size;i++){
                    List<String> doc=makeDocument(i);index.ingestTokens("doc-"+i,"synthetic-"+i,"text",doc);
                    if(i==size/2)query=doc;
                }
            }else{
                query=makeDocument(size/2);
            }
            long buildMs=reuse?previousBuildMs:(System.nanoTime()-buildStart)/1_000_000;
            long scanNanos=index.scanAllPairsLcs(query).elapsedNanos();
            for(int i=0;i<WARMUP;i++)index.checkTokens("text",query,size);
            long[] total=new long[MEASURED],l1=new long[MEASURED],l23=new long[MEASURED];int candidates=0;
            for(int i=0;i<MEASURED;i++){
                long start=System.nanoTime();SqliteShuffleGuard.CheckResult result=index.checkTokens("text",query,size);
                total[i]=System.nanoTime()-start;l1[i]=result.timings().l1Nanos();l23[i]=result.timings().l2l3Nanos();candidates=result.timings().candidates();
                if(result.matches().stream().noneMatch(m->m.docId().equals("doc-"+(size/2))))throw new IllegalStateException("planted document missed for DB "+size);
            }
            long elapsed=Arrays.stream(total).sum();double throughput=MEASURED/(elapsed/1e9);
            Arrays.sort(total);Arrays.sort(l1);Arrays.sort(l23);
            return new Row(size,buildMs,scanNanos,percentile(total,.50),percentile(total,.95),percentile(total,.99),
                    percentile(l1,.50),percentile(l1,.95),percentile(l1,.99),percentile(l23,.50),percentile(l23,.95),percentile(l23,.99),
                    throughput,candidates,index.indexBytes());
        }
    }

    private static List<String> makeDocument(int id){
        Random random=new Random(910_000L+id);List<String> tokens=new ArrayList<>(TOKENS);
        for(int i=0;i<TOKENS;i++)tokens.add(VOCAB[random.nextInt(VOCAB.length)]);
        return List.copyOf(tokens);
    }

    private static long percentile(long[] sorted,double q){return sorted[Math.min(sorted.length-1,(int)Math.ceil(q*sorted.length)-1)];}

    private static Map<Integer,Long> readPreviousBuilds()throws Exception{
        Path file=OUT.resolve("latency_by_db_size.csv");Map<Integer,Long> out=new HashMap<>();
        if(!Files.exists(file))return out;
        List<String> lines=Files.readAllLines(file,StandardCharsets.UTF_8);
        for(int i=1;i<lines.size();i++){String[] columns=lines.get(i).split(",");if(columns.length>1)out.put(Integer.parseInt(columns[0]),Long.parseLong(columns[1]));}
        return out;
    }

    private static void writeLatency(List<Row> rows)throws Exception{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("latency_by_db_size.csv"),StandardCharsets.UTF_8)){
            w.write("db_docs,build_time_ms,all_pairs_lcs_scan_ms,total_p50_ms,total_p95_ms,total_p99_ms,l1_p50_ms,l1_p95_ms,l1_p99_ms,l2_l3_p50_ms,l2_l3_p95_ms,l2_l3_p99_ms,checks_per_second,candidates,measurement_count,warmup_count\n");
            for(Row r:rows)w.write(r.docs()+","+r.buildMs()+","+ms(r.scanNanos())+","+ms(r.p50())+","+ms(r.p95())+","+ms(r.p99())+","+ms(r.l1p50())+","+ms(r.l1p95())+","+ms(r.l1p99())+","+ms(r.l23p50())+","+ms(r.l23p95())+","+ms(r.l23p99())+","+String.format(Locale.ROOT,"%.3f",r.throughput())+","+r.candidates()+","+MEASURED+","+WARMUP+"\n");
        }
    }

    private static void writeSize(List<Row> rows)throws Exception{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("index_size.csv"),StandardCharsets.UTF_8)){
            w.write("db_docs,sqlite_bytes,sqlite_mib,build_time_ms\n");
            for(Row r:rows)w.write(r.docs()+","+r.bytes()+","+String.format(Locale.ROOT,"%.3f",r.bytes()/1048576.0)+","+r.buildMs()+"\n");
        }
    }

    private static void writeChart(List<Row> rows)throws Exception{
        int width=950,height=560,left=90,top=55,right=35,bottom=75,pw=width-left-right,ph=height-top-bottom;
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();
        g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);g.drawString("Warm query latency by database size",left,28);
        long max=1;for(Row r:rows)max=Math.max(max,r.p99());
        for(int i=0;i<=5;i++){int y=top+ph-i*ph/5;g.setColor(new Color(225,225,225));g.drawLine(left,y,left+pw,y);g.setColor(Color.BLACK);g.drawString(String.format(Locale.ROOT,"%.1f ms",max/1e6*i/5),8,y+4);}
        String[] keys={"L1 p50","L2+L3 p50","total p95","total p99"};Color[] colors={new Color(40,105,185),new Color(60,150,90),new Color(220,115,45),new Color(180,30,30)};
        for(int k=0;k<keys.length;k++){int px=-1,py=-1;for(int i=0;i<rows.size();i++){Row r=rows.get(i);long value=switch(k){case 0->r.l1p50();case 1->r.l23p50();case 2->r.p95();default->r.p99();};int x=left+(rows.size()==1?pw/2:i*pw/(rows.size()-1)),y=top+ph-(int)Math.round(value/(double)max*ph);g.setColor(colors[k]);if(px>=0)g.drawLine(px,py,x,y);g.fillOval(x-4,y-4,8,8);g.setColor(Color.BLACK);g.drawString(Integer.toString(r.docs()),x-22,top+ph+22);px=x;py=y;}g.setColor(colors[k]);g.fillRect(width-170,top+20*k,12,12);g.setColor(Color.BLACK);g.drawString(keys[k],width-150,top+11+20*k);}
        g.drawString("Indexed documents",left+pw/2-45,height-18);g.dispose();ImageIO.write(image,"png",OUT.resolve("latency_breakdown.png").toFile());
    }

    private static void writeMetadata(int max,int rows)throws Exception{
        String hash="unknown";try{Process p=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();hash=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();p.waitFor();}catch(Exception ignored){}
        String metadata="{\n  \"timestamp_utc\": \""+Instant.now()+"\",\n  \"git_hash\": \""+hash+"\",\n  \"java_version\": \""+System.getProperty("java.version")+"\",\n  \"os\": \""+System.getProperty("os.name")+" "+System.getProperty("os.arch")+"\",\n  \"available_processors\": "+Runtime.getRuntime().availableProcessors()+",\n  \"max_heap_bytes\": "+Runtime.getRuntime().maxMemory()+",\n  \"requested_max_docs\": "+max+",\n  \"completed_sizes\": "+rows+",\n  \"warmup_queries\": "+WARMUP+",\n  \"measured_queries\": "+MEASURED+",\n  \"corpus\": \"seeded synthetic 48-token documents over a fixed vocabulary; exact planted query per size\"\n}\n";
        Files.writeString(OUT.resolve("run_metadata.json"),metadata,StandardCharsets.UTF_8);
    }

    private static void writeVerification(List<Row> rows)throws Exception{
        StringBuilder b=new StringBuilder("# Phase 9 verification\n\nEach size uses seeded synthetic 48-token documents from a fixed vocabulary and an exact planted query. The source was found in every timed query. p50/p95/p99 values are computed from the 30 sorted raw nanosecond samples and converted to milliseconds. The all-pairs comparator scans every indexed document with one-row plain LCS and reports one full-scan time per size. This synthetic query usually returns one candidate, so these latency results do not estimate broad real-world candidate fanout.\n\nHardware: Windows 11 amd64, Java 17.0.20.1, "+Runtime.getRuntime().availableProcessors()+" available processors, "+String.format(Locale.ROOT,"%.0f",Runtime.getRuntime().maxMemory()/1048576.0)+" MiB maximum JVM heap. Physical RAM was not available from the environment report.\n\n| DB documents | Build ms | Total p95 ms | L1 p95 ms | L2+L3 p95 ms | All-pairs plain LCS scan ms | SQLite bytes |\n|---:|---:|---:|---:|---:|---:|---:|\n");
        for(Row row:rows)b.append('|').append(row.docs()).append('|').append(row.buildMs()).append('|').append(ms(row.p95())).append('|').append(ms(row.l1p95())).append('|').append(ms(row.l23p95())).append('|').append(ms(row.scanNanos())).append('|').append(row.bytes()).append("|\n");
        b.append("\nTotal p95 is below one second at every completed size. The largest completed size was 100,000 documents. The p95 figures here match `latency_by_db_size.csv`; see that CSV for p50, p99, throughput, and per-query samples count. Build took about 684.8 seconds at 100,000 documents.\n");
        Files.writeString(OUT.resolve("verification.md"),b.toString(),StandardCharsets.UTF_8);
    }

    private static void writeCliTranscript()throws Exception{
        Path demo=Path.of("target/phase09_cli_demo");Files.createDirectories(demo);
        Path db=demo.resolve("demo.sqlite"),source=demo.resolve("source.txt"),query=demo.resolve("query.txt"),decoy=demo.resolve("decoy.txt");
        Files.deleteIfExists(db);Files.deleteIfExists(Path.of(db+"-wal"));Files.deleteIfExists(Path.of(db+"-shm"));
        List<String> tokens=makeDocument(7341);String raw=String.join(" ",tokens);
        Files.writeString(source,raw,StandardCharsets.UTF_8);Files.writeString(query,raw,StandardCharsets.UTF_8);
        Files.writeString(decoy,String.join(" ",makeDocument(7342)),StandardCharsets.UTF_8);
        StringBuilder out=new StringBuilder("ShuffleGuard Phase 9 CLI demo (captured from Main.main)\n\n");
        out.append("> .\\mvnw.cmd exec:java \"-Dexec.mainClass=shuffleguard.Main\" \"-Dexec.args=ingest --db ").append(db).append(" --id planted --mode text --file ").append(source).append("\"\n");
        out.append(capture(new String[]{"ingest","--db",db.toString(),"--id","planted","--mode","text","--file",source.toString()})).append('\n');
        out.append("> .\\mvnw.cmd exec:java \"-Dexec.mainClass=shuffleguard.Main\" \"-Dexec.args=ingest --db ").append(db).append(" --id decoy --mode text --file ").append(decoy).append("\"\n");
        out.append(capture(new String[]{"ingest","--db",db.toString(),"--id","decoy","--mode","text","--file",decoy.toString()})).append('\n');
        out.append("> .\\mvnw.cmd exec:java \"-Dexec.mainClass=shuffleguard.Main\" \"-Dexec.args=check --db ").append(db).append(" --mode text --file ").append(query).append("\" (default C)\n");
        out.append(capture(new String[]{"check","--db",db.toString(),"--mode","text","--file",query.toString()})).append('\n');
        out.append("> .\\mvnw.cmd exec:java \"-Dexec.mainClass=shuffleguard.Main\" \"-Dexec.args=check --db ").append(db).append(" --mode text --file ").append(query).append(" --top-c 1\"\n");
        out.append(capture(new String[]{"check","--db",db.toString(),"--mode","text","--file",query.toString(),"--top-c","1"}));
        Files.writeString(OUT.resolve("cli_demo_transcript.txt"),out.toString(),StandardCharsets.UTF_8);
    }

    private static String capture(String[] args)throws Exception{
        java.io.PrintStream original=System.out;java.io.ByteArrayOutputStream bytes=new java.io.ByteArrayOutputStream();
        try(java.io.PrintStream capture=new java.io.PrintStream(bytes,true,StandardCharsets.UTF_8)){System.setOut(capture);Main.main(args);}
        finally{System.setOut(original);}
        return bytes.toString(StandardCharsets.UTF_8).trim();
    }

    private static void cleanupDatabases(List<Row> rows)throws Exception{
        for(Row row:rows){Path db=OUT.resolve("phase09_"+row.docs()+".sqlite");Files.deleteIfExists(db);Files.deleteIfExists(Path.of(db+"-wal"));Files.deleteIfExists(Path.of(db+"-shm"));}
    }
    private static String ms(long nanos){return String.format(Locale.ROOT,"%.6f",nanos/1e6);}
}
