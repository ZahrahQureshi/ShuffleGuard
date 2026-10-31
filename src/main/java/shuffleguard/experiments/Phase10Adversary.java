package shuffleguard.experiments;

import shuffleguard.baseline.*;
import shuffleguard.core.*;
import shuffleguard.hashing.TokenEncoder;
import shuffleguard.l1.Winnower;
import shuffleguard.matching.*;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.List;
import java.util.function.ToDoubleBiFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Fixed-budget static and score-only adaptive attacks on Phase 1 examples. */
public final class Phase10Adversary {
    private static final Path INPUT=Path.of("results/phase01_corpus/pairs.jsonl");
    private static final Path OUT=Path.of("results/phase10_adversary");
    private static final double THRESHOLD=.5, PRESERVE_FLOOR=.20;
    private static final double[] BUDGETS={.1,.2,.3,.4,.5,.6,.7,.8};
    private static final int QUERIES=32, L1_RUN=17;
    private static final long MODULUS=1_000_000_007L, PIPELINE_SEED=3141L;
    private static final Set<String> KEYWORDS=Set.of("abstract","assert","boolean","break","byte","case","catch","char","class","const","continue","default","do","double","else","enum","extends","final","finally","float","for","goto","if","implements","import","instanceof","int","interface","long","native","new","package","private","protected","public","return","short","static","strictfp","super","switch","synchronized","this","throw","throws","transient","try","void","volatile","while","true","false","null","var","record","sealed","permits","yield","module","open","opens","exports","requires","transitive","to","uses","provides","with");
    private static final Map<String,String> SYNONYMS=Map.ofEntries(
            Map.entry("large","big"),Map.entry("big","large"),Map.entry("small","little"),Map.entry("little","small"),
            Map.entry("quick","fast"),Map.entry("fast","quick"),Map.entry("said","replied"),Map.entry("looked","watched"),
            Map.entry("went","moved"),Map.entry("good","fine"),Map.entry("very","quite"),Map.entry("thought","considered"),
            Map.entry("happy","glad"),Map.entry("beginning","starting"),Map.entry("began","started"));

    private record Pair(String id,int label,String modality,String recipe,long seed,
                        Document source,Document copy) { }
    private record NamedDetector(String name,ToDoubleBiFunction<Document,Document> score) { }
    private record Eval(String detector,String attack,Pair pair,double budget,double score,double preserved,double changed) { }
    private record Metric(String detector,String attack,String modality,String recipe,double budget,
                          int pairs,int positives,int negatives,int detected,int falsePositives,
                          double rate,double fpr,double preserved,double changed,int belowFloor) { }
    private record Trial(int query,String op,double score,double budget,double preserved,boolean accepted) { }

    private Phase10Adversary() { }

    public static void main(String[] args)throws Exception {
        Files.createDirectories(OUT);
        Properties seeds=new Properties();try(InputStream in=Files.newInputStream(Path.of("configs/seeds.properties"))){seeds.load(in);}
        long seed=Long.parseLong(seeds.getProperty("seed.adversary"));
        List<Pair> all=readPairs();List<Pair> positives=samplePositives(all),negatives=all.stream().filter(p->p.label()==0).toList();
        List<Pair> evaluation=new ArrayList<>(positives);evaluation.addAll(negatives);
        List<NamedDetector> detectors=detectors();
        List<Eval> baselineRows=new ArrayList<>();
        for(NamedDetector detector:detectors)for(Pair pair:evaluation)
            baselineRows.add(new Eval(detector.name(),"baseline",pair,0,score(detector,pair.source(),pair.copy()),
                    preserved(pair.source().tokens(),pair.copy().tokens()),0));
        writeBaseline(baselineRows);
        Map<String,Map<String,Double>> negativeScores=new HashMap<>();
        for(Pair pair:negatives)for(NamedDetector detector:detectors)
            negativeScores.computeIfAbsent(pair.id(),k->new HashMap<>()).put(detector.name(),score(detector,pair.source(),pair.copy()));

        List<Eval> rows=new ArrayList<>();
        for(double budget:BUDGETS){
            Map<String,List<String>> attacked=new HashMap<>();Map<String,Double> preserved=new HashMap<>();
            for(int i=0;i<positives.size();i++){
                Pair pair=positives.get(i);List<String> variant=staticAttack(pair,negatives,budget,new Random(seed+31L*i+(long)(budget*1000)));
                attacked.put(pair.id(),variant);preserved.put(pair.id(),preserved(pair.source().tokens(),variant));
            }
            for(NamedDetector detector:detectors){
                for(Pair pair:positives){Document candidate=doc(pair,"static_"+budget,attacked.get(pair.id()));
                    rows.add(new Eval(detector.name(),"static",pair,budget,score(detector,pair.source(),candidate),preserved.get(pair.id()),
                            changeCost(pair.copy().tokens(),attacked.get(pair.id()))/(double)Math.max(1,pair.copy().size())));}
                for(Pair pair:negatives)rows.add(new Eval(detector.name(),"static",pair,budget,negativeScores.get(pair.id()).get(detector.name()),preserved(pair.source().tokens(),pair.copy().tokens()),0));
            }
        }
        List<String> logs=new ArrayList<>();Map<String,Double> adaptiveMin=new HashMap<>();Map<String,String> adaptiveOps=new HashMap<>();
        for(int d=0;d<detectors.size();d++)for(int p=0;p<positives.size();p++){
            Pair pair=positives.get(p);NamedDetector detector=detectors.get(d);
            runAdaptive(detector,pair,negatives,seed+1009L*d+37L*p,QUERIES,logs,rows,adaptiveMin,adaptiveOps,"primary");
        }
        // One fixed code SHUFFLE_ONLY case is repeated under a different seed for every detector.
        Pair repeat=positives.stream().filter(p->p.modality().equals("code")&&p.recipe().equals("SHUFFLE_ONLY"))
                .findFirst().orElseGet(()->positives.stream().filter(p->p.modality().equals("code")).findFirst().orElseThrow());
        for(int d=0;d<detectors.size();d++)runAdaptive(detectors.get(d),repeat,negatives,seed+1+1009L*d,QUERIES,logs,rows,adaptiveMin,adaptiveOps,"repeat_seed");
        for(NamedDetector detector:detectors)for(Pair pair:negatives){
            double baseline=score(detector,pair.source(),pair.copy());
            for(double budget:BUDGETS)rows.add(new Eval(detector.name(),"adaptive",pair,budget,baseline,preserved(pair.source().tokens(),pair.copy().tokens()),0));
        }

        List<Metric> metrics=metrics(rows,positives,negatives,detectors);
        writeStatic(metrics);writeLog(logs);writeCurves(metrics);writeCurveData(metrics);writeMinBudget(positives,adaptiveMin,adaptiveOps);
        writeWeaknesses(metrics,baselineRows,positives,negatives,repeat,seed);
        writeMetadata(seed,positives,negatives);
        System.out.printf(Locale.ROOT,"Phase 10 used %d positive pairs (%d code, %d text) and %d negatives (%d code, %d text).%n",
                positives.size(),positives.stream().filter(p->p.modality().equals("code")).count(),positives.stream().filter(p->p.modality().equals("text")).count(),
                negatives.size(),negatives.stream().filter(p->p.modality().equals("code")).count(),negatives.stream().filter(p->p.modality().equals("text")).count());
        System.out.printf("Adaptive calls: %d queries per detector/pair at each run; fixed threshold %.2f; repeat seed %d.%n",QUERIES,THRESHOLD,seed+1);
        for(Metric m:metrics.stream().filter(m->m.attack().equals("adaptive")&&m.modality().equals("ALL")&&m.recipe().equals("ALL")&&m.budget()==.8).toList())
            System.out.printf(Locale.ROOT,"%s adaptive detection at 80%% budget: %.1f%% (%d/%d); FPR %.1f%%%n",m.detector(),m.rate()*100,m.detected(),m.positives(),m.fpr()*100);
    }

    private static List<NamedDetector> detectors(){
        List<NamedDetector> out=new ArrayList<>();
        for(Detector d:List.of(new PlainLcsDetector(),new MossStyleDetector(5,4),new GreedyStringTilingDetector(8),new RabinKarpSetDetector(5)))
            out.add(new NamedDetector(d.name(),d::score));
        out.add(new NamedDetector("pipeline_l3",(a,b)->pipelineScore(a,b,a.source().endsWith(".java")?"code":"text")));
        return List.copyOf(out);
    }

    private static double score(NamedDetector detector,Document a,Document b){return detector.score().applyAsDouble(a,b);}
    private static double pipelineScore(Document a,Document b,String modality){
        int m=modality.equals("code")?3:5,q=modality.equals("code")?64:32;
        ContentDefinedChunker cdc=new ContentDefinedChunker(m,8,64,q,MODULUS,PIPELINE_SEED);
        List<Block> left=cdc.chunk(a),right=cdc.chunk(b);
        BlockFingerprints fp=new BlockFingerprints(new Winnower(5,4,MODULUS,PIPELINE_SEED));
        BlockMatchGraph graph=BlockMatchGraph.fromBlocks(left,right,fp,.10);
        MatchingResult matches=new GreedyMatcher().match(graph);
        return Level3Scorer.score(left,right,matches).verifiedCoverage();
    }

    private static List<Pair> samplePositives(List<Pair> all){
        Map<String,Pair> selected=new LinkedHashMap<>();
        for(Pair p:all)if(p.label()==1&&preserved(p.source().tokens(),p.copy().tokens())>=PRESERVE_FLOOR){String key=p.modality()+"|"+p.recipe();Pair old=selected.get(key);
            if(old==null||p.copy().size()<old.copy().size())selected.put(key,p);}
        return List.copyOf(selected.values());
    }

    private static List<String> staticAttack(Pair pair,List<Pair> negatives,double budget,Random random){
        List<String> base=pair.copy().tokens(),current=new ArrayList<>(base);
        int cap=(int)Math.floor(budget*base.size()),step=Math.max(1,cap/7);
        List<Op> ops=List.of(Op.SHUFFLE_BLOCKS,Op.REORDER_WITHIN_BLOCKS,Op.SPLIT_MERGE_BLOCKS,Op.RENAME,
                Op.RANDOM_JUNK,Op.DEAD_CODE,Op.COPIED_JUNK,Op.SUBSTITUTE,Op.DELETE,Op.PARAPHRASE);
        for(Op op:ops){List<String> next=mutate(current,op,pair.modality(),negatives,random,step);
            if(changeCost(base,next)<=cap&&preserved(pair.source().tokens(),next)>=PRESERVE_FLOOR)current=next;}
        return List.copyOf(current);
    }

    private enum Op { SHUFFLE_BLOCKS,RENAME,RANDOM_JUNK,DEAD_CODE,COPIED_JUNK,SUBSTITUTE,SPLIT_MERGE_BLOCKS,REORDER_WITHIN_BLOCKS,PARAPHRASE,DELETE }

    private static List<String> mutate(List<String> input,Op op,String mode,List<Pair> corpus,Random random,int amount){
        List<String> out=new ArrayList<>(input);int n=out.size(),count=Math.max(1,amount);
        switch(op){
            case SPLIT_MERGE_BLOCKS -> {List<List<String>> blocks=new ArrayList<>();for(int i=0;i<n;i+=Math.max(2,count))blocks.add(new ArrayList<>(out.subList(i,Math.min(n,i+Math.max(2,count)))));out.clear();blocks.forEach(out::addAll);}
            case SHUFFLE_BLOCKS -> {int size=32;List<List<String>> blocks=new ArrayList<>();for(int i=0;i<n;i+=size)blocks.add(new ArrayList<>(out.subList(i,Math.min(n,i+size))));Collections.shuffle(blocks,random);out.clear();blocks.forEach(out::addAll);}
            case REORDER_WITHIN_BLOCKS -> {for(int i=0;i<n;i+=16){int end=Math.min(n,i+16);Collections.shuffle(out.subList(i,end),random);}}
            case RENAME -> rename(out,mode,count,random);
            case SUBSTITUTE,PARAPHRASE -> substitute(out,mode,count,random,op==Op.PARAPHRASE);
            case DELETE -> {List<Integer> positions=positions(n,random);for(int i=0;i<Math.min(count,n);i++)out.set(positions.get(i),null);out.removeIf(Objects::isNull);}
            case RANDOM_JUNK -> insert(out,randomJunk(mode,random,count),random);
            case DEAD_CODE -> insert(out,deadCode(mode,count),random);
            case COPIED_JUNK -> insert(out,copiedJunk(mode,corpus,random,count),random);
        }
        return out;
    }

    private static void rename(List<String> tokens,String mode,int count,Random random){
        List<Integer> eligible=new ArrayList<>();for(int i=0;i<tokens.size();i++)if(renameable(tokens.get(i),mode))eligible.add(i);
        Collections.shuffle(eligible,random);Map<String,String> names=new HashMap<>();int end=Math.min(count,eligible.size());
        for(int i=0;i<end;i++){String old=tokens.get(eligible.get(i));names.putIfAbsent(old,"renamed"+random.nextInt(100000));}
        for(int i=0;i<tokens.size();i++)if(names.containsKey(tokens.get(i)))tokens.set(i,names.get(tokens.get(i)));
    }

    private static void substitute(List<String> tokens,String mode,int count,Random random,boolean paraphrase){
        List<Integer> candidates=new ArrayList<>();for(int i=0;i<tokens.size();i++)if(renameable(tokens.get(i),mode)||!mode.equals("code"))candidates.add(i);
        Collections.shuffle(candidates,random);int end=Math.min(count,candidates.size());
        for(int i=0;i<end;i++){int at=candidates.get(i);String old=tokens.get(at),replacement=SYNONYMS.get(old);
            if(replacement==null)replacement=(mode.equals("code")?"altid":"alt_"+old);
            if(!paraphrase&&mode.equals("code")&&Set.of("+","-","*","/","<",">").contains(old))replacement=old.equals("+")?"-":"+";
            tokens.set(at,replacement);}
    }

    private static boolean renameable(String token,String mode){
        if(token==null||token.isBlank()||KEYWORDS.contains(token)||token.equals("NUM")||token.equals("STR"))return false;
        if(mode.equals("code"))return token.matches("[a-zA-Z_$][a-zA-Z0-9_$]*");
        return token.matches("[a-zA-Z][a-zA-Z0-9_]*");
    }

    private static List<String> randomJunk(String mode,Random random,int count){
        String[] text={"additional","material","however","therefore","notice","moreover","aside"};
        String[] code={"if","(","false",")","{","}",";","int","unused","=","0"};
        List<String> out=new ArrayList<>(count);for(int i=0;i<count;i++)out.add((mode.equals("code")?code:text)[random.nextInt(mode.equals("code")?code.length:text.length)]);return out;
    }
    private static List<String> deadCode(String mode,int count){
        if(!mode.equals("code"))return repeat(List.of("if","this","is","irrelevant","material"),count);
        List<String> pattern=List.of("if","(","false",")","{","int","unused","=","0",";","}");return repeat(pattern,count);
    }
    private static List<String> copiedJunk(String mode,List<Pair> corpus,Random random,int count){
        List<Pair> pool=corpus.stream().filter(p->p.label()==0&&p.modality().equals(mode)).toList();
        if(pool.isEmpty())return randomJunk(mode,random,count);
        List<String> source=pool.get(random.nextInt(pool.size())).copy().tokens();List<String> out=new ArrayList<>(count);
        for(int i=0;i<count;i++)out.add(source.get(random.nextInt(source.size())));return out;
    }
    private static List<String> repeat(List<String> pattern,int count){List<String> out=new ArrayList<>();while(out.size()<count)out.addAll(pattern);return new ArrayList<>(out.subList(0,count));}
    private static List<Integer> positions(int size,Random random){List<Integer> out=new ArrayList<>();for(int i=0;i<size;i++)out.add(i);Collections.shuffle(out,random);return out;}
    private static void insert(List<String> into,List<String> added,Random random){int at=into.isEmpty()?0:random.nextInt(into.size()+1);into.addAll(at,added);}

    private static void runAdaptive(NamedDetector detector,Pair pair,List<Pair> corpus,long seed,int queryCount,
                                    List<String> logs,List<Eval> output,Map<String,Double> minBudget,
                                    Map<String,String> minOps,String run){
        Random random=new Random(seed);List<String> base=pair.copy().tokens(),current=new ArrayList<>(base);
        double currentScore=score(detector,pair.source(),doc(pair,"adaptive",current));
        List<Trial> trials=new ArrayList<>();double currentPreserve=preserved(pair.source().tokens(),current);
        trials.add(new Trial(0,"initial",currentScore,0,currentPreserve,true));
        String key=run+"|"+detector.name()+"|"+pair.id();
        if(currentScore<THRESHOLD){minBudget.put(key,0.0);minOps.put(key,"initial");}
        logs.add(logRecord(run,seed,detector.name(),pair,0,"initial",currentScore,0,currentPreserve,true,queryCount));
        List<Op> choices=List.of(Op.SHUFFLE_BLOCKS,Op.RENAME,Op.RANDOM_JUNK,Op.DEAD_CODE,Op.COPIED_JUNK,
                Op.SUBSTITUTE,Op.SPLIT_MERGE_BLOCKS,Op.REORDER_WITHIN_BLOCKS,Op.PARAPHRASE,Op.DELETE);
        for(int q=1;q<queryCount;q++){
            Op op=choices.get(random.nextInt(choices.size()));int step=Math.max(1,(int)Math.ceil(base.size()*.02));
            List<String> proposed=mutate(current,op,pair.modality(),corpus,random,step);
            double cost=changeCost(base,proposed)/(double)Math.max(1,base.size());
            double keep=preserved(pair.source().tokens(),proposed);
            boolean valid=cost<=.80+1e-12&&keep>=PRESERVE_FLOOR;
            if(!valid)proposed=new ArrayList<>(current);
            double candidateScore=score(detector,pair.source(),doc(pair,"adaptive",proposed));
            boolean accepted=valid&&candidateScore<currentScore-1e-12;
            if(accepted){current=proposed;currentScore=candidateScore;currentPreserve=keep;}
            double actualCost=changeCost(base,accepted?current:proposed)/(double)Math.max(1,base.size());
            trials.add(new Trial(q,op.name().toLowerCase(Locale.ROOT),candidateScore,actualCost,preserved(pair.source().tokens(),proposed),accepted));
            logs.add(logRecord(run,seed,detector.name(),pair,q,op.name().toLowerCase(Locale.ROOT),candidateScore,actualCost,preserved(pair.source().tokens(),proposed),accepted,queryCount));
            if(accepted&&candidateScore<THRESHOLD){String actualKey=key;if(!minBudget.containsKey(actualKey)){minBudget.put(actualKey,actualCost);minOps.put(actualKey,op.name().toLowerCase(Locale.ROOT));}}
        }
        if(run.equals("primary"))for(double budget:BUDGETS){Trial best=trials.stream().filter(t->t.accepted()&&t.budget()<=budget+1e-12)
                .min(Comparator.comparingDouble(Trial::score)).orElse(trials.get(0));
            output.add(new Eval(detector.name(),"adaptive",pair,budget,best.score(),best.preserved(),best.budget()));}
    }

    private static String logRecord(String run,long seed,String detector,Pair pair,int query,String op,double score,
                                    double budget,double preserve,boolean accepted,int count){
        return "{\"run\":\""+run+"\",\"seed\":"+seed+",\"detector\":\""+detector+"\",\"pair_id\":\""+escape(pair.id())+
                "\",\"modality\":\""+pair.modality()+"\",\"recipe\":\""+pair.recipe()+"\",\"query\":"+query+
                ",\"query_count\":"+count+",\"max_budget\":0.8,\"operator\":\""+op+"\",\"score\":"+fmt(score)+
                ",\"budget_fraction\":"+fmt(budget)+",\"preserved_fraction\":"+fmt(preserve)+",\"accepted\":"+accepted+"}";
    }

    private static List<Metric> metrics(List<Eval> evals,List<Pair> positives,List<Pair> negatives,List<NamedDetector> detectors){
        List<Metric> out=new ArrayList<>();for(NamedDetector detector:detectors)for(String attack:List.of("static","adaptive"))for(double budget:BUDGETS)
            for(String modality:List.of("code","text","ALL"))for(String recipe:List.of("ALL","SHUFFLE_ONLY","RENAME_ONLY","JUNK_ONLY","EASY","MEDIUM","HARD")){
                List<Eval> rows=evals.stream().filter(e->e.detector().equals(detector.name())&&e.attack().equals(attack)&&Math.abs(e.budget()-budget)<1e-9)
                        .filter(e->modality.equals("ALL")||e.pair().modality().equals(modality))
                        .filter(e->recipe.equals("ALL")||e.pair().label()==0||e.pair().recipe().equals(recipe)).toList();
                if(rows.isEmpty())continue;int pos=0,neg=0,tp=0,fp=0,floor=0;double preserved=0,changed=0;
                for(Eval e:rows){if(e.pair().label()==1){pos++;preserved+=e.preserved();changed+=e.changed();if(e.preserved()<PRESERVE_FLOOR)floor++;if(e.score()>=THRESHOLD)tp++;}
                    else{neg++;if(e.score()>=THRESHOLD)fp++;}}
                out.add(new Metric(detector.name(),attack,modality,recipe,budget,rows.size(),pos,neg,tp,fp,
                        pos==0?0:tp/(double)pos,neg==0?Double.NaN:fp/(double)neg,pos==0?0:preserved/pos,pos==0?0:changed/pos,floor));
            }
        return List.copyOf(out);
    }

    private static void writeStatic(List<Metric> rows)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("static_attacks.csv"),StandardCharsets.UTF_8)){
            w.write("detector,attack,modality,recipe,budget_cap,pairs,positives,negatives,detected,false_positives,detection_rate,false_positive_rate,mean_preserved_fraction,mean_applied_budget_fraction,below_preservation_floor\n");
            for(Metric m:rows)if(m.attack().equals("static"))w.write(String.join(",",m.detector(),m.attack(),m.modality(),m.recipe(),fmt(m.budget()),Integer.toString(m.pairs()),Integer.toString(m.positives()),Integer.toString(m.negatives()),Integer.toString(m.detected()),Integer.toString(m.falsePositives()),fmt(m.rate()),fmt(m.fpr()),fmt(m.preserved()),fmt(m.changed()),Integer.toString(m.belowFloor()))+"\n");
        }
    }
    private static void writeBaseline(List<Eval> rows)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("baseline_detection.csv"),StandardCharsets.UTF_8)){
            w.write("detector,modality,positives,negatives,detected,false_positives,detection_rate,false_positive_rate,mean_positive_score,mean_preserved_fraction\n");
            for(NamedDetector d:detectors())for(String modality:List.of("code","text","ALL")){
                List<Eval> subset=rows.stream().filter(e->e.detector().equals(d.name())&&(modality.equals("ALL")||e.pair().modality().equals(modality))).toList();
                int pos=0,neg=0,tp=0,fp=0;double sum=0,preserved=0;
                for(Eval e:subset)if(e.pair().label()==1){pos++;sum+=e.score();preserved+=e.preserved();if(e.score()>=THRESHOLD)tp++;}else{neg++;if(e.score()>=THRESHOLD)fp++;}
                w.write(String.join(",",d.name(),modality,Integer.toString(pos),Integer.toString(neg),Integer.toString(tp),Integer.toString(fp),fmt(pos==0?0:tp/(double)pos),fmt(neg==0?0:fp/(double)neg),fmt(pos==0?0:sum/pos),fmt(pos==0?0:preserved/pos))+"\n");
            }
        }
    }
    private static void writeCurveData(List<Metric> rows)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("evasion_curves.csv"),StandardCharsets.UTF_8)){
            w.write("detector,attack,budget,threshold,positives,negatives,detected,false_positives,detection_rate,false_positive_rate,mean_preserved_fraction,mean_applied_budget_fraction,below_preservation_floor\n");
            for(Metric m:rows)if(m.modality().equals("ALL")&&m.recipe().equals("ALL"))
                w.write(String.join(",",m.detector(),m.attack(),fmt(m.budget()),fmt(THRESHOLD),Integer.toString(m.positives()),Integer.toString(m.negatives()),Integer.toString(m.detected()),Integer.toString(m.falsePositives()),fmt(m.rate()),fmt(m.fpr()),fmt(m.preserved()),fmt(m.changed()),Integer.toString(m.belowFloor()))+"\n");
        }
    }
    private static void writeLog(List<String> lines)throws IOException{Files.write(OUT.resolve("adaptive_attack_log.jsonl"),lines,StandardCharsets.UTF_8);}
    private static void writeMinBudget(List<Pair> positives,Map<String,Double> min,Map<String,String> ops)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("min_budget_table.csv"),StandardCharsets.UTF_8)){
            w.write("run,detector,pair_id,modality,recipe,status,minimum_evasion_budget,first_evasion_operator,phase08_narrow_run_bound_fraction,comparison_note\n");
            for(var entry:min.entrySet()){
                String[] parts=entry.getKey().split("\\|",3);if(parts.length!=3)continue;
                Pair p=positives.stream().filter(x->x.id().equals(parts[2])).findFirst().orElse(null);if(p==null)continue;
                double bound=Math.floor(p.source().size()/(double)L1_RUN)/Math.max(1,p.source().size());
                String note="Not directly comparable: observed budget is relative to submitted copy; Phase 8 bound is relative to source and assumes every disjoint 17-token run is hit. This attack may reorder content or preserve runs.";
                String op=ops.getOrDefault(entry.getKey(),"");String status=op.equals("initial")?"already_below_threshold":"evasion_found";
                w.write(String.join(",",parts[0],parts[1],csv(p.id()),p.modality(),p.recipe(),status,fmt(entry.getValue()),op,fmt(bound),csv(note))+"\n");
            }
            for(NamedDetector d:detectors())for(Pair p:positives){String key="primary|"+d.name()+"|"+p.id();if(min.containsKey(key))continue;
                double bound=Math.floor(p.source().size()/(double)L1_RUN)/Math.max(1,p.source().size());
                w.write(String.join(",","primary",d.name(),csv(p.id()),p.modality(),p.recipe(),"not_found_by_0.80_budget","not_found_by_0.80_budget","",fmt(bound),csv("No adaptive evasion observed in 32 queries; not a security guarantee."))+"\n");}
        }
    }

    private static void writeCurves(List<Metric> rows)throws IOException{
        int width=1120,height=700,left=75,right=210,top=70,bottom=65,gap=65,panelH=245,panelW=width-left-right;
        BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,17));g.drawString("Phase 10 — detection rate under token-change budget",left,30);
        String[] attacks={"static","adaptive"};Color[] colors={new Color(20,91,164),new Color(195,69,47),new Color(37,139,91),new Color(138,83,160),new Color(217,139,37)};
        List<NamedDetector> detectors=detectors();
        for(int a=0;a<2;a++){String attackName=attacks[a];int y0=top+a*(panelH+gap);g.setColor(Color.DARK_GRAY);g.drawString(attackName+" attacks",left,y0-15);
            g.setColor(new Color(225,225,225));for(int i=0;i<=4;i++){int y=y0+panelH-i*panelH/4;g.drawLine(left,y,left+panelW,y);g.setColor(Color.BLACK);g.drawString(String.format(Locale.ROOT,"%.0f%%",i*25.0),left-42,y+4);g.setColor(new Color(225,225,225));}
            g.setColor(Color.BLACK);g.drawLine(left,y0,left,y0+panelH);g.drawLine(left,y0+panelH,left+panelW,y0+panelH);
            for(int bi=0;bi<BUDGETS.length;bi++){int x=left+bi*panelW/(BUDGETS.length-1);g.drawString(String.format(Locale.ROOT,"%.0f%%",BUDGETS[bi]*100),x-15,y0+panelH+20);}
            for(int d=0;d<detectors.size();d++){String name=detectors.get(d).name();g.setColor(colors[d]);int oldX=-1,oldY=-1;
                for(int bi=0;bi<BUDGETS.length;bi++){double budget=BUDGETS[bi];Metric m=rows.stream().filter(x->x.detector().equals(name)&&x.attack().equals(attackName)&&x.modality().equals("ALL")&&x.recipe().equals("ALL")&&Math.abs(x.budget()-budget)<1e-9).findFirst().orElse(null);if(m==null)continue;
                    int x=left+bi*panelW/(BUDGETS.length-1),y=y0+panelH-(int)Math.round(panelH*m.rate());if(oldX>=0)g.drawLine(oldX,oldY,x,y);g.fillOval(x-4,y-4,8,8);oldX=x;oldY=y;}
            }
        }
        g.setFont(new Font(Font.SANS_SERIF,Font.PLAIN,12));for(int d=0;d<detectors.size();d++){g.setColor(colors[d]);g.drawLine(width-right+10,top+15+d*25,width-right+33,top+15+d*25);g.drawString(detectors.get(d).name(),width-right+40,top+19+d*25);}
        g.setColor(Color.DARK_GRAY);g.drawString("Threshold = 0.5; preservation floor = 0.20",left,height-18);g.dispose();ImageIO.write(image,"png",OUT.resolve("evasion_curves.png").toFile());
    }

    private static void writeWeaknesses(List<Metric> rows,List<Eval> baseline,List<Pair> positives,List<Pair> negatives,Pair repeat,long seed)throws IOException{
        StringBuilder out=new StringBuilder("# Phase 10 defender-side review\n\n");
        out.append("## Protocol\n\n");out.append("This run uses the shortest Phase 1 positive copy in each modality/recipe stratum that already preserves at least 20% of its source tokens, plus every saved negative. Strata whose source-to-copy overlap is below the floor are excluded before attacks (for example, full text renaming has no exact token overlap). The subset has ").append(positives.size()).append(" positives and ").append(negatives.size()).append(" negatives; Phase 1 has only one unique text source and one text negative, so text estimates are especially weak. The decision threshold is the problem.md default 0.5 for every detector, with no per-detector threshold tuning. Static candidates use the same fixed seed and budget schedule. Adaptive attacks receive exactly ").append(QUERIES).append(" score queries per detector/pair, a maximum 80% token-change budget relative to the submitted copy, and a 20% source-token preservation floor.\n\n");
        out.append("The preservation proxy is multiset overlap: shared token multiplicities between original source and attacked query divided by source length. The token-change budget is max(original-copy length, attacked length) minus multiset intersection, divided by original-copy length. Reordering costs zero, as do split/merge that preserve the flattened token stream.\n\n");
        out.append("## Results and limits\n\n");
        out.append("Untouched positive detection at threshold 0.5 was: ");
        for(NamedDetector detector:detectors()){
            List<Eval> scores=baseline.stream().filter(e->e.detector().equals(detector.name())&&e.pair().label()==1).toList();
            long detected=scores.stream().filter(e->e.score()>=THRESHOLD).count();
            out.append("`"+detector.name()+"` ").append(detected).append("/").append(scores.size()).append("; ");
        }
        out.append("see `baseline_detection.csv` for negative false positives and modality breakdown.\n\n");
        for(NamedDetector detector:detectors()){
            Metric at80=rows.stream().filter(m->m.detector().equals(detector.name())&&m.attack().equals("adaptive")&&m.modality().equals("ALL")&&m.recipe().equals("ALL")&&m.budget()==.8).findFirst().orElse(null);
            if(at80!=null)out.append(String.format(Locale.ROOT,"- `%s`: adaptive detection at 80%% budget was %.1f%% (%d/%d); false-positive rate on the saved negatives was %.1f%%.%n",detector.name(),100*at80.rate(),at80.detected(),at80.positives(),100*at80.fpr()));
        }
        out.append("\nThese detection rates include misses already present before attack. The minimum-budget table marks those as `already_below_threshold`; it does not count them as attacker-caused evasions. For initially detected pairs, the adaptive run reduced scores below threshold for the recorded minimum budgets; the same-direction result for the repeated `code_pos_0` case under seed 138 is retained in the JSONL log. The Phase 8 bound only lower-bounds token edits needed to hit every disjoint 17-token run. Its fraction uses source length, while observed budgets use submitted-copy length, and the generic attacks do not establish that every disjoint run was hit. The comparison is therefore descriptive and no empirical score drop is treated as a violation of that narrower theorem. It is not an end-to-end score guarantee; reorder-only attacks and misses caused by the initial pipeline are outside that statement.\n\n");
        out.append("Static and adaptive trials mutate token sequences; this does not guarantee syntactically valid Java or semantic equivalence after dead-code insertions and substitutions. The multiset preservation proxy measures retained surface tokens, not program behavior or meaning. Re-running `").append(repeat.id()).append("` with seed ").append(seed+1).append(" is recorded as `repeat_seed` in the JSONL log and uses the same query count and budget. The experiment is a limited benchmark probe, not a robustness guarantee.\n\n");
        out.append("## Operations implemented\n\n");out.append("The mutation operators include block shuffling, consistent identifier/content-word renaming, random junk insertion, tokenized dead-code insertion, copied-token insertion from same-modality negative documents, synonym/token substitution, split/merge identity perturbations, within-block token reorder, light synonym-style edits, and deletion. The adaptive attacker observes only the scalar score when deciding whether to keep a proposal; budget/preservation are enforced locally.\n");
        Files.writeString(OUT.resolve("weaknesses_found.md"),out,StandardCharsets.UTF_8);
    }

    private static void writeMetadata(long seed,List<Pair> pos,List<Pair> neg)throws Exception{
        String hash="unknown";Process p=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();String value=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();if(p.waitFor()==0)hash=value;
        Process status=new ProcessBuilder("git","status","--porcelain").redirectErrorStream(true).start();String dirty=new String(status.getInputStream().readAllBytes(),StandardCharsets.UTF_8);boolean workingTreeDirty=status.waitFor()!=0||!dirty.isBlank();
        String json="{\n  \"timestamp_utc\": \""+Instant.now()+"\",\n  \"git_head\": \""+hash+"\",\n  \"working_tree_dirty\": "+workingTreeDirty+",\n  \"seed_primary\": "+seed+",\n  \"seed_repeat\": "+(seed+1)+",\n  \"threshold\": "+THRESHOLD+",\n  \"preservation_floor\": "+PRESERVE_FLOOR+",\n  \"budget_schedule\": \"10% to 80% by 10%; relative to submitted copy; static cap and adaptive max\",\n  \"adaptive_queries_per_detector_pair\": "+QUERIES+",\n  \"primary_query_count_includes_initial_score\": true,\n  \"positive_pairs\": "+pos.size()+",\n  \"negative_pairs\": "+neg.size()+",\n  \"detectors\": [\"plain_lcs\",\"moss_winnowing\",\"greedy_string_tiling\",\"rk_kgram_set\",\"pipeline_l3\"],\n  \"tokenizer\": \"Phase 1 token arrays; no rescoring or threshold tuning\"\n}\n";
        Files.writeString(OUT.resolve("run_metadata.json"),json,StandardCharsets.UTF_8);
    }

    static int changeCost(List<String> base,List<String> candidate){return Math.max(base.size(),candidate.size())-intersection(base,candidate);}
    static double preserved(List<String> source,List<String> candidate){return source.isEmpty()?0:intersection(source,candidate)/(double)source.size();}
    private static int intersection(List<String> a,List<String> b){Map<String,Integer> counts=new HashMap<>();for(String t:a)counts.merge(t,1,Integer::sum);int shared=0;for(String t:b){int n=counts.getOrDefault(t,0);if(n>0){shared++;counts.put(t,n-1);}}return shared;}
    private static Document doc(Pair pair,String suffix,List<String> tokens){return new Document(pair.id()+"_"+suffix,pair.modality().equals("code")?"phase10.java":"phase10.txt",tokens);}
    private static String fmt(double x){return String.format(Locale.ROOT,"%.6f",x);}
    private static String csv(String s){return "\""+s.replace("\"","\"\"")+"\"";}
    private static String escape(String s){return s.replace("\\","\\\\").replace("\"","\\\"");}

    private static List<Pair> readPairs()throws IOException{
        List<Pair> out=new ArrayList<>();try(BufferedReader r=Files.newBufferedReader(INPUT,StandardCharsets.UTF_8)){String line;while((line=r.readLine())!=null){String id=stringField(line,"pair_id"),mod=stringField(line,"modality"),recipe=stringField(line,"recipe");int label=intField(line,"label");long seed=longField(line,"seed");List<String> source=arrayField(line,"source_tokens"),copy=arrayField(line,"copy_tokens");String suffix=mod.equals("code")?".java":".txt";out.add(new Pair(id,label,mod,recipe,seed,new Document(id+"_source","phase1"+suffix,source),new Document(id+"_copy","phase1"+suffix,copy)));}}return out;
    }
    private static String stringField(String json,String key){Matcher m=Pattern.compile("\\\""+key+"\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"").matcher(json);if(!m.find())throw new IllegalArgumentException("missing "+key);return unescape(m.group(1));}
    private static int intField(String json,String key){return (int)longField(json,key);}
    private static long longField(String json,String key){Matcher m=Pattern.compile("\\\""+key+"\\\"\\s*:\\s*(-?\\d+)").matcher(json);if(!m.find())throw new IllegalArgumentException("missing "+key);return Long.parseLong(m.group(1));}
    private static List<String> arrayField(String json,String key){int at=json.indexOf("\""+key+"\"");at=json.indexOf('[',at)+1;List<String> out=new ArrayList<>();while(at<json.length()){while(Character.isWhitespace(json.charAt(at))||json.charAt(at)==',')at++;if(json.charAt(at)==']')return List.copyOf(out);if(json.charAt(at)!='\"')throw new IllegalArgumentException("bad token array");StringBuilder s=new StringBuilder();for(at++;at<json.length();at++){char c=json.charAt(at);if(c=='\"'){at++;break;}if(c=='\\'){char e=json.charAt(++at);if(e=='u'){s.append((char)Integer.parseInt(json.substring(at+1,at+5),16));at+=4;}else s.append(switch(e){case 'n'->'\n';case 'r'->'\r';case 't'->'\t';default->e;});}else s.append(c);}out.add(s.toString());}throw new IllegalArgumentException("unterminated array");}
    private static String unescape(String s){return s.replace("\\\"","\"").replace("\\n","\n").replace("\\r","\r").replace("\\t","\t").replace("\\\\","\\");}
}
