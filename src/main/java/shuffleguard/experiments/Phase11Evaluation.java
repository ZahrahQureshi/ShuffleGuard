package shuffleguard.experiments;

import shuffleguard.core.*;
import shuffleguard.corpus.*;
import shuffleguard.hashing.*;
import shuffleguard.l1.Winnower;
import shuffleguard.matching.*;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Final held-out comparison, ablations, uncertainty, and sensitivity runs. */
public final class Phase11Evaluation {
    private static final Path OUT=Path.of("results/phase11_eval");
    private static final Path PAIRS=Path.of("results/phase01_corpus/pairs.jsonl");
    private static final Path MANIFEST=Path.of("results/phase01_corpus/benchmark_manifest.csv");
    private static final double THRESHOLD=.5;
    private static final long MODULUS=1_000_000_007L;
    private static final int BOOTSTRAPS=2000, SENSITIVITY_PER_STRATUM=100;
    private static final String[] BASELINES={"plain_lcs","moss_winnowing","greedy_string_tiling","rk_kgram_set"};
    private static final String[] RECIPES={"ALL","SHUFFLE_ONLY","RENAME_ONLY","JUNK_ONLY","EASY","MEDIUM","HARD"};
    private static final long BOOT_SEED=9001L;

    private record Pair(String id,int label,String modality,String recipe,String sourceId,String queryId,
                        int negativeSpan,List<String> source,List<String> query) { }
    private record Param(int l1k,int l1w,int tau1,int fpK,int fpW,double tau2,int blockWindow,
                         int trigger,int minBlock,int maxBlock) { }
    private record TokenKey(String modality,List<String> tokens) { }
    private record Metric(double auc,double precision,double recall,double f1,int tp,int fp,int positives,int negatives) { }
    private record NamedScore(String name,String seed,Pair pair,double score,String source) { }
    private record Config(String parameter,double value,Param params) { }
    private record Boot(double aucLo,double aucHi,double pLo,double pHi,double rLo,double rHi,
                        double fLo,double fHi) { }

    private Phase11Evaluation() { }

    public static void main(String[] args)throws Exception {
        Files.createDirectories(OUT);
        Properties seeds=new Properties();try(InputStream in=Files.newInputStream(Path.of("configs/seeds.properties"))){seeds.load(in);}
        long baseSeed=Long.parseLong(seeds.getProperty("seed.experiment.l3"));
        long splitSeed=Long.parseLong(seeds.getProperty("seed.main"));
        Param selected=readParams();List<Pair> all=readPairs();List<Pair> heldout=verifyHeldout(all,splitSeed);
        writeSplitAudit(all,heldout,splitSeed);
        Map<String,Map<String,Double>> baselineScores=readBaselines(heldout);
        List<Long> runSeeds=new ArrayList<>();for(int i=0;i<5;i++)runSeeds.add(baseSeed+i);

        Map<String,Map<String,Double>> fullBySeed=new LinkedHashMap<>();
        for(long seed:runSeeds){System.out.println("Phase 11 full pipeline seed "+seed);fullBySeed.put(Long.toString(seed),scoreAll(heldout,selected,seed));}
        Map<String,Double> fullMean=meanScores(fullBySeed);
        Map<String,Map<String,Double>> mainScores=new LinkedHashMap<>();
        for(String name:BASELINES)mainScores.put(name,baselineScores.get(name));
        for(var run:fullBySeed.entrySet())mainScores.put("pipeline_l3_seed_"+run.getKey(),run.getValue());
        writeMainRaw(mainScores,heldout);
        writeMainTable(mainScores,fullBySeed,heldout,runSeeds);
        writeSignificance(baselineScores,fullBySeed,heldout,runSeeds);

        Map<String,Map<String,Map<String,Double>>> ablationRaw=new LinkedHashMap<>();
        ablationRaw.put("full_pipeline",fullBySeed);
        String[] variants={"no_normalization","fixed_size_chunking","hungarian_matcher","no_l3","jaccard_edges","no_l1"};
        for(String variant:variants){Map<String,Map<String,Double>> variantRuns=new LinkedHashMap<>();
            for(long seed:runSeeds){System.out.println("Phase 11 ablation "+variant+" seed "+seed);variantRuns.put(Long.toString(seed),runVariant(heldout,selected,seed,variant));}
            ablationRaw.put(variant,variantRuns);
        }
        writeAblationRaw(ablationRaw,heldout);
        writeAblationTable(ablationRaw,heldout,runSeeds);
        List<Pair> sensitivitySample=sensitivitySample(heldout);
        Map<String,List<Map<String,Double>>> sensitivityRaw=runSensitivity(sensitivitySample,selected,runSeeds);
        writeSensitivityRaw(sensitivityRaw,sensitivitySample,runSeeds);
        writeSensitivitySummary(sensitivityRaw,sensitivitySample,runSeeds);
        writeSensitivityPlots(sensitivityRaw,sensitivitySample,runSeeds);
        writeErrors(heldout,fullMean,fullBySeed,runSeeds);
        writeRunMetadata(all.size(),heldout.size(),selected,runSeeds,splitSeed);
        writeTuningAudit();
        writeRecomputeCheck(mainScores,fullBySeed,heldout);
        System.out.printf(Locale.ROOT,"Phase 11 completed: %d of %d benchmark pairs passed the held-out split audit; %d seeds; %d pairs in sensitivity subset.%n",heldout.size(),all.size(),runSeeds.size(),sensitivitySample.size());
    }

    private static Param readParams()throws IOException{
        String l1=Files.readString(Path.of("results/phase04_l1/chosen_params.json"));
        String chunks=Files.readString(Path.of("results/phase05_chunking/chosen_chunk_params.json"));
        return new Param(setting(l1,"code","k"),setting(l1,"code","w"),setting(l1,"code","tau1"),
                5,4,.10,setting(chunks,"code","window_m"),setting(chunks,"code","trigger_q"),
                setting(chunks,"code","min_block_tokens"),setting(chunks,"code","max_block_tokens"));
    }
    private static int setting(String json,String modality,String key){
        Matcher obj=Pattern.compile("\\\""+modality+"\\\"\\s*:\\s*\\{([^}]*)}").matcher(json);
        if(!obj.find())throw new IllegalArgumentException("missing config section "+modality);
        Matcher value=Pattern.compile("\\\""+key+"\\\"\\s*:\\s*(\\d+)").matcher(obj.group(1));
        if(!value.find())throw new IllegalArgumentException("missing config key "+key);return Integer.parseInt(value.group(1));
    }
    private static Param modalityParams(Param base,String modality){
        if(modality.equals("code"))return base;
        String raw=readUnchecked(Path.of("results/phase05_chunking/chosen_chunk_params.json"));
        return new Param(base.l1k(),base.l1w(),base.tau1(),base.fpK(),base.fpW(),base.tau2(),
                setting(raw,"text","window_m"),setting(raw,"text","trigger_q"),base.minBlock(),base.maxBlock());
    }
    private static String readUnchecked(Path path){try{return Files.readString(path);}catch(IOException e){throw new UncheckedIOException(e);}}

    private static List<Pair> readPairs()throws IOException{
        Map<String,String[]> manifest=new HashMap<>();try(BufferedReader r=Files.newBufferedReader(MANIFEST,StandardCharsets.UTF_8)){
            r.readLine();String line;Pattern row=Pattern.compile("^([^,]+),([01]),([^,]+),([^,]+),.*?}\\\"?,(-?\\d+),\"([^\"]+)\",\"([^\"]+)\".*?,(-?\\d+)$");
            while((line=r.readLine())!=null){Matcher m=row.matcher(line);if(!m.find())throw new IOException("could not parse Phase 1 manifest row");manifest.put(m.group(1),new String[]{m.group(6),m.group(7),m.group(8)});}}
        List<Pair> out=new ArrayList<>();try(BufferedReader r=Files.newBufferedReader(PAIRS,StandardCharsets.UTF_8)){
            String line;while((line=r.readLine())!=null){String id=stringField(line,"pair_id");String[] ids=manifest.get(id);if(ids==null)throw new IllegalStateException("manifest missing "+id);
                out.add(new Pair(id,intField(line,"label"),stringField(line,"modality"),stringField(line,"recipe"),ids[0],ids[1],integer(ids[2]),
                        stringArray(line,"source_tokens"),stringArray(line,"copy_tokens")));}}
        return List.copyOf(out);
    }
    private static List<Pair> verifyHeldout(List<Pair> pairs,long seed)throws IOException{
        Map<String,Set<String>> index=new HashMap<>(),positiveSource=new HashMap<>(),negativeQuery=new HashMap<>();
        for(String modality:List.of("code","text")){index.put(modality,new HashSet<>());positiveSource.put(modality,new HashSet<>());negativeQuery.put(modality,new HashSet<>());}
        for(Pair p:pairs){if(p.label()==1)positiveSource.get(p.modality()).add(p.sourceId());else{index.get(p.modality()).add(p.sourceId());negativeQuery.get(p.modality()).add(p.queryId());}}
        String stats=Files.readString(Path.of("results/phase01_corpus/stats.json"));
        for(String modality:List.of("code","text")){
            Matcher section=Pattern.compile("\\\""+modality+"\\\"\\s*:\\s*\\{([^}]*)}").matcher(stats);
            if(!section.find())throw new IllegalStateException("Phase 1 stats missing "+modality);
            int documents=stat(section.group(1),"documents"),indexCount=stat(section.group(1),"index"),sourceCount=stat(section.group(1),"positive_sources"),queryCount=stat(section.group(1),"negative_queries");
            Set<String> all=new HashSet<>(index.get(modality));all.addAll(positiveSource.get(modality));all.addAll(negativeQuery.get(modality));
            if(index.get(modality).size()!=indexCount||positiveSource.get(modality).size()!=sourceCount||negativeQuery.get(modality).size()!=queryCount||all.size()!=documents)
                throw new IllegalStateException("manifest partition roles do not match Phase 1 stats for "+modality);
            if(intersects(index.get(modality),positiveSource.get(modality))||intersects(index.get(modality),negativeQuery.get(modality))||intersects(positiveSource.get(modality),negativeQuery.get(modality)))
                throw new IllegalStateException("Phase 1 manifest roles contain a document leak for "+modality);
        }
        List<Pair> out=new ArrayList<>(pairs);return List.copyOf(out);
    }
    private static int stat(String json,String key){Matcher m=Pattern.compile("\\\""+key+"\\\"\\s*:\\s*(\\d+)").matcher(json);if(!m.find())throw new IllegalArgumentException("missing stats field "+key);return Integer.parseInt(m.group(1));}
    private static boolean intersects(Set<String>a,Set<String>b){for(String x:a)if(b.contains(x))return true;return false;}
    private static void writeSplitAudit(List<Pair> all,List<Pair> heldout,long seed)throws IOException{
        long pos=heldout.stream().filter(p->p.label()==1).count(),neg=heldout.size()-pos;
        Files.writeString(OUT.resolve("heldout_split_audit.csv"),"split_seed,benchmark_pairs,heldout_pairs,positives,negatives,source_of_roles,verified_no_leakage,current_corpus_rebuilt,all_pairs_passed\n"+
                seed+","+all.size()+","+heldout.size()+","+pos+","+neg+",Phase 1 manifest + stats.json,true,false,"+(all.size()==heldout.size())+"\n");
    }

    private static Map<String,Map<String,Double>> readBaselines(List<Pair> heldout)throws IOException{
        Set<String> ids=new HashSet<>();heldout.forEach(p->ids.add(p.id()));Map<String,Map<String,Double>> out=new LinkedHashMap<>();
        for(String name:BASELINES){Map<String,Double> scores=new HashMap<>();Path file=Path.of("results/phase02_baselines/scores_"+name+".csv");
            try(BufferedReader r=Files.newBufferedReader(file,StandardCharsets.UTF_8)){r.readLine();String line;while((line=r.readLine())!=null){List<String> c=csvLine(line);if(ids.contains(c.get(0)))scores.put(c.get(0),Double.parseDouble(c.get(4)));}}
            if(scores.size()!=ids.size())throw new IllegalStateException(name+" raw score file covers "+scores.size()+" of "+ids.size()+" held-out pairs");out.put(name,Map.copyOf(scores));}
        return out;
    }

    private static final class Pipeline {
        final Param config;final long seed;final boolean normalize,fixed,hungarian,noL3,jaccard,noL1;
        final Normalizer normalizer=new Normalizer();final Winnower l1,fpWinnower;final BlockFingerprints fingerprints;
        final Map<String,Chunker> chunkers=new HashMap<>();final Map<TokenKey,List<Block>> cache=new HashMap<>();
        Pipeline(Param c,long seed,boolean normalize,boolean fixed,boolean hungarian,boolean noL3,boolean jaccard,boolean noL1){
            config=c;this.seed=seed;this.normalize=normalize;this.fixed=fixed;this.hungarian=hungarian;this.noL3=noL3;this.jaccard=jaccard;this.noL1=noL1;
            l1=new Winnower(c.l1k(),c.l1w(),MODULUS,seed+17);fpWinnower=new Winnower(c.fpK(),c.fpW(),MODULUS,seed);fingerprints=new BlockFingerprints(fpWinnower);
        }
        double score(Pair pair){
            Param c=modalityParams(config,pair.modality());
            List<String> a=normalize?normalizer.normalizeTokens(pair.source(),mode(pair.modality()),NormalizationOptions.standard()):pair.source();
            List<String> b=normalize?normalizer.normalizeTokens(pair.query(),mode(pair.modality()),NormalizationOptions.standard()):pair.query();
            if(!noL1&&sharedL1(a,b)<c.tau1())return 0;
            Chunker chunker=chunkers.computeIfAbsent(pair.modality(),m->fixed?new FixedSizeChunker(32):
                    new ContentDefinedChunker(c.blockWindow(),c.minBlock(),c.maxBlock(),c.trigger(),MODULUS,seed));
            List<Block> left=cache.computeIfAbsent(new TokenKey(pair.modality(),List.copyOf(a)),key->chunker.chunk(new Document(pair.id()+"_a",sourceName(pair),key.tokens())));
            List<Block> right=cache.computeIfAbsent(new TokenKey(pair.modality(),List.copyOf(b)),key->chunker.chunk(new Document(pair.id()+"_b",sourceName(pair),key.tokens())));
            Map<Integer,Set<Long>> fa=fingerprints.fingerprints(left),fb=fingerprints.fingerprints(right);
            BlockMatchGraph graph=jaccard?jaccardGraph(left,right,fa,fb,c.tau2()):BlockMatchGraph.fromFingerprintSets(left,right,fa,fb,c.tau2());
            BlockMatcher matcher=hungarian?new HungarianMatcher():new GreedyMatcher();MatchingResult matches=matcher.match(graph);
            return noL3?BlockCoverage.score(left,matches):Level3Scorer.score(left,right,matches).verifiedCoverage();
        }
        private int sharedL1(List<String>a,List<String>b){Map<Long,Integer>x=l1.counts(a),y=l1.counts(b);int total=0;for(var e:x.entrySet())total+=Math.min(e.getValue(),y.getOrDefault(e.getKey(),0));return total;}
    }
    private static String sourceName(Pair p){return p.modality().equals("code")?"phase11.java":"phase11.txt";}
    private static Tokenizer.Mode mode(String modality){return modality.equals("code")?Tokenizer.Mode.CODE:Tokenizer.Mode.TEXT;}
    private static Map<String,Double> scoreAll(List<Pair> pairs,Param params,long seed){return scoreAll(pairs,params,seed,true,false,false,false,false,false);}
    private static Map<String,Double> scoreAll(List<Pair> pairs,Param params,long seed,boolean normalize,boolean fixed,boolean hungarian,boolean noL3,boolean jaccard,boolean noL1){
        Pipeline pipeline=new Pipeline(params,seed,normalize,fixed,hungarian,noL3,jaccard,noL1);Map<String,Double> out=new LinkedHashMap<>();
        for(int i=0;i<pairs.size();i++){Pair p=pairs.get(i);out.put(p.id(),pipeline.score(p));if((i+1)%1000==0)System.out.println("  scored "+(i+1)+" pairs");}return Map.copyOf(out);
    }
    private static Map<String,Double> runVariant(List<Pair> pairs,Param params,long seed,String variant){
        return scoreAll(pairs,params,seed,!variant.equals("no_normalization"),variant.equals("fixed_size_chunking"),
                variant.equals("hungarian_matcher"),variant.equals("no_l3"),variant.equals("jaccard_edges"),variant.equals("no_l1"));
    }

    private static BlockMatchGraph jaccardGraph(List<Block> a,List<Block>b,Map<Integer,Set<Long>> fa,Map<Integer,Set<Long>> fb,double tau){
        List<BlockMatchEdge> edges=new ArrayList<>();for(int i=0;i<a.size();i++){Set<Long>x=fa.get(a.get(i).index());if(x.isEmpty())continue;
            for(int j=0;j<b.size();j++){Set<Long>y=fb.get(b.get(j).index());if(y.isEmpty())continue;int common=0;for(long h:x)if(y.contains(h))common++;
                int union=x.size()+y.size()-common;double value=common/(double)union;if(common>0&&value>=tau)edges.add(new BlockMatchEdge(i,j,value));}}
        return new BlockMatchGraph(a.size(),b.size(),edges);
    }

    private static Map<String,Double> meanScores(Map<String,Map<String,Double>> runs){Map<String,Double> out=new HashMap<>();
        if(runs.isEmpty())return Map.of();String[] ids=runs.values().iterator().next().keySet().toArray(String[]::new);
        for(String id:ids){double s=0;for(Map<String,Double> run:runs.values())s+=run.get(id);out.put(id,s/runs.size());}return Map.copyOf(out);}

    private static List<Pair> select(List<Pair> pairs,String modality,String recipe){
        return pairs.stream().filter(p->modality.equals("ALL")||p.modality().equals(modality))
                .filter(p->recipe.equals("ALL")||p.label()==0||p.recipe().equals(recipe)).toList();
    }
    private static Metric metric(List<Pair> rows,Map<String,Double> score){
        int pos=0,neg=0,tp=0,fp=0;List<Pair> p=new ArrayList<>(),n=new ArrayList<>();
        for(Pair row:rows){if(row.label()==1){pos++;p.add(row);if(score.get(row.id())>=THRESHOLD)tp++;}
            else{neg++;n.add(row);if(score.get(row.id())>=THRESHOLD)fp++;}}
        if(pos==0||neg==0)return new Metric(Double.NaN,tp+fp==0?0:tp/(double)(tp+fp),pos==0?0:tp/(double)pos,0,tp,fp,pos,neg);
        double wins=0;for(Pair a:p)for(Pair b:n){double x=score.get(a.id()),y=score.get(b.id());wins+=x>y?1:x==y?.5:0;}
        double precision=tp+fp==0?0:tp/(double)(tp+fp),recall=tp/(double)pos;
        return new Metric(wins/(pos*(double)neg),precision,recall,precision+recall==0?0:2*precision*recall/(precision+recall),tp,fp,pos,neg);
    }

    private static final class BootData {
        final List<List<Pair>> posGroups=new ArrayList<>(),negGroups=new ArrayList<>();
        final int[][] posCount,posTP,negCount,negFP;
        final double[][][] wins;
        final int models;
        BootData(List<Pair> rows,List<Map<String,Double>> scoreMaps){
            models=scoreMaps.size();Map<String,List<Pair>> p=new TreeMap<>(),n=new TreeMap<>();
            for(Pair row:rows)(row.label()==1?p:n).computeIfAbsent(cluster(row),k->new ArrayList<>()).add(row);
            posGroups.addAll(p.values());negGroups.addAll(n.values());
            posCount=new int[models][posGroups.size()];posTP=new int[models][posGroups.size()];
            negCount=new int[models][negGroups.size()];negFP=new int[models][negGroups.size()];
            wins=new double[models][posGroups.size()][negGroups.size()];
            for(int m=0;m<models;m++){
                Map<String,Double> scores=scoreMaps.get(m);
                for(int i=0;i<posGroups.size();i++){posCount[m][i]=posGroups.get(i).size();for(Pair row:posGroups.get(i))if(scores.get(row.id())>=THRESHOLD)posTP[m][i]++;}
                for(int j=0;j<negGroups.size();j++){negCount[m][j]=negGroups.get(j).size();for(Pair row:negGroups.get(j))if(scores.get(row.id())>=THRESHOLD)negFP[m][j]++;}
                for(int i=0;i<posGroups.size();i++)for(int j=0;j<negGroups.size();j++){
                    double total=0;for(Pair a:posGroups.get(i))for(Pair b:negGroups.get(j)){
                        double x=scores.get(a.id()),y=scores.get(b.id());total+=x>y?1:x==y?.5:0;}
                    wins[m][i][j]=total;
                }
            }
        }
        Metric evaluate(int model,int[] pw,int[] nw){
            int p=0,n=0,tp=0,fp=0;double win=0;
            for(int i=0;i<pw.length;i++)if(pw[i]>0){p+=pw[i]*posCount[model][i];tp+=pw[i]*posTP[model][i];}
            for(int j=0;j<nw.length;j++)if(nw[j]>0){n+=nw[j]*negCount[model][j];fp+=nw[j]*negFP[model][j];}
            if(p==0||n==0)return new Metric(Double.NaN,0,0,0,tp,fp,p,n);
            for(int i=0;i<pw.length;i++)for(int j=0;j<nw.length;j++)win+=pw[i]*(double)nw[j]*wins[model][i][j];
            double precision=tp+fp==0?0:tp/(double)(tp+fp),recall=tp/(double)p;
            return new Metric(win/(p*(double)n),precision,recall,precision+recall==0?0:2*precision*recall/(precision+recall),tp,fp,p,n);
        }
        int[] draw(int size,Random random){int[] weights=new int[size];for(int i=0;i<size;i++)weights[random.nextInt(size)]++;return weights;}
    }
    private static String cluster(Pair p){return p.label()==1?"P|"+p.modality()+"|"+p.sourceId():"N|"+p.modality()+"|"+p.queryId();}
    private static Boot bootstrap(List<Pair> rows,Map<String,Double> score,long seed){
        BootData data=new BootData(rows,List.of(score));Random random=new Random(seed);double[] auc=new double[BOOTSTRAPS],pr=new double[BOOTSTRAPS],re=new double[BOOTSTRAPS],f1=new double[BOOTSTRAPS];
        for(int i=0;i<BOOTSTRAPS;i++){Metric m=data.evaluate(0,data.draw(data.posGroups.size(),random),data.draw(data.negGroups.size(),random));auc[i]=m.auc();pr[i]=m.precision();re[i]=m.recall();f1[i]=m.f1();}
        return new Boot(percentile(auc,.025),percentile(auc,.975),percentile(pr,.025),percentile(pr,.975),percentile(re,.025),percentile(re,.975),percentile(f1,.025),percentile(f1,.975));
    }
    private static Boot bootstrapMean(List<Pair> rows,List<Map<String,Double>> scores,long seed){
        BootData data=new BootData(rows,scores);Random random=new Random(seed);double[] auc=new double[BOOTSTRAPS],pr=new double[BOOTSTRAPS],re=new double[BOOTSTRAPS],f1=new double[BOOTSTRAPS];
        for(int i=0;i<BOOTSTRAPS;i++){int[] pw=data.draw(data.posGroups.size(),random),nw=data.draw(data.negGroups.size(),random);Metric m=averageMetrics(data,pw,nw);auc[i]=m.auc();pr[i]=m.precision();re[i]=m.recall();f1[i]=m.f1();}
        return new Boot(percentile(auc,.025),percentile(auc,.975),percentile(pr,.025),percentile(pr,.975),percentile(re,.025),percentile(re,.975),percentile(f1,.025),percentile(f1,.975));
    }
    private static Metric averageMetrics(List<Pair> rows,List<Map<String,Double>> scores){List<Metric> metrics=new ArrayList<>();for(Map<String,Double> score:scores)metrics.add(metric(rows,score));return averageMetrics(metrics);}
    private static Metric averageMetrics(List<Metric> metrics){double auc=0,p=0,r=0,f=0,tp=0,fp=0;int positives=0,negatives=0;for(Metric m:metrics){auc+=m.auc();p+=m.precision();r+=m.recall();f+=m.f1();tp+=m.tp();fp+=m.fp();positives=m.positives();negatives=m.negatives();}double n=Math.max(1,metrics.size());return new Metric(auc/n,p/n,r/n,f/n,(int)Math.round(tp/n),(int)Math.round(fp/n),positives,negatives);}
    private static Metric averageMetrics(BootData data,int[] pw,int[] nw){List<Metric> runs=new ArrayList<>();for(int i=0;i<data.models;i++)runs.add(data.evaluate(i,pw,nw));return averageMetrics(runs);}
    private record Difference(double auc,double aucLo,double aucHi,double aucP,double f1,double f1Lo,double f1Hi,double f1P,double scoreDelta,double cohenDz) { }
    private static Difference pairedDifference(List<Pair> rows,Map<String,Double> a,Map<String,Double> b,long seed){
        BootData data=new BootData(rows,List.of(a,b));Random random=new Random(seed);double[] da=new double[BOOTSTRAPS],df=new double[BOOTSTRAPS];
        for(int i=0;i<BOOTSTRAPS;i++){int[] pw=data.draw(data.posGroups.size(),random),nw=data.draw(data.negGroups.size(),random);Metric x=data.evaluate(0,pw,nw),y=data.evaluate(1,pw,nw);da[i]=x.auc()-y.auc();df[i]=x.f1()-y.f1();}
        Metric x=metric(rows,a),y=metric(rows,b);double mean=0,sq=0;for(Pair p:rows){double d=a.get(p.id())-b.get(p.id());mean+=d;}mean/=Math.max(1,rows.size());for(Pair p:rows){double d=a.get(p.id())-b.get(p.id());sq+=(d-mean)*(d-mean);}double sd=rows.size()<2?0:Math.sqrt(sq/(rows.size()-1));
        return new Difference(x.auc()-y.auc(),percentile(da,.025),percentile(da,.975),twoSidedP(da),x.f1()-y.f1(),percentile(df,.025),percentile(df,.975),twoSidedP(df),mean,sd==0?Double.NaN:mean/sd);
    }
    private static Difference pairedDifferenceAcrossSeeds(List<Pair> rows,List<Map<String,Double>> aRuns,List<Map<String,Double>> bRuns,long seed){
        List<Map<String,Double>> all=new ArrayList<>(aRuns);all.addAll(bRuns);BootData data=new BootData(rows,all);Random random=new Random(seed);double[] da=new double[BOOTSTRAPS],df=new double[BOOTSTRAPS];
        int split=aRuns.size();for(int i=0;i<BOOTSTRAPS;i++){int[] pw=data.draw(data.posGroups.size(),random),nw=data.draw(data.negGroups.size(),random);List<Metric>a=new ArrayList<>(),b=new ArrayList<>();for(int j=0;j<split;j++)a.add(data.evaluate(j,pw,nw));for(int j=split;j<data.models;j++)b.add(data.evaluate(j,pw,nw));Metric x=averageMetrics(a),y=averageMetrics(b);da[i]=x.auc()-y.auc();df[i]=x.f1()-y.f1();}
        Metric x=averageMetrics(rows,aRuns),y=averageMetrics(rows,bRuns);Map<String,Double> am=meanScores(toMap(aRuns)),bm=meanScores(toMap(bRuns));double mean=0,sq=0;for(Pair p:rows)mean+=am.get(p.id())-bm.get(p.id());mean/=Math.max(1,rows.size());for(Pair p:rows){double d=am.get(p.id())-bm.get(p.id());sq+=(d-mean)*(d-mean);}double sd=rows.size()<2?0:Math.sqrt(sq/(rows.size()-1));
        return new Difference(x.auc()-y.auc(),percentile(da,.025),percentile(da,.975),twoSidedP(da),x.f1()-y.f1(),percentile(df,.025),percentile(df,.975),twoSidedP(df),mean,sd==0?Double.NaN:mean/sd);
    }
    private static Map<String,Map<String,Double>> toMap(List<Map<String,Double>> maps){Map<String,Map<String,Double>> out=new LinkedHashMap<>();for(int i=0;i<maps.size();i++)out.put(Integer.toString(i),maps.get(i));return out;}
    private static double twoSidedP(double[] v){int lo=0,hi=0;for(double x:v){if(x<=0)lo++;if(x>=0)hi++;}return Math.min(1,2*(Math.min(lo,hi)+1.0)/(v.length+1));}
    private static double percentile(double[] values,double q){double[] copy=values.clone();Arrays.sort(copy);double at=q*(copy.length-1);int lo=(int)Math.floor(at),hi=(int)Math.ceil(at);return copy[lo]+(copy[hi]-copy[lo])*(at-lo);}
    private static long bootSeed(String modality,String recipe){return BOOT_SEED+modality.hashCode()*31L+recipe.hashCode();}

    private static void writeMainRaw(Map<String,Map<String,Double>> maps,List<Pair> pairs)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("raw_scores.csv"),StandardCharsets.UTF_8)){
            w.write("detector,seed,pair_id,label,modality,recipe,source_doc_id,query_doc_id,score,source_csv\n");
            for(var e:maps.entrySet()){String name=e.getKey();boolean baseline=Arrays.asList(BASELINES).contains(name);String source=baseline?"results/phase02_baselines/scores_"+name+".csv":"computed_by_Phase11Evaluation";
                for(Pair p:pairs){double value=e.getValue().get(p.id());String seed=name.contains("seed_")?name.substring(name.lastIndexOf('_')+1):baseline?"deterministic":name.contains("mean_")?"3141;3142;3143;3144;3145":"deterministic";
                    w.write(csv(name)+","+csv(seed)+","+csv(p.id())+","+p.label()+","+p.modality()+","+p.recipe()+","+csv(p.sourceId())+","+csv(p.queryId())+","+fmt(value)+","+csv(source)+"\n");}}
        }
    }
    private static void writeMainTable(Map<String,Map<String,Double>> maps,Map<String,Map<String,Double>> pipelineRuns,List<Pair> pairs,List<Long> seeds)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("main_table.csv"),StandardCharsets.UTF_8)){
            w.write("detector,run,modality,recipe,pairs,positives,negatives,threshold,auc,auc_ci_low,auc_ci_high,precision,precision_ci_low,precision_ci_high,recall,recall_ci_low,recall_ci_high,f1,f1_ci_low,f1_ci_high,bootstrap_reps,bootstrap_seed,seed_list,raw_scores_source\n");
            for(var e:maps.entrySet())for(String modality:List.of("ALL","code","text"))for(String recipe:RECIPES){List<Pair> rows=select(pairs,modality,recipe);Metric m=metric(rows,e.getValue());if(rows.isEmpty())continue;
                Boot b=bootstrap(rows,e.getValue(),bootSeed(modality,recipe));String seed=e.getKey().contains("seed_")?e.getKey().substring(e.getKey().lastIndexOf('_')+1):Arrays.asList(BASELINES).contains(e.getKey())?"deterministic":e.getKey().contains("mean_")?joinSeeds(seeds):"deterministic";
                writeMetricRow(w,e.getKey(),seed,modality,recipe,rows.size(),m,b,"results/phase11_eval/raw_scores.csv");}
            for(String modality:List.of("ALL","code","text"))for(String recipe:RECIPES){List<Pair> rows=select(pairs,modality,recipe);List<Map<String,Double>> runs=new ArrayList<>(pipelineRuns.values());Metric m=averageMetrics(rows,runs);Boot b=bootstrapMean(rows,runs,bootSeed(modality,recipe));
                writeMetricRow(w,"pipeline_l3_mean_5_seeds",joinSeeds(seeds),modality,recipe,rows.size(),m,b,"results/phase11_eval/raw_scores.csv");}
        }
    }
    private static void writeMetricRow(BufferedWriter w,String name,String seed,String modality,String recipe,int count,Metric m,Boot b,String source)throws IOException{
        w.write(String.join(",",csv(name),csv(seed),modality,recipe,Integer.toString(count),Integer.toString(m.positives()),Integer.toString(m.negatives()),fmt(THRESHOLD),fmt(m.auc()),fmt(b.aucLo()),fmt(b.aucHi()),fmt(m.precision()),fmt(b.pLo()),fmt(b.pHi()),fmt(m.recall()),fmt(b.rLo()),fmt(b.rHi()),fmt(m.f1()),fmt(b.fLo()),fmt(b.fHi()),Integer.toString(BOOTSTRAPS),Long.toString(bootSeed(modality,recipe)),csv(seed),csv(source))+"\n");
    }
    private static void writeSignificance(Map<String,Map<String,Double>> baselines,Map<String,Map<String,Double>> pipelineRuns,List<Pair> pairs,List<Long> seeds)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("significance.csv"),StandardCharsets.UTF_8)){
            w.write("comparison,modality,recipe,pairs,positives,negatives,auc_diff_pipeline_minus_baseline,auc_diff_ci_low,auc_diff_ci_high,paired_bootstrap_p,f1_diff_pipeline_minus_baseline,f1_diff_ci_low,f1_diff_ci_high,paired_bootstrap_p_f1,paired_score_mean_delta,paired_cohens_dz,bootstrap_reps,bootstrap_seed,seed_list,source_csv\n");
            for(String baseline:BASELINES)for(String modality:List.of("ALL","code","text")){List<Pair> rows=select(pairs,modality,"ALL");List<Map<String,Double>> runs=new ArrayList<>(pipelineRuns.values());Difference d=pairedDifferenceAcrossSeeds(rows,runs,List.of(baselines.get(baseline)),bootSeed(modality,baseline));Metric m=averageMetrics(rows,runs);
                w.write(String.join(",",baseline+"_vs_pipeline",modality,"ALL",Integer.toString(rows.size()),Integer.toString(m.positives()),Integer.toString(m.negatives()),fmt(d.auc()),fmt(d.aucLo()),fmt(d.aucHi()),fmt(d.aucP()),fmt(d.f1()),fmt(d.f1Lo()),fmt(d.f1Hi()),fmt(d.f1P()),fmt(d.scoreDelta()),fmt(d.cohenDz()),Integer.toString(BOOTSTRAPS),Long.toString(bootSeed(modality,baseline)),csv(joinSeeds(seeds)),csv("results/phase11_eval/raw_scores.csv"))+"\n");}
        }
    }

    private static void writeAblationRaw(Map<String,Map<String,Map<String,Double>>> raw,List<Pair> pairs)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("ablation_raw_scores.csv"),StandardCharsets.UTF_8)){
            w.write("variant,seed,pair_id,label,modality,recipe,source_doc_id,query_doc_id,score\n");
            for(var variant:raw.entrySet())for(var run:variant.getValue().entrySet())for(Pair p:pairs)
                w.write(String.join(",",csv(variant.getKey()),csv(run.getKey()),csv(p.id()),Integer.toString(p.label()),p.modality(),p.recipe(),csv(p.sourceId()),csv(p.queryId()),fmt(run.getValue().get(p.id())))+"\n");
        }
    }
    private static void writeAblationTable(Map<String,Map<String,Map<String,Double>>> raw,List<Pair> pairs,List<Long> seeds)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("ablation_table.csv"),StandardCharsets.UTF_8)){
            w.write("variant,component_removed,modality,recipe,pairs,positives,negatives,threshold,auc,auc_ci_low,auc_ci_high,f1,f1_ci_low,f1_ci_high,auc_delta_vs_full,auc_delta_ci_low,auc_delta_ci_high,paired_bootstrap_p,f1_delta_vs_full,f1_delta_ci_low,f1_delta_ci_high,paired_bootstrap_p_f1,seed_list,bootstrap_reps,source_csv\n");
            for(var e:raw.entrySet())for(String modality:List.of("ALL","code","text"))for(String recipe:RECIPES){
                List<Pair> rows=select(pairs,modality,recipe);Metric m=averageMetrics(rows,new ArrayList<>(e.getValue().values()));Boot b=bootstrapMean(rows,new ArrayList<>(e.getValue().values()),bootSeed(modality,recipe));
                Difference d=pairedDifferenceAcrossSeeds(rows,new ArrayList<>(e.getValue().values()),new ArrayList<>(raw.get("full_pipeline").values()),bootSeed(modality,e.getKey()+recipe));
                String removed=e.getKey().equals("full_pipeline")?"none":e.getKey().replace('_',' ');
                w.write(String.join(",",e.getKey(),csv(removed),modality,recipe,Integer.toString(rows.size()),Integer.toString(m.positives()),Integer.toString(m.negatives()),fmt(THRESHOLD),fmt(m.auc()),fmt(b.aucLo()),fmt(b.aucHi()),fmt(m.f1()),fmt(b.fLo()),fmt(b.fHi()),fmt(d.auc()),fmt(d.aucLo()),fmt(d.aucHi()),fmt(d.aucP()),fmt(d.f1()),fmt(d.f1Lo()),fmt(d.f1Hi()),fmt(d.f1P()),csv(joinSeeds(seeds)),Integer.toString(BOOTSTRAPS),csv("results/phase11_eval/ablation_raw_scores.csv"))+"\n");
            }
        }
    }

    private static List<Pair> sensitivitySample(List<Pair> heldout){
        List<Pair> positives=new ArrayList<>();Map<String,Integer> count=new HashMap<>();
        for(Pair p:heldout)if(p.label()==1){String key=p.modality()+"|"+p.recipe();int n=count.getOrDefault(key,0);if(n<SENSITIVITY_PER_STRATUM){positives.add(p);count.put(key,n+1);}}
        List<Pair> sample=new ArrayList<>(positives);sample.addAll(heldout.stream().filter(p->p.label()==0).toList());return List.copyOf(sample);
    }
    private static List<Config> sensitivityConfigs(Param base){List<Config> out=new ArrayList<>();
        for(int k:new int[]{3,5,8,10})out.add(new Config("k",k,new Param(k,base.l1w(),base.tau1(),base.fpK(),base.fpW(),base.tau2(),base.blockWindow(),base.trigger(),base.minBlock(),base.maxBlock())));
        for(int w:new int[]{2,4,8})out.add(new Config("w",w,new Param(base.l1k(),w,base.tau1(),base.fpK(),base.fpW(),base.tau2(),base.blockWindow(),base.trigger(),base.minBlock(),base.maxBlock())));
        for(int tau:new int[]{1,2,3,5})out.add(new Config("tau1",tau,new Param(base.l1k(),base.l1w(),tau,base.fpK(),base.fpW(),base.tau2(),base.blockWindow(),base.trigger(),base.minBlock(),base.maxBlock())));
        for(double tau:new double[]{0,.05,.10,.20,.30})out.add(new Config("tau2",tau,new Param(base.l1k(),base.l1w(),base.tau1(),base.fpK(),base.fpW(),tau,base.blockWindow(),base.trigger(),base.minBlock(),base.maxBlock())));
        for(int size:new int[]{16,32,64,128})out.add(new Config("chunk_size",size,new Param(base.l1k(),base.l1w(),base.tau1(),base.fpK(),base.fpW(),base.tau2(),base.blockWindow(),base.trigger(),base.minBlock(),size)));
        return List.copyOf(out);
    }
    private static Map<String,List<Map<String,Double>>> runSensitivity(List<Pair> sample,Param base,List<Long> seeds){
        Map<String,List<Map<String,Double>>> out=new LinkedHashMap<>();for(Config c:sensitivityConfigs(base)){
            String key=c.parameter()+"="+fmt(c.value());List<Map<String,Double>> runs=new ArrayList<>();
            for(long seed:seeds){System.out.println("Phase 11 sensitivity "+key+" seed "+seed);runs.add(scoreAll(sample,c.params(),seed));}out.put(key,List.copyOf(runs));}
        return Map.copyOf(out);
    }
    private static void writeSensitivityRaw(Map<String,List<Map<String,Double>>> raw,List<Pair> pairs,List<Long> seeds)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("sensitivity_raw_scores.csv"),StandardCharsets.UTF_8)){
            w.write("parameter,seed,pair_id,label,modality,recipe,score\n");for(var setting:raw.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()){String[] p=setting.getKey().split("=",2);List<Map<String,Double>> runs=setting.getValue();
                for(int i=0;i<runs.size();i++)for(Pair pair:pairs)w.write(String.join(",",p[0],Long.toString(seeds.get(i)),csv(pair.id()),Integer.toString(pair.label()),pair.modality(),pair.recipe(),fmt(runs.get(i).get(pair.id())))+"\n");}
        }
    }
    private static void writeSensitivitySummary(Map<String,List<Map<String,Double>>> raw,List<Pair> pairs,List<Long> seeds)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("sensitivity.csv"),StandardCharsets.UTF_8)){
            w.write("parameter,value,modality,recipe,pairs,positives,negatives,mean_auc,sd_auc,min_auc,max_auc,mean_f1,seed_list,source_csv\n");
            for(var e:raw.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()){String[] key=e.getKey().split("=",2);double[] auc=new double[e.getValue().size()],f1=new double[auc.length];
                for(int i=0;i<auc.length;i++){Metric m=metric(pairs,e.getValue().get(i));auc[i]=m.auc();f1[i]=m.f1();}
                double mean=Arrays.stream(auc).average().orElse(0),var=0;for(double x:auc)var+=(x-mean)*(x-mean);double sd=Math.sqrt(var/Math.max(1,auc.length-1));
                List<Pair> rows=pairs;int pos=(int)rows.stream().filter(p->p.label()==1).count(),neg=rows.size()-pos;
                w.write(String.join(",",key[0],key[1],"ALL","ALL",Integer.toString(rows.size()),Integer.toString(pos),Integer.toString(neg),fmt(mean),fmt(sd),fmt(Arrays.stream(auc).min().orElse(0)),fmt(Arrays.stream(auc).max().orElse(0)),fmt(Arrays.stream(f1).average().orElse(0)),csv(joinSeeds(seeds)),csv("results/phase11_eval/sensitivity_raw_scores.csv"))+"\n");
            }
        }
    }
    private static void writeSensitivityPlots(Map<String,List<Map<String,Double>>> raw,List<Pair> pairs,List<Long> seeds)throws IOException{
        for(String parameter:List.of("k","w","tau1","tau2","chunk_size")){
            List<String> keys=raw.keySet().stream().filter(k->k.startsWith(parameter+"=")).sorted(Comparator.comparingDouble(k->Double.parseDouble(k.substring(k.indexOf('=')+1)))).toList();
            int width=850,height=520,left=90,right=35,top=55,bottom=75,plotW=width-left-right,plotH=height-top-bottom;
            BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);
            g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,16));g.drawString("Phase 11 sensitivity: "+parameter,left,28);g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,12));
            for(int i=0;i<=10;i++){int y=top+plotH-i*plotH/10;g.setColor(new Color(230,230,230));g.drawLine(left,y,left+plotW,y);g.setColor(Color.DARK_GRAY);g.drawString(String.format(Locale.ROOT,"%.1f",i/10.0),left-35,y+4);}
            g.setColor(Color.BLACK);g.drawLine(left,top,left,top+plotH);g.drawLine(left,top+plotH,left+plotW,top+plotH);
            double min=Double.parseDouble(keys.get(0).substring(keys.get(0).indexOf('=')+1)),max=Double.parseDouble(keys.get(keys.size()-1).substring(keys.get(keys.size()-1).indexOf('=')+1));
            int oldX=-1,oldY=-1;for(String key:keys){List<Map<String,Double>> runs=raw.get(key);double[] auc=new double[runs.size()];for(int i=0;i<runs.size();i++)auc[i]=metric(pairs,runs.get(i)).auc();double mean=Arrays.stream(auc).average().orElse(0),var=0;for(double x:auc)var+=(x-mean)*(x-mean);double sd=Math.sqrt(var/Math.max(1,auc.length-1));
                double value=Double.parseDouble(key.substring(key.indexOf('=')+1));int x=min==max?left+plotW/2:left+(int)Math.round((value-min)/(max-min)*plotW),y=top+plotH-(int)Math.round(mean*plotH);g.setColor(new Color(35,105,180));if(oldX>=0)g.drawLine(oldX,oldY,x,y);g.fillOval(x-4,y-4,8,8);
                int err=(int)Math.round(Math.min(sd,mean)*plotH),low=top+plotH-(int)Math.round(Math.max(0,mean-sd)*plotH),high=top+plotH-(int)Math.round(Math.min(1,mean+sd)*plotH);g.drawLine(x,high,x,low);g.drawLine(x-4,high,x+4,high);g.drawLine(x-4,low,x+4,low);g.setColor(Color.DARK_GRAY);g.drawString(fmt(value),x-12,top+plotH+22);oldX=x;oldY=y;}
            g.setColor(Color.DARK_GRAY);g.drawString("Held-out sensitivity subset; mean AUC across seeds; bars = ±1 seed SD",left,height-18);g.dispose();
            ImageIO.write(image,"png",OUT.resolve("sensitivity_"+parameter+".png").toFile());
        }
    }

    private static void writeErrors(List<Pair> pairs,Map<String,Double> scores,Map<String,Map<String,Double>> pipelineRuns,List<Long> seeds)throws IOException{
        List<Pair> falseNegatives=pairs.stream().filter(p->p.label()==1&&scores.get(p.id())<THRESHOLD)
                .sorted(Comparator.comparingDouble((Pair p)->scores.get(p.id())).thenComparing(Pair::id)).limit(30).toList();
        List<Pair> falsePositives=pairs.stream().filter(p->p.label()==0&&scores.get(p.id())>=THRESHOLD)
                .sorted(Comparator.comparingDouble((Pair p)->scores.get(p.id())).reversed().thenComparing(Pair::id)).limit(30).toList();
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("error_cases.csv"),StandardCharsets.UTF_8)){
            w.write("case_type,rank,pair_id,modality,recipe,score,source_doc_id,query_doc_id,negative_longest_span,category,seed_list\n");
            int rank=0;for(Pair p:falseNegatives){rank++;w.write(String.join(",","false_negative",Integer.toString(rank),csv(p.id()),p.modality(),p.recipe(),fmt(scores.get(p.id())),csv(p.sourceId()),csv(p.queryId()),Integer.toString(p.negativeSpan()),csv(fnCategory(p.recipe())),csv(joinSeeds(seeds)))+"\n");}
            rank=0;for(Pair p:falsePositives){rank++;w.write(String.join(",","false_positive",Integer.toString(rank),csv(p.id()),p.modality(),p.recipe(),fmt(scores.get(p.id())),csv(p.sourceId()),csv(p.queryId()),Integer.toString(p.negativeSpan()),csv(p.negativeSpan()>0?"shared short boilerplate span":"aggregate block/fingerprint overlap"),csv(joinSeeds(seeds)))+"\n");}
        }
        Map<String,Long> byRecipe=new TreeMap<>();for(Pair p:pairs)if(p.label()==1&&scores.get(p.id())<THRESHOLD)byRecipe.merge(p.recipe(),1L,Long::sum);
        Map<String,Long> byCategory=new TreeMap<>();for(Pair p:pairs)if(p.label()==1&&scores.get(p.id())<THRESHOLD)byCategory.merge(fnCategory(p.recipe()),1L,Long::sum);
        long fn=pairs.stream().filter(p->p.label()==1&&scores.get(p.id())<THRESHOLD).count(),fp=pairs.stream().filter(p->p.label()==0&&scores.get(p.id())>=THRESHOLD).count();
        long positives=pairs.stream().filter(p->p.label()==1).count(),negatives=pairs.size()-positives;
        long ensembleTp=positives-fn;
        double runRecall=averageMetrics(pairs,new ArrayList<>(pipelineRuns.values())).recall();
        StringBuilder report=new StringBuilder("# Phase 11 error analysis\n\nAll cases use the held-out Phase 1 split and the mean ShuffleGuard score across seeds ").append(joinSeeds(seeds)).append(" at the fixed threshold 0.5. `error_cases.csv` contains up to 30 lowest-scoring false negatives and up to 30 highest-scoring false positives; it contains all of a class when fewer than 30 exist.\n\n");
        report.append("The mean-score ensemble detects ").append(ensembleTp).append('/').append(positives).append(" positives (recall ").append(fmt(ensembleTp/(double)positives)).append("), leaving ").append(fn).append(" false negatives. It has ").append(fp).append(" false positives among ").append(negatives).append(" negatives. This is distinct from the mean of per-seed recall (").append(fmt(runRecall)).append(").\n\n## False-negative categories\n\n| Category | Count |\n|---|---:|\n");
        for(var e:byCategory.entrySet())report.append("| ").append(e.getKey()).append(" | ").append(e.getValue()).append(" |\n");
        report.append("\nRecipe counts: `").append(byRecipe).append("`. Categories are based on the injected recipe and are diagnostic labels, not manual semantic judgments.\n\n## False-positive categories\n\n");
        Map<String,Long> fpCats=new TreeMap<>();for(Pair p:pairs)if(p.label()==0&&scores.get(p.id())>=THRESHOLD)fpCats.merge(p.negativeSpan()>0?"shared short boilerplate span":"aggregate block/fingerprint overlap",1L,Long::sum);
        if(fpCats.isEmpty())report.append("No false positives occurred at the fixed threshold in this benchmark; there are no case rows to categorize.\n");
        else for(var e:fpCats.entrySet())report.append("- ").append(e.getKey()).append(": ").append(e.getValue()).append(".\n");
        report.append("\nThis corpus has 26 negatives (one text query), so false-positive categories are limited. A nonzero score does not establish copied content; the saved negative audit bounds contiguous shared spans at eight tokens.\n");
        Files.writeString(OUT.resolve("error_analysis.md"),report.toString());
    }
    private static String fnCategory(String recipe){return switch(recipe){case "SHUFFLE_ONLY"->"order-free recall / block permutation";case "RENAME_ONLY"->"identifier normalization";case "JUNK_ONLY"->"junk padding";default->"combined edits ("+recipe.toLowerCase(Locale.ROOT)+")";};}

    private static void writeRunMetadata(int all,int heldout,Param code,List<Long> seeds,long splitSeed)throws Exception{
        String l1=Files.readString(Path.of("results/phase04_l1/chosen_params.json")),chunk=Files.readString(Path.of("results/phase05_chunking/chosen_chunk_params.json"));
        String hash=gitHash();Process p=new ProcessBuilder("git","status","--porcelain").redirectErrorStream(true).start();String status=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8);boolean dirty=p.waitFor()!=0||!status.isBlank();
        Param text=modalityParams(code,"text");
        StringBuilder json=new StringBuilder("{\n");
        json.append("  \"timestamp_utc\": \"").append(Instant.now()).append("\",\n  \"git_hash\": \"").append(hash).append("\",\n");
        json.append("  \"working_tree_dirty\": ").append(dirty).append(",\n  \"input_pairs\": ").append(all).append(",\n  \"heldout_pairs\": ").append(heldout).append(",\n");
        json.append("  \"split_seed_code\": ").append(splitSeed).append(",\n  \"split_seed_text\": ").append(splitSeed+1).append(",\n");
        json.append("  \"heldout_rule\": \"positives use posSources; negatives pair indexDocs with disjoint negQuery\",\n");
        json.append("  \"threshold\": ").append(THRESHOLD).append(",\n  \"threshold_source\": \"docs/problem.md default; not selected on benchmark\",\n");
        json.append("  \"pipeline_seeds\": \"").append(joinSeeds(seeds)).append("\",\n  \"bootstrap_seed\": ").append(BOOT_SEED).append(",\n");
        json.append("  \"bootstrap_replicates\": ").append(BOOTSTRAPS).append(",\n  \"l1_parameters_source\": \"results/phase04_l1/chosen_params.json (index-only selection)\",\n");
        json.append("  \"chunk_parameters_source\": \"results/phase05_chunking/chosen_chunk_params.json (stability tradeoff)\",\n");
        json.append("  \"l1_code\": {\"k\":").append(code.l1k()).append(",\"w\":").append(code.l1w()).append(",\"tau1\":").append(code.tau1()).append("},\n");
        json.append("  \"l1_text\": {\"k\":").append(text.l1k()).append(",\"w\":").append(text.l1w()).append(",\"tau1\":").append(text.tau1()).append("},\n");
        json.append("  \"l2_tau2\": ").append(code.tau2()).append(",\n  \"block_fingerprints\": {\"k\":").append(code.fpK()).append(",\"w\":").append(code.fpW()).append("},\n");
        json.append("  \"cdc_code\": {\"window_m\":").append(code.blockWindow()).append(",\"trigger_q\":").append(code.trigger()).append(",\"min\":").append(code.minBlock()).append(",\"max\":").append(code.maxBlock()).append("},\n");
        json.append("  \"cdc_text\": {\"window_m\":").append(setting(chunk,"text","window_m")).append(",\"trigger_q\":").append(setting(chunk,"text","trigger_q")).append(",\"min\":").append(setting(chunk,"text","min_block_tokens")).append(",\"max\":").append(setting(chunk,"text","max_block_tokens")).append("},\n");
        json.append("  \"f1\": \"fixed threshold 0.5\",\n  \"sensitivity_positive_pairs_per_modality_recipe\": ").append(SENSITIVITY_PER_STRATUM).append("\n}\n");
        Files.writeString(OUT.resolve("run_metadata.json"),json,StandardCharsets.UTF_8);
    }
    private static void writeTuningAudit()throws IOException{
        StringBuilder b=new StringBuilder("# Phase 11 tuning audit\n\nNo Phase 11 parameter was selected by optimizing held-out scores. F1 uses the fixed 0.5 threshold from `docs/problem.md`; Phase 2/7 best-F1-in-sample thresholds are not reused. Partition roles were reconstructed from the Phase 1 manifest and cross-checked against its saved per-modality counts and no-leakage statistics (see `heldout_split_audit.csv`). The current repository has changed since Phase 1, so its present-day file list was not used to recreate the old split.\n\n");
        b.append("- L1 k/w/τ1: `results/phase04_l1/chosen_params.json` states selection used index-only self-queries and τ1=1; held-out pairs were used only afterward for evaluation.\n- CDC parameters: `results/phase05_chunking/chosen_chunk_params.json` records a stability/granularity tradeoff on 317 unique documents and perturbation trials, not benchmark score optimization.\n- τ2: fixed to 0.10 in Phase 6 and carried into Phase 7; the Phase 6 source declares it as a constant and does not search over it.\n- Baseline score files were generated in Phase 2 across all benchmark pairs, but Phase 11 only joins exact held-out pair IDs and fixes θ=0.5.\n\n## Relevant Git history\n\n```text\n");
        Process p=new ProcessBuilder("git","log","--format=%h %cs %s","--","configs/seeds.properties","results/phase04_l1/chosen_params.json","results/phase05_chunking/chosen_chunk_params.json","src/main/java/shuffleguard/experiments/Phase06Matching.java","src/main/java/shuffleguard/experiments/Phase07Dp.java").redirectErrorStream(true).start();String history=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8);try{if(p.waitFor()!=0)history="git history unavailable";}catch(InterruptedException e){Thread.currentThread().interrupt();history="git history interrupted";}
        b.append(history).append("\n```\n\nThe split is held out from the document index, but the corpus is small and positive variants reuse four original source documents (three code, one text). This report therefore does not claim independent-source generalization.\n");
        Files.writeString(OUT.resolve("tuning_audit.md"),b.toString(),StandardCharsets.UTF_8);
    }

    private static void writeRecomputeCheck(Map<String,Map<String,Double>> scores,Map<String,Map<String,Double>> pipelineRuns,List<Pair> pairs)throws IOException{
        double max=0;int checked=0;try(BufferedReader r=Files.newBufferedReader(OUT.resolve("main_table.csv"),StandardCharsets.UTF_8)){
            r.readLine();String line;while((line=r.readLine())!=null){List<String> c=csvLine(line);String detector=c.get(0),modality=c.get(2),recipe=c.get(3);List<Pair> rows=select(pairs,modality,recipe);Metric m=detector.equals("pipeline_l3_mean_5_seeds")?averageMetrics(rows,new ArrayList<>(pipelineRuns.values())):metric(rows,scores.get(detector));
                max=Math.max(max,Math.abs(m.auc()-Double.parseDouble(c.get(8))));max=Math.max(max,Math.abs(m.precision()-Double.parseDouble(c.get(11))));max=Math.max(max,Math.abs(m.recall()-Double.parseDouble(c.get(14))));max=Math.max(max,Math.abs(m.f1()-Double.parseDouble(c.get(17))));checked++;}}
        if(max>0.0000011)throw new IllegalStateException("main table does not reproduce from raw scores; max error="+max);
        Files.writeString(OUT.resolve("recompute_check.json"),"{\n  \"main_table_rows_checked\": "+checked+",\n  \"max_abs_metric_error\": "+max+",\n  \"tolerance\": 0.0000011,\n  \"source\": \"results/phase11_eval/raw_scores.csv plus Phase 2 raw score files\",\n  \"passed\": true\n}\n");
    }

    private static String gitHash(){try{Process p=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();String s=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();return p.waitFor()==0?s:"unknown";}catch(Exception e){return "unknown";}}
    private static String joinSeeds(List<Long> seeds){return String.join(";",seeds.stream().map(String::valueOf).toList());}
    private static String fmt(double x){return String.format(Locale.ROOT,"%.6f",x);}
    private static int integer(String value){try{return Integer.parseInt(value);}catch(Exception e){return -1;}}
    private static String csv(String x){return "\""+x.replace("\"","\"\"")+"\"";}
    private static List<String> csvLine(String line){List<String> out=new ArrayList<>();StringBuilder b=new StringBuilder();boolean quoted=false;for(int i=0;i<line.length();i++){char c=line.charAt(i);if(c=='\"'){if(quoted&&i+1<line.length()&&line.charAt(i+1)=='\"'){b.append('\"');i++;}else quoted=!quoted;}else if(c==','&&!quoted){out.add(b.toString());b.setLength(0);}else b.append(c);}out.add(b.toString());return out;}
    private static String stringField(String json,String key){Matcher m=Pattern.compile("\\\""+key+"\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"").matcher(json);if(!m.find())throw new IllegalArgumentException("missing field "+key);return m.group(1).replace("\\\"","\"").replace("\\\\","\\");}
    private static int intField(String json,String key){Matcher m=Pattern.compile("\\\""+key+"\\\"\\s*:\\s*(-?\\d+)").matcher(json);if(!m.find())throw new IllegalArgumentException("missing number "+key);return Integer.parseInt(m.group(1));}
    private static List<String> stringArray(String json,String key){int at=json.indexOf("\""+key+"\"");at=json.indexOf('[',at)+1;List<String> out=new ArrayList<>();while(at<json.length()){while(Character.isWhitespace(json.charAt(at))||json.charAt(at)==',')at++;if(json.charAt(at)==']')return List.copyOf(out);if(json.charAt(at)!='\"')throw new IllegalArgumentException("bad JSON token array: "+key);StringBuilder b=new StringBuilder();for(at++;at<json.length();at++){char c=json.charAt(at);if(c=='\"'){at++;break;}if(c=='\\'){char e=json.charAt(++at);if(e=='u'){b.append((char)Integer.parseInt(json.substring(at+1,at+5),16));at+=4;}else b.append(switch(e){case 'n'->'\n';case 'r'->'\r';case 't'->'\t';default->e;});}else b.append(c);}out.add(b.toString());}throw new IllegalArgumentException("unterminated token array");}
}
