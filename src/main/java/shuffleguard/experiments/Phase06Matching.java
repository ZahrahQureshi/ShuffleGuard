package shuffleguard.experiments;

import shuffleguard.core.*;
import shuffleguard.l1.Winnower;
import shuffleguard.matching.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

public final class Phase06Matching {
    private static final Path INPUT=Path.of("results/phase01_corpus/pairs.jsonl");
    private static final Path OUT=Path.of("results/phase06_matching");
    private static final long MODULUS=1_000_000_007L;
    private static final double TAU2=.10;
    private static final int POSITIVE_SAMPLE_PER_MODALITY=100;
    private record Pair(String id,int label,String modality,String recipe,List<String> source,List<String> copy,List<Integer> truth){}
    private record Row(String pairId,String matcher,String modality,int label,double coverage,double weight,double runtimeMs,int size){}

    public static void main(String[] args)throws Exception{
        Files.createDirectories(OUT);
        Map<String,Chunker> chunkers=Map.of(
                "code",new ContentDefinedChunker(3,8,64,64,MODULUS,3141),
                "text",new ContentDefinedChunker(5,8,64,32,MODULUS,3141));
        BlockFingerprints fp=new BlockFingerprints(new Winnower(5,4,MODULUS,3141));
        List<BlockMatcher> matchers=List.of(new GreedyMatcher(),new HopcroftKarpMatcher(),new HungarianMatcher());
        List<Pair> pairs=samplePairs();Map<List<String>,List<Block>> cache=new HashMap<>();List<Row> rows=new ArrayList<>();Pair example=null;MatchingResult exampleMatch=null;
        for(Pair pair:pairs){List<Block> a=blocks(pair.source(),"source",pair.modality(),chunkers,cache);List<Block> b=blocks(pair.copy(),"copy",pair.modality(),chunkers,cache);
                BlockMatchGraph graph=BlockMatchGraph.fromBlocks(a,b,fp,TAU2);
                for(BlockMatcher matcher:matchers){long start=System.nanoTime();MatchingResult result=matcher.match(graph);double elapsed=(System.nanoTime()-start)/1_000_000.0;double coverage=BlockCoverage.score(a,result);rows.add(new Row(pair.id(),matcher.name(),pair.modality(),pair.label(),coverage,result.totalWeight(),elapsed,result.size()));
                    if(example==null&&pair.label()==1&&pair.recipe().equals("SHUFFLE_ONLY")&&matcher.name().equals("hungarian")){example=pair;exampleMatch=result;}}
        }
        writeComparison(rows,matchers);writeShuffleExample(example,exampleMatch);writeGapChart(rows);writeMetadata(rows.size()/matchers.size());
        System.out.println("Phase 6 scored "+(rows.size()/matchers.size())+" benchmark pairs with "+matchers.size()+" matchers");
    }

    private static List<Pair> samplePairs()throws IOException{
        Map<String,List<String>> positives=new HashMap<>();Map<String,Integer> seen=new HashMap<>();List<String> negatives=new ArrayList<>();String exampleLine=null;Random random=new Random(62026);
        try(BufferedReader reader=Files.newBufferedReader(INPUT,StandardCharsets.UTF_8)){String line;while((line=reader.readLine())!=null){int label=intField(line,"label");String modality=stringField(line,"modality");if(label==0)negatives.add(line);else{int count=seen.merge(modality,1,Integer::sum);List<String> bucket=positives.computeIfAbsent(modality,x->new ArrayList<>());if(bucket.size()<POSITIVE_SAMPLE_PER_MODALITY)bucket.add(line);else{int slot=random.nextInt(count);if(slot<POSITIVE_SAMPLE_PER_MODALITY)bucket.set(slot,line);}}if(exampleLine==null&&label==1&&stringField(line,"recipe").equals("SHUFFLE_ONLY"))exampleLine=line;}}
        List<Pair> out=new ArrayList<>();for(String line:negatives)out.add(parse(line));for(String modality:List.of("code","text"))for(String line:positives.getOrDefault(modality,List.of()))out.add(parse(line));
        if(exampleLine!=null){Pair example=parse(exampleLine);boolean included=false;for(Pair pair:out)if(pair.id().equals(example.id()))included=true;if(!included)out.add(example);}
        return List.copyOf(out);
    }

    private static List<Block> blocks(List<String> tokens,String id,String modality,Map<String,Chunker> chunkers,Map<List<String>,List<Block>> cache){
        List<Block> result=cache.get(tokens);if(result!=null)return result;
        result=chunkers.get(modality).chunk(new Document(id,id+".txt",tokens));cache.put(List.copyOf(tokens),result);return result;
    }

    private static Pair parse(String json){
        return new Pair(stringField(json,"pair_id"),intField(json,"label"),stringField(json,"modality"),stringField(json,"recipe"),stringArray(json,"source_tokens"),stringArray(json,"copy_tokens"),intArray(json,"true_permutation"));
    }
    private static String stringField(String json,String key){int at=json.indexOf("\""+key+"\"");if(at<0)return "";at=json.indexOf(':',at)+1;while(Character.isWhitespace(json.charAt(at)))at++;if(json.charAt(at)!='\"')return "";StringBuilder out=new StringBuilder();for(int i=at+1;i<json.length();i++){char c=json.charAt(i);if(c=='\"')return out.toString();if(c=='\\'){char e=json.charAt(++i);if(e=='u'){out.append((char)Integer.parseInt(json.substring(i+1,i+5),16));i+=4;}else out.append(switch(e){case 'n'->'\n';case 'r'->'\r';case 't'->'\t';default->e;});}else out.append(c);}return out.toString();}
    private static int intField(String json,String key){int at=json.indexOf("\""+key+"\"");at=json.indexOf(':',at)+1;while(Character.isWhitespace(json.charAt(at)))at++;int end=at;while(end<json.length()&&Character.isDigit(json.charAt(end)))end++;return Integer.parseInt(json.substring(at,end));}
    private static List<String> stringArray(String json,String key){int at=arrayStart(json,key);List<String> out=new ArrayList<>();while(at<json.length()){while(at<json.length()&&(Character.isWhitespace(json.charAt(at))||json.charAt(at)==','))at++;if(json.charAt(at)==']')return List.copyOf(out);if(json.charAt(at)!='\"')throw new IllegalArgumentException("expected string in "+key);StringBuilder value=new StringBuilder();for(at++;at<json.length();at++){char c=json.charAt(at);if(c=='\"'){at++;break;}if(c=='\\'){char e=json.charAt(++at);if(e=='u'){value.append((char)Integer.parseInt(json.substring(at+1,at+5),16));at+=4;}else value.append(switch(e){case 'n'->'\n';case 'r'->'\r';case 't'->'\t';default->e;});}else value.append(c);}out.add(value.toString());}throw new IllegalArgumentException("unterminated array "+key);}
    private static List<Integer> intArray(String json,String key){int at=arrayStart(json,key);List<Integer> out=new ArrayList<>();while(at<json.length()){while(at<json.length()&&(Character.isWhitespace(json.charAt(at))||json.charAt(at)==','))at++;if(json.charAt(at)==']')return List.copyOf(out);int end=at;if(json.charAt(at)=='-')end++;while(end<json.length()&&Character.isDigit(json.charAt(end)))end++;out.add(Integer.parseInt(json.substring(at,end)));at=end;}return List.of();}
    private static int arrayStart(String json,String key){int at=json.indexOf("\""+key+"\"");if(at<0)throw new IllegalArgumentException("missing "+key);at=json.indexOf('[',at);return at+1;}

    private static void writeComparison(List<Row> rows,List<BlockMatcher> matchers)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("matcher_comparison.csv"),StandardCharsets.UTF_8)){
            w.write("matcher,modality,pairs,positives,negatives,auc,mean_coverage,mean_weight,mean_edge_weight_gap_to_hungarian,mean_coverage_gap_to_hungarian,mean_runtime_ms,mean_matched_blocks\n");
            for(String modality:List.of("code","text","all"))for(BlockMatcher matcher:matchers){List<Row> subset=rows.stream().filter(r->modality.equals("all")||r.modality().equals(modality)).filter(r->r.matcher().equals(matcher.name())).toList();if(subset.isEmpty())continue;long pos=subset.stream().filter(r->r.label()==1).count(),neg=subset.size()-pos;
                double weightGap=subset.stream().mapToDouble(r->rows.stream().filter(h->h.pairId().equals(r.pairId())&&h.matcher().equals("hungarian")).mapToDouble(Row::weight).findFirst().orElse(r.weight())-r.weight()).average().orElse(0);
                double coverageGap=subset.stream().mapToDouble(r->rows.stream().filter(h->h.pairId().equals(r.pairId())&&h.matcher().equals("hungarian")).mapToDouble(Row::coverage).findFirst().orElse(r.coverage())-r.coverage()).average().orElse(0);
                w.write(matcher.name()+","+modality+","+subset.size()+","+pos+","+neg+","+fmt(auc(subset))+","+fmt(subset.stream().mapToDouble(Row::coverage).average().orElse(0))+","+fmt(subset.stream().mapToDouble(Row::weight).average().orElse(0))+","+fmt(weightGap)+","+fmt(coverageGap)+","+fmt(subset.stream().mapToDouble(Row::runtimeMs).average().orElse(0))+","+fmt(subset.stream().mapToInt(Row::size).average().orElse(0))+"\n");
            }
        }
    }
    private static double auc(List<Row> rows){List<Row> sorted=new ArrayList<>(rows);sorted.sort(Comparator.comparingDouble(Row::coverage));double rankSum=0;int positives=0,negatives=0;for(Row row:rows)if(row.label()==1)positives++;else negatives++;if(positives==0||negatives==0)return Double.NaN;for(int i=0;i<sorted.size();){int j=i+1;while(j<sorted.size()&&Double.compare(sorted.get(i).coverage(),sorted.get(j).coverage())==0)j++;double rank=(i+1+j)/2.0;for(int k=i;k<j;k++)if(sorted.get(k).label()==1)rankSum+=rank;i=j;}return (rankSum-positives*(positives+1)/2.0)/(positives*(double)negatives);}

    private static void writeShuffleExample(Pair pair,MatchingResult matching)throws IOException{
        if(pair==null){Files.writeString(OUT.resolve("shuffle_report_examples.json"),"[]\n");return;}ShuffleReport report=ShuffleReport.from(matching);
        ShuffleReport known=ShuffleReport.from(new MatchingResult(List.of(new BlockPairMatch(0,2,1),new BlockPairMatch(1,0,1),new BlockPairMatch(2,3,1),new BlockPairMatch(3,1,1)),4));
        String json="{\n  \"pair_id\": \""+pair.id()+"\",\n  \"recipe\": \""+pair.recipe()+"\",\n  \"true_injector_block_permutation\": "+pair.truth()+",\n  \"matched_block_permutation\": "+report.permutation()+",\n  \"matched_permutation_granularity\": \"selected CDC blocks; it may differ from the injector's original blocks\",\n  \"kendall_tau\": "+report.kendallTau()+",\n  \"crossings\": "+report.crossings()+",\n  \"matched_pairs\": "+matching.size()+",\n  \"known_permutation_property_example\": {\"true\": [2,0,3,1], \"recovered\": "+known.permutation()+", \"kendall_tau\": "+known.kendallTau()+"}\n}\n";Files.writeString(OUT.resolve("shuffle_report_examples.json"),json);
    }
    private static void writeGapChart(List<Row> rows)throws IOException{
        int width=850,height=480,left=90,top=55,bottom=70;BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);g.drawString("Mean edge-weight gap to Hungarian",left,28);String[] methods={"greedy","hopcroft_karp"},mods={"code","text"};double max=.01;double[][] values=new double[2][2];for(int i=0;i<2;i++)for(int j=0;j<2;j++){String method=methods[i],mod=mods[j];List<Row> ss=rows.stream().filter(r->r.matcher().equals(method)&&r.modality().equals(mod)).toList();values[i][j]=ss.stream().mapToDouble(r->rows.stream().filter(h->h.pairId().equals(r.pairId())&&h.matcher().equals("hungarian")).mapToDouble(h->Math.max(0,h.weight()-r.weight())).findFirst().orElse(0)).average().orElse(0);max=Math.max(max,values[i][j]);}
        int chartH=height-top-bottom,chartW=width-left-35;Color[] c={new Color(40,105,185),new Color(220,115,45)};for(int t=0;t<=5;t++){int y=top+chartH-t*chartH/5;g.setColor(new Color(225,225,225));g.drawLine(left,y,width-35,y);g.setColor(Color.BLACK);g.drawString(fmt(max*t/5),35,y+5);}int groupW=chartW/4,bw=groupW/3;int k=0;for(int i=0;i<2;i++)for(int j=0;j<2;j++){int h=(int)(values[i][j]/max*chartH),x=left+k*groupW+groupW/3;g.setColor(c[i]);g.fillRect(x,top+chartH-h,bw,h);g.setColor(Color.BLACK);g.drawString(methods[i]+"/"+mods[j],left+k*groupW,top+chartH+22);k++;}g.dispose();ImageIO.write(image,"png",OUT.resolve("greedy_vs_optimal_gap.png").toFile());
    }
    private static void writeMetadata(int pairs)throws IOException{String hash="unknown";try{Process p=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();String s=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();if(p.waitFor()==0)hash=s;}catch(Exception ignored){}Files.writeString(OUT.resolve("run_metadata.json"),"{\n  \"git_hash\": \""+hash+"\",\n  \"timestamp_utc\": \""+Instant.now()+"\",\n  \"input\": \""+INPUT.toString().replace((char)92,'/')+"\",\n  \"pairs_scored\": "+pairs+",\n  \"positive_sampling\": \"seeded reservoir sample of up to 100 per modality; all negatives included\",\n  \"tau2\": "+TAU2+",\n  \"fingerprint_k\": 5,\n  \"fingerprint_window\": 4\n}\n");}
    private static String fmt(double value){return String.format(Locale.ROOT,"%.6f",value);}
}
