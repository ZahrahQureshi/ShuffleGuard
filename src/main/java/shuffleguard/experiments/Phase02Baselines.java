package shuffleguard.experiments;

import shuffleguard.baseline.*;
import shuffleguard.core.Document;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public class Phase02Baselines {
    private static final Path INPUT=Path.of("results/phase01_corpus/pairs.jsonl");
    private static final Path OUT=Path.of("results/phase02_baselines");
    private record Pair(String id,int label,String modality,String recipe,Document a,Document b){}
    private record ScoreRow(Pair pair,double score){}
    private record Metric(int positives,int negatives,double auc,double threshold,double precision,double recall,double f1){}

    public static void main(String[] args) throws Exception {
        Files.createDirectories(OUT);
        List<Pair> pairs=readPairs();
        List<Detector> detectors=List.of(new PlainLcsDetector(),new MossStyleDetector(5,4),
                new GreedyStringTilingDetector(8),new RabinKarpSetDetector(5));
        Map<String,List<ScoreRow>> scores=new LinkedHashMap<>();
        Map<String,Long> elapsed=new LinkedHashMap<>();
        for(Detector detector:detectors){
            long start=System.nanoTime();List<ScoreRow> rows=new ArrayList<>(pairs.size());
            for(Pair pair:pairs)rows.add(new ScoreRow(pair,detector.score(pair.a(),pair.b())));
            elapsed.put(detector.name(),System.nanoTime()-start);scores.put(detector.name(),rows);
            writeScores(detector.name(),rows);
        }
        writeMetrics(detectors,scores);
        writeRuntime(detectors,scores,elapsed);
        writeRoc(detectors,scores);
        writeMetadata();
        writeProtocol(pairs.size());
        System.out.println("Phase 2 scored "+pairs.size()+" pairs with "+detectors.size()+" detectors");
    }

    private static List<Pair> readPairs() throws IOException {
        List<Pair> rows=new ArrayList<>();
        for(String line:Files.readAllLines(INPUT,StandardCharsets.UTF_8)){
            String id=stringField(line,"pair_id"),mod=stringField(line,"modality"),recipe=stringField(line,"recipe");
            int label=(int)numberField(line,"label");
            List<String>a=arrayField(line,"source_tokens"),b=arrayField(line,"copy_tokens");
            rows.add(new Pair(id,label,mod,recipe,new Document(id+"_source","",a),new Document(id+"_copy","",b)));
        }
        return rows;
    }

    private static String stringField(String json,String key){
        int at=json.indexOf("\""+key+"\":");if(at<0)throw new IllegalArgumentException("missing "+key);
        int i=at+key.length()+3;while(Character.isWhitespace(json.charAt(i)))i++;
        if(json.charAt(i)!='"')throw new IllegalArgumentException("expected string "+key);
        return parseString(json,new int[]{i});
    }
    private static long numberField(String json,String key){
        int at=json.indexOf("\""+key+"\":");if(at<0)throw new IllegalArgumentException("missing "+key);
        int i=at+key.length()+3;while(Character.isWhitespace(json.charAt(i)))i++;int end=i;
        while(end<json.length()&&(json.charAt(end)=='-'||Character.isDigit(json.charAt(end))))end++;
        return Long.parseLong(json.substring(i,end));
    }
    private static List<String> arrayField(String json,String key){
        int at=json.indexOf("\""+key+"\":");if(at<0)throw new IllegalArgumentException("missing "+key);
        int[] pos={at+key.length()+3};while(Character.isWhitespace(json.charAt(pos[0])))pos[0]++;
        if(json.charAt(pos[0]++)!='[')throw new IllegalArgumentException("expected array "+key);
        List<String> out=new ArrayList<>();
        while(true){while(Character.isWhitespace(json.charAt(pos[0]))||json.charAt(pos[0])==',')pos[0]++;
            char c=json.charAt(pos[0]);if(c==']'){pos[0]++;return out;}if(c!='"')throw new IllegalArgumentException("expected token string");out.add(parseString(json,pos));}
    }
    private static String parseString(String json,int[] pos){
        StringBuilder out=new StringBuilder();int i=pos[0]+1;
        while(i<json.length()){
            char c=json.charAt(i++);if(c=='"'){pos[0]=i;return out.toString();}
            if(c=='\\'){
                char e=json.charAt(i++);
                switch(e){case '"'->out.append('"');case '\\'->out.append('\\');case '/'->out.append('/');case 'n'->out.append('\n');case 'r'->out.append('\r');case 't'->out.append('\t');case 'b'->out.append('\b');case 'f'->out.append('\f');case 'u'->{out.append((char)Integer.parseInt(json.substring(i,i+4),16));i+=4;}default->throw new IllegalArgumentException("bad JSON escape");}
            }else out.append(c);
        }
        throw new IllegalArgumentException("unterminated JSON string");
    }

    private static void writeScores(String name,List<ScoreRow> rows)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("scores_"+name+".csv"),StandardCharsets.UTF_8)){
            w.write("pair_id,label,modality,recipe,score\n");
            for(ScoreRow row:rows)w.write(csv(row.pair().id())+","+row.pair().label()+","+row.pair().modality()+","+row.pair().recipe()+","+fmt(row.score())+"\n");
        }
    }
    private static void writeMetrics(List<Detector> detectors,Map<String,List<ScoreRow>> scores)throws IOException{
        List<String> recipes=List.of("ALL","SHUFFLE_ONLY","RENAME_ONLY","JUNK_ONLY","EASY","MEDIUM","HARD");
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("metrics.csv"),StandardCharsets.UTF_8)){
            w.write("detector,recipe,positives,negatives,auc,best_threshold,precision,recall,f1\n");
            for(Detector detector:detectors)for(String recipe:recipes){
                List<ScoreRow> subset=select(scores.get(detector.name()),recipe);
                Metric m=metric(subset);
                w.write(detector.name()+","+recipe+","+m.positives()+","+m.negatives()+","+fmt(m.auc())+","+fmt(m.threshold())+","+fmt(m.precision())+","+fmt(m.recall())+","+fmt(m.f1())+"\n");
            }
        }
    }
    private static List<ScoreRow> select(List<ScoreRow> rows,String recipe){
        if(recipe.equals("ALL"))return rows;
        List<ScoreRow> out=new ArrayList<>();for(ScoreRow row:rows)if(row.pair().label()==0||row.pair().recipe().equals(recipe))out.add(row);return out;
    }
    private static Metric metric(List<ScoreRow> rows){
        int pos=0,neg=0;List<Double> p=new ArrayList<>(),n=new ArrayList<>();TreeSet<Double> thresholds=new TreeSet<>(Comparator.reverseOrder());
        for(ScoreRow row:rows){thresholds.add(row.score());if(row.pair().label()==1){pos++;p.add(row.score());}else{neg++;n.add(row.score());}}
        double auc=0;if(pos>0&&neg>0){double wins=0;for(double a:p)for(double b:n)wins+=a>b?1:a==b?0.5:0;auc=wins/(pos*(double)neg);}
        double bestT=Double.POSITIVE_INFINITY,bestF=0,bestP=0,bestR=0;
        for(double t:thresholds){int tp=0,fp=0;for(ScoreRow r:rows)if(r.score()>=t){if(r.pair().label()==1)tp++;else fp++;}
            double precision=tp+fp==0?0:(double)tp/(tp+fp),recall=pos==0?0:(double)tp/pos;
            double f=precision+recall==0?0:2*precision*recall/(precision+recall);
            if(f>bestF||(f==bestF&&t>bestT)){bestF=f;bestT=t;bestP=precision;bestR=recall;}
        }
        return new Metric(pos,neg,auc,bestT,bestP,bestR,bestF);
    }
    private static void writeRuntime(List<Detector> detectors,Map<String,List<ScoreRow>> scores,Map<String,Long> elapsed)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("runtime.csv"),StandardCharsets.UTF_8)){
            w.write("detector,pairs_scored,total_ms,mean_us_per_pair\n");
            for(Detector d:detectors){long ns=elapsed.get(d.name());int count=scores.get(d.name()).size();w.write(d.name()+","+count+","+fmt(ns/1e6)+","+fmt(ns/(double)count/1e3)+"\n");}
        }
    }
    private static void writeRoc(List<Detector> detectors,Map<String,List<ScoreRow>> scores)throws IOException{
        int width=720,height=620,left=75,top=40,size=500;
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);
        g.drawString("ROC curves — Phase 2 baselines",left,24);g.drawLine(left,top,left,top+size);g.drawLine(left,top+size,left+size,top+size);g.drawString("False positive rate",left+200,top+size+42);g.drawString("True positive rate",12,top+size/2);
        g.setColor(new Color(210,210,210));g.drawLine(left,top+size,left+size,top);
        Color[] colors={new Color(25,95,170),new Color(210,85,55),new Color(35,145,95),new Color(145,80,165)};
        for(int k=0;k<detectors.size();k++){
            List<ScoreRow> rows=scores.get(detectors.get(k).name());TreeSet<Double> ts=new TreeSet<>(Comparator.reverseOrder());ts.add(Double.POSITIVE_INFINITY);for(ScoreRow r:rows)ts.add(r.score());
            int pos=(int)rows.stream().filter(r->r.pair().label()==1).count(),neg=rows.size()-pos;int oldX=left,oldY=top+size;
            g.setColor(colors[k]);for(double t:ts){int tp=0,fp=0;for(ScoreRow r:rows)if(r.score()>=t){if(r.pair().label()==1)tp++;else fp++;}
                int x=left+(neg==0?0:(int)Math.round(size*(double)fp/neg));int y=top+size-(pos==0?0:(int)Math.round(size*(double)tp/pos));g.drawLine(oldX,oldY,x,y);oldX=x;oldY=y;}
            g.drawLine(width-205,70+k*25,width-185,70+k*25);g.drawString(detectors.get(k).name(),width-178,74+k*25);
        }
        g.dispose();ImageIO.write(image,"png",OUT.resolve("roc_baselines.png").toFile());
    }
    private static void writeMetadata()throws IOException{
        String hash="unknown";try{Process p=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();String s=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();if(p.waitFor()==0)hash=s;}catch(Exception ignored){}
        Files.writeString(OUT.resolve("run_metadata.json"),"{\n  \"git_hash\": \""+hash+"\",\n  \"timestamp_utc\": \""+Instant.now()+"\",\n  \"input\": \"results/phase01_corpus/pairs.jsonl\",\n  \"seeds\": \"configs/seeds.properties (Phase 1 pairs carry their seeds)\",\n  \"lcs\": \"exact token dynamic programming; one row of memory\",\n  \"gst_minimum_match\": 8,\n  \"kgram_size\": 5,\n  \"winnowing_window\": 4\n}\n");
    }
    private static void writeProtocol(int count)throws IOException{
        String text="# Phase 2 baseline run\n\nScored all "+count+" Phase 1 pairs. For each per-recipe row, positives are restricted to that recipe and all saved negatives are included. `ALL` pools the benchmark. Precision, recall, and F1 use the threshold selected to maximize F1 on the same evaluated rows; ties prefer the higher threshold. This is an in-sample best threshold and will overstate deployment performance. AUC uses pairwise ranking with half credit for ties.\n\nPlain LCS uses LCS(A,B)/|A|; greedy string tiling uses a minimum match length of 8 and scores matched A tokens over |A|. Winnowing uses token 5-grams and window 4; Rabin-Karp uses the set of token 5-gram hashes without winnowing. Fingerprint similarities and GST are A-containment scores. Runtime is a single-process elapsed time for scoring each pair and is hardware/load dependent. Phase 1 contains many more positives than negatives; see `stats.json`. Recipe rows use all available negatives, so the small negative set limits the precision/recall estimates. The scoring process is deterministic for a fixed Phase 1 manifest and seed-generated pair file.\n";
        Files.writeString(OUT.resolve("protocol.md"),text);
    }
    private static String csv(String value){return "\""+value.replace("\"","\"\"")+"\"";}
    private static String fmt(double d){return String.format(Locale.ROOT,"%.6f",d);}
}
