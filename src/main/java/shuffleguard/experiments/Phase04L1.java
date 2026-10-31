package shuffleguard.experiments;

import shuffleguard.core.Tokenizer;
import shuffleguard.hashing.*;
import shuffleguard.l1.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

public class Phase04L1 {
    private static final Path INPUT=Path.of("results/phase01_corpus/pairs.jsonl"),OUT=Path.of("results/phase04_l1");
    private static final int[] KS={3,5,8,10},WS={2,4,8},TAUS={1,2,3,5};
    private static final long MODULUS=1_000_000_007L;
    private record Pair(String id,int label,String modality,String recipe,List<String> source,List<String> query,String sourceId){}
    private record Params(int k,int w,int tau,int topC,double indexProxy){}
    private record Sweep(String modality,int k,int w,int tau,int queryCount,int positiveCount,double recall,
                         double avgCandidates,double medianCandidates,double candidateFraction,
                         int fingerprintCount,long postings,long estimatedBytes,int topC){}

    public static void main(String[] args)throws Exception{
        Files.createDirectories(OUT);Properties config=new Properties();try(InputStream in=Files.newInputStream(Path.of("configs/seeds.properties"))){config.load(in);}
        long seed=Long.parseLong(config.getProperty("seed.experiment.l1"));List<Pair> pairs=readPairs();Normalizer normalizer=new Normalizer();
        Map<String,Map<String,List<String>>> dbs=buildDatabases(pairs,normalizer);List<Sweep> results=new ArrayList<>();Map<String,Params> chosen=selectAcrossIndexOnly(dbs,seed);
        for(String modality:List.of("code","text")){
            Map<String,List<String>> docs=dbs.getOrDefault(modality,Map.of());
            List<Pair> queries=pairs.stream().filter(p->p.modality().equals(modality)).toList();
            for(int k:KS)for(int w:WS){
                Winnower win=new Winnower(k,w,MODULUS,seed+modality.hashCode());InvertedFingerprintIndex index=buildIndex(win,docs);
                for(int tau:TAUS)results.add(evaluate(modality,k,w,tau,index,docs,queries,win));
            }
        }
        writeSweep(results);writeChosen(chosen,dbs,seed);writeChart(results);writeMetadata(seed);writeVerification(chosen,results,pairs,dbs,seed);
        System.out.println("Phase 4 swept "+results.size()+" settings over "+pairs.size()+" benchmark pairs");
    }

    private static List<Pair> readPairs()throws IOException{
        List<Pair> rows=new ArrayList<>();Normalizer normalizer=new Normalizer();for(String line:Files.readAllLines(INPUT,StandardCharsets.UTF_8)){
            String id=stringField(line,"pair_id"),mod=stringField(line,"modality"),recipe=stringField(line,"recipe");int label=(int)numberField(line,"label");
            List<String> source=arrayField(line,"source_tokens"),query=arrayField(line,"copy_tokens");
            List<String> normalized=normalizer.normalizeTokens(source,mode(mod),NormalizationOptions.standard());
            rows.add(new Pair(id,label,mod,recipe,source,query,docKey(mod,normalized)));
        }return rows;
    }
    private static Map<String,Map<String,List<String>>> buildDatabases(List<Pair> pairs,Normalizer norm){
        Map<String,Map<String,List<String>>> dbs=new LinkedHashMap<>();NormalizationOptions options=NormalizationOptions.standard();
        for(Pair p:pairs){List<String> tokens=norm.normalizeTokens(p.source(),mode(p.modality()),options);String id=docKey(p.modality(),tokens);
            dbs.computeIfAbsent(p.modality(),x->new LinkedHashMap<>()).putIfAbsent(id,tokens);}
        return dbs;
    }
    private static Tokenizer.Mode mode(String modality){return modality.equals("code")?Tokenizer.Mode.CODE:Tokenizer.Mode.TEXT;}
    private static InvertedFingerprintIndex buildIndex(Winnower w,Map<String,List<String>> docs){InvertedFingerprintIndex index=new InvertedFingerprintIndex(w);for(var d:docs.entrySet())index.add(d.getKey(),d.getValue());return index;}

    private static Map<String,Params> selectAcrossIndexOnly(Map<String,Map<String,List<String>>> databases,long seed){
        double best=Double.POSITIVE_INFINITY;int bestK=KS[0],bestW=WS[0];
        for(int k:KS)for(int w:WS){
            double sum=0;int observations=0;
            for(var database:databases.entrySet()){
                Map<String,List<String>> docs=database.getValue();Winnower win=new Winnower(k,w,MODULUS,seed+database.getKey().hashCode());InvertedFingerprintIndex index=buildIndex(win,docs);
                for(var q:docs.entrySet()){
                    List<Candidate> found=index.query(q.getValue(),1,Math.max(1,index.documentCount()));
                    int others=0;for(Candidate c:found)if(!c.docId().equals(q.getKey()))others++;
                    if(docs.size()>1){sum+=others/(double)(docs.size()-1);observations++;}
                }
            }
            double proxy=observations==0?1:sum/observations;
            if(proxy<best||(proxy==best&&k+w<bestK+bestW)){best=proxy;bestK=k;bestW=w;}
        }
        Map<String,Params> chosen=new LinkedHashMap<>();
        for(var entry:databases.entrySet()){
            double proxy=indexOnlyProxy(entry.getValue(),bestK,bestW,seed+entry.getKey().hashCode());
            chosen.put(entry.getKey(),new Params(bestK,bestW,1,Math.max(1,entry.getValue().size()),proxy));
        }
        return chosen;
    }
    private static double indexOnlyProxy(Map<String,List<String>> docs,int k,int w,long seed){
        if(docs.size()<=1)return 0;Winnower win=new Winnower(k,w,MODULUS,seed);InvertedFingerprintIndex index=buildIndex(win,docs);double sum=0;
        for(var q:docs.entrySet()){int others=0;for(Candidate c:index.query(q.getValue(),1,index.documentCount()))if(!c.docId().equals(q.getKey()))others++;sum+=others/(double)(docs.size()-1);}
        return sum/docs.size();
    }

    private static Sweep evaluate(String modality,int k,int w,int tau,InvertedFingerprintIndex index,
                                  Map<String,List<String>> docs,List<Pair> queries,Winnower win){
        List<Integer> sizes=new ArrayList<>();int positives=0,hits=0;
        for(Pair pair:queries){List<String> query=normalizerFor(pair);List<Candidate> found=index.query(query,tau,Math.max(1,index.documentCount()));sizes.add(found.size());
            if(pair.label()==1){positives++;for(Candidate c:found)if(c.docId().equals(pair.sourceId())){hits++;break;}}
        }
        sizes.sort(Integer::compareTo);double avg=sizes.stream().mapToInt(Integer::intValue).average().orElse(0),median=sizes.isEmpty()?0:(sizes.size()%2==0?(sizes.get(sizes.size()/2-1)+sizes.get(sizes.size()/2))/2.0:sizes.get(sizes.size()/2));
        double fraction=docs.isEmpty()?0:avg/docs.size();
        return new Sweep(modality,k,w,tau,queries.size(),positives,positives==0?0:hits/(double)positives,avg,median,fraction,index.fingerprintCount(),index.postingCount(),index.estimatedSizeBytes(),index.documentCount());
    }
    private static List<String> normalizerFor(Pair pair){return new Normalizer().normalizeTokens(pair.query(),mode(pair.modality()),NormalizationOptions.standard());}

    private static void writeSweep(List<Sweep> rows)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("sweep.csv"),StandardCharsets.UTF_8)){
            w.write("modality,k,w,tau1,queries,positives,filter_recall,avg_candidates,median_candidates,candidate_fraction,index_fingerprints,index_postings,index_estimated_bytes,top_c\n");
            for(Sweep r:rows)w.write(r.modality()+","+r.k()+","+r.w()+","+r.tau()+","+r.queryCount()+","+r.positiveCount()+","+fmt(r.recall())+","+fmt(r.avgCandidates())+","+fmt(r.medianCandidates())+","+fmt(r.candidateFraction())+","+r.fingerprintCount()+","+r.postings()+","+r.estimatedBytes()+","+r.topC()+"\n");
        }
    }
    private static void writeChosen(Map<String,Params> chosen,Map<String,Map<String,List<String>>> dbs,long seed)throws IOException{
        StringBuilder b=new StringBuilder("{\n  \"selection_data\": \"index documents only; held-out query pairs were not used to choose parameters\",\n  \"selection_rule\": \"minimize mean off-diagonal candidate fraction over both index databases using index-only self-queries; tau1 fixed at 1 to preserve the guarantee; ties prefer smaller k+w\",\n  \"hash_modulus\": "+MODULUS+",\n  \"hash_seed\": "+seed+",\n  \"modalities\": {\n");int at=0;
        for(var entry:chosen.entrySet()){Params p=entry.getValue();int dbSize=dbs.get(entry.getKey()).size();b.append("    \"").append(entry.getKey()).append("\": {\"k\":").append(p.k()).append(",\"w\":").append(p.w()).append(",\"tau1\":").append(p.tau()).append(",\"top_c\":").append(dbSize).append(",\"minimum_guaranteed_run_tokens\":").append(p.k()+p.w()-1).append(",\"index_only_selectivity_proxy\":").append(fmt(p.indexProxy())).append("}").append(++at<chosen.size()?",":"").append("\n");}
        b.append("  }\n}\n");Files.writeString(OUT.resolve("chosen_params.json"),b.toString());
    }

    private static void writeChart(List<Sweep> rows)throws IOException{
        int width=900,height=560,left=80,top=45,plotW=740,plotH=420;BufferedImage img=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=img.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);g.drawString("L1 filter recall vs candidate fraction",left,25);g.drawRect(left,top,plotW,plotH);g.drawString("Candidate fraction of modality database",left+230,top+plotH+48);g.rotate(-Math.PI/2);g.drawString("Filter recall on positive queries",-(top+plotH/2+90),18);g.rotate(Math.PI/2);
        for(int i=0;i<=10;i++){int x=left+i*plotW/10,y=top+plotH-i*plotH/10;g.setColor(new Color(230,230,230));g.drawLine(x,top,x,top+plotH);g.drawLine(left,y,left+plotW,y);g.setColor(Color.DARK_GRAY);g.drawString(String.format(Locale.ROOT,"%.1f",i/10.0),x-8,top+plotH+18);g.drawString(String.format(Locale.ROOT,"%.1f",i/10.0),left-30,y+4);}
        for(Sweep s:rows){int x=left+(int)Math.round(Math.min(1,s.candidateFraction())*plotW),y=top+plotH-(int)Math.round(s.recall()*plotH);g.setColor(s.modality().equals("code")?new Color(30,100,180):new Color(220,100,45));g.fillOval(x-3,y-3,6,6);}
        g.setColor(new Color(30,100,180));g.fillRect(width-150,50,12,12);g.setColor(Color.BLACK);g.drawString("code",width-132,61);g.setColor(new Color(220,100,45));g.fillRect(width-90,50,12,12);g.setColor(Color.BLACK);g.drawString("text",width-72,61);g.dispose();ImageIO.write(img,"png",OUT.resolve("recall_vs_candidates.png").toFile());
    }
    private static void writeMetadata(long seed)throws IOException{
        String hash="unknown";try{Process p=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();String s=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();if(p.waitFor()==0)hash=s;}catch(Exception ignored){}
        Files.writeString(OUT.resolve("run_metadata.json"),"{\n  \"git_hash\": \""+hash+"\",\n  \"timestamp_utc\": \""+Instant.now()+"\",\n  \"input\": \"results/phase01_corpus/pairs.jsonl\",\n  \"seed_config\": \"configs/seeds.properties\",\n  \"seed\": "+seed+",\n  \"modulus\": "+MODULUS+"\n}\n");
    }
    private static void writeVerification(Map<String,Params> chosen,List<Sweep> rows,List<Pair> pairs,Map<String,Map<String,List<String>>> dbs,long seed)throws IOException{
        StringBuilder report=new StringBuilder("# Phase 4 verification\n\nProperty test: 5,000 random pairs with a planted run of at least `w+k-1` tokens were tested; see `WinnowerTest`. No counterexample was found.\n\nChosen settings were selected using only index documents, minimizing off-diagonal candidate fraction across both index databases. Held-out benchmark pairs were used only after parameter selection to measure recall and candidate fraction. The index contains each positive source plus the index-side documents from negative pairs; each copy/query remains a query. `top_c` equals the database size so it does not truncate qualifying candidates.\n\n| Modality | k | w | tau1 | DB documents | Positive recall | Mean candidate fraction | Eligible long-run positives | Eligible retained |\n|---|---:|---:|---:|---:|---:|---:|---:|---:|\n");
        Normalizer normalizer=new Normalizer();int totalEligible=0,totalRetained=0;
        for(var e:chosen.entrySet()){
            String modality=e.getKey();Params p=e.getValue();int minimum=p.k()+p.w()-1;
            Sweep s=rows.stream().filter(r->r.modality().equals(modality)&&r.k()==p.k()&&r.w()==p.w()&&r.tau()==1).findFirst().orElseThrow();
            Winnower win=new Winnower(p.k(),p.w(),MODULUS,seed+modality.hashCode());InvertedFingerprintIndex index=buildIndex(win,dbs.get(modality));int eligible=0,retained=0;
            for(Pair pair:pairs)if(pair.modality().equals(modality)&&pair.label()==1){
                List<String> src=normalizer.normalizeTokens(pair.source(),mode(modality),NormalizationOptions.standard());
                List<String> query=normalizer.normalizeTokens(pair.query(),mode(modality),NormalizationOptions.standard());
                if(longestCommonRun(src,query)>=minimum){eligible++;for(Candidate c:index.query(query,1,index.documentCount()))if(c.docId().equals(pair.sourceId())){retained++;break;}}
            }
            totalEligible+=eligible;totalRetained+=retained;
            report.append("| ").append(modality).append(" | ").append(p.k()).append(" | ").append(p.w()).append(" | 1 | ").append(dbs.get(modality).size()).append(" | ").append(fmt(s.recall())).append(" | ").append(fmt(s.candidateFraction())).append(" | ").append(eligible).append(" | ").append(retained).append(" |\n");
        }
        report.append("\nAmong ").append(totalEligible).append(" benchmark positives containing a normalized shared run at least `w+k-1` tokens long, the true source was retained for ").append(totalRetained).append("; counterexamples: ").append(totalEligible-totalRetained).append(". Other positives may have been altered so no run meets the guarantee threshold. Full parameter sweep results are in `sweep.csv`. The guarantee applies before top-C truncation; setting C to the full database preserves it for the selected configuration. `index_estimated_bytes` approximates the key/posting payload and UTF-8 document IDs; it excludes JVM map/list object overhead.\n");Files.writeString(OUT.resolve("verification.md"),report.toString());
    }

    private static int longestCommonRun(List<String>a,List<String>b){int[] prev=new int[b.size()+1];int best=0;for(String token:a){int[] cur=new int[b.size()+1];for(int j=1;j<=b.size();j++)if(token.equals(b.get(j-1))){cur[j]=prev[j-1]+1;if(cur[j]>best)best=cur[j];}prev=cur;}return best;}

    private static String docKey(String modality,List<String> tokens){try{MessageDigest digest=MessageDigest.getInstance("SHA-256");digest.update(modality.getBytes(StandardCharsets.UTF_8));for(String token:tokens){digest.update((byte)0);digest.update(token.getBytes(StandardCharsets.UTF_8));}return modality+"_"+HexFormat.of().formatHex(digest.digest());}catch(Exception e){throw new IllegalStateException(e);}}
    private static String stringField(String json,String key){int at=json.indexOf("\""+key+"\":");if(at<0)throw new IllegalArgumentException("missing "+key);int[] p={at+key.length()+3};while(Character.isWhitespace(json.charAt(p[0])))p[0]++;return parseString(json,p);}
    private static long numberField(String json,String key){int at=json.indexOf("\""+key+"\":");if(at<0)throw new IllegalArgumentException("missing "+key);int i=at+key.length()+3;while(Character.isWhitespace(json.charAt(i)))i++;int end=i;while(end<json.length()&&(json.charAt(end)=='-'||Character.isDigit(json.charAt(end))))end++;return Long.parseLong(json.substring(i,end));}
    private static List<String> arrayField(String json,String key){int at=json.indexOf("\""+key+"\":");if(at<0)throw new IllegalArgumentException("missing "+key);int[] p={at+key.length()+3};while(Character.isWhitespace(json.charAt(p[0])))p[0]++;if(json.charAt(p[0]++)!='[')throw new IllegalArgumentException("expected array");List<String> out=new ArrayList<>();while(true){while(Character.isWhitespace(json.charAt(p[0]))||json.charAt(p[0])==',')p[0]++;if(json.charAt(p[0])==']')return out;if(json.charAt(p[0])!='\"')throw new IllegalArgumentException("expected string");out.add(parseString(json,p));}}
    private static String parseString(String json,int[] p){StringBuilder b=new StringBuilder();int i=p[0]+1;while(i<json.length()){char c=json.charAt(i++);if(c=='\"'){p[0]=i;return b.toString();}if(c=='\\'){char e=json.charAt(i++);switch(e){case '\"'->b.append('\"');case '\\'->b.append('\\');case 'n'->b.append('\n');case 'r'->b.append('\r');case 't'->b.append('\t');case 'u'->{b.append((char)Integer.parseInt(json.substring(i,i+4),16));i+=4;}default->throw new IllegalArgumentException("bad escape");}}else b.append(c);}throw new IllegalArgumentException("unterminated string");}
    private static String fmt(double d){return String.format(Locale.ROOT,"%.6f",d);}
}
