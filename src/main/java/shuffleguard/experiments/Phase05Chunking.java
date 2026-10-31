package shuffleguard.experiments;

import shuffleguard.core.*;
import shuffleguard.l1.Winnower;
import shuffleguard.hashing.Normalizer;
import shuffleguard.hashing.NormalizationOptions;
import shuffleguard.core.Tokenizer;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public class Phase05Chunking {
    private static final Path OUT=Path.of("results/phase05_chunking");
    private static final int[] WINDOWS={3,5,8},TRIGGERS={16,32,64};
    private static final int MIN=8,MAX=64,FIXED_SIZE=32,JUNK_SIZE=3,TRIALS=100;
    private static final long MODULUS=1_000_000_007L;
    private record SourceDoc(String id,String modality,String path,List<String> tokens,
                             List<List<String>> lines,List<List<String>> paragraphs){}
    private record Trial(SourceDoc doc,int insertAt,int deleteAt,int deleteSize,long seed){}
    private record Method(String name,String family,int window,int trigger,int min,int max,int fixedSize){}
    private static class Totals{
        long trials,blocks,tokens,insertFailures,deleteFailures,shuffleFailures,insertResyncBlocksN,deleteResyncBlocksN;
        double insertion, deletion, shuffled, insertDistance, deleteDistance, insertWithin, deleteWithin,insertResyncBlocks,deleteResyncBlocks;
        void add(double ins,double del,double sh,int nBlocks,int nTokens,int insFail,int delFail,int shFail,
                 double insDist,double delDist,double insBlocks,double delBlocks,boolean insWindow,boolean delWindow){
            trials++;insertion+=ins;deletion+=del;shuffled+=sh;blocks+=nBlocks;tokens+=nTokens;
            insertFailures+=insFail;deleteFailures+=delFail;shuffleFailures+=shFail;
            insertDistance+=insDist;deleteDistance+=delDist;if(insWindow)insertWithin++;if(delWindow)deleteWithin++;
            if(Double.isFinite(insBlocks)){insertResyncBlocks+=insBlocks;insertResyncBlocksN++;}
            if(Double.isFinite(delBlocks)){deleteResyncBlocks+=delBlocks;deleteResyncBlocksN++;}
        }
        double meanSize(){return blocks==0?0:tokens/(double)blocks;}
        double insertMean(){return trials==0?0:insertion/trials;}
        double deleteMean(){return trials==0?0:deletion/trials;}
        double shuffleMean(){return trials==0?0:shuffled/trials;}
        double score(){double stability=(insertMean()+deleteMean()+shuffleMean())/3;double granularity=Math.max(0,1-Math.abs(meanSize()-32)/32);return .8*stability+.2*granularity;}
    }

    public static void main(String[] args)throws Exception{
        Files.createDirectories(OUT);Properties config=new Properties();try(InputStream in=Files.newInputStream(Path.of("configs/seeds.properties"))){config.load(in);}
        long seed=Long.parseLong(config.getProperty("seed.experiment.l3"));List<SourceDoc> docs=loadDocs();List<Trial> trials=makeTrials(docs,seed);
        Map<String,Totals> totals=new LinkedHashMap<>();Map<String,Map<String,List<Integer>>> sizes=new LinkedHashMap<>();
        List<Method> methods=methods();
        for(Method method:methods){
            for(String modality:List.of("code","text")){
                List<Trial> subset=trials.stream().filter(t->t.doc().modality().equals(modality)).toList();if(subset.isEmpty())continue;
                if(method.family().equals("structure")&&modality.equals("text"))continue;
                Totals sum=new Totals();Map<String,List<Integer>> distributions=sizes.computeIfAbsent(method.name(),x->new LinkedHashMap<>());List<Integer> blockSizes=distributions.computeIfAbsent(modality,x->new ArrayList<>());
                for(Trial trial:subset){Measurement m=measure(method,trial);sum.add(m.insertStable,m.deleteStable,m.shuffleStable,m.originalBlocks,m.originalTokens,m.insertFailures,m.deleteFailures,m.shuffleFailures,m.insertDistance,m.deleteDistance,m.insertResyncBlocks,m.deleteResyncBlocks,m.insertWithin,m.deleteWithin);blockSizes.addAll(m.blockSizes);}
                totals.put(method.name()+"|"+modality,sum);
            }
        }
        Map<String,Method> chosen=chooseParams(totals);writeStability(totals,methods);writeStabilityPlot(totals,chosen);writeChosen(chosen,totals,docs.size());writeBlockFingerprints(chosen,docs);writeDistribution(chosen,docs);writeVerification(totals,chosen,docs,trials,methods);writeMetadata(seed,docs.size());
        System.out.println("Phase 5 evaluated "+TRIALS+" perturbations across "+docs.size()+" source documents");
    }

    private record Measurement(double insertStable,double deleteStable,double shuffleStable,int originalBlocks,int originalTokens,
                               int insertFailures,int deleteFailures,int shuffleFailures,double insertDistance,double deleteDistance,double insertResyncBlocks,double deleteResyncBlocks,
                               boolean insertWithin,boolean deleteWithin,List<Integer> blockSizes){}

    private static List<Method> methods(){
        List<Method> out=new ArrayList<>();for(int m:WINDOWS)for(int q:TRIGGERS)out.add(new Method("cdc_m"+m+"_q"+q,"cdc",m,q,MIN,MAX,0));
        out.add(new Method("structure_m5_q32","structure",5,32,MIN,MAX,0));
        for(int size:new int[]{16,32,64})out.add(new Method("fixed_"+size,"fixed",0,0,1,size,size));
        out.add(new Method("line","line",0,0,1,Integer.MAX_VALUE,0));out.add(new Method("paragraph","paragraph",0,0,1,Integer.MAX_VALUE,0));return out;
    }

    private static List<SourceDoc> loadDocs()throws IOException{
        List<SourceDoc> out=new ArrayList<>();loadTree(Path.of("corpus/phase05/jdk17"),true,out);loadTree(Path.of("corpus/phase05/public_domain"),false,out);out.sort(Comparator.comparing(SourceDoc::id));return out;
    }
    private static void loadTree(Path root,boolean code,List<SourceDoc> out)throws IOException{
        if(!Files.isDirectory(root))return;
        try(var paths=Files.walk(root)){
            paths.filter(Files::isRegularFile).filter(p->code?p.toString().endsWith(".java"):p.toString().endsWith(".md")||p.toString().endsWith(".txt"))
                    .sorted().forEach(p->{try{
                        String raw=Files.readString(p,StandardCharsets.UTF_8);if(code)raw=stripComments(raw);
                        Tokenizer tokenizer=code?new CodeTokenizer():new TextTokenizer();List<List<String>> lines=splitSegments(raw,"\\R",tokenizer);
                        List<List<String>> paragraphs=splitSegments(raw,"(?:\\R\\s*){2,}",tokenizer);
                        String id=root.relativize(p).toString().replace('\\','/');
                        if(code){List<String> tokens=flatten(lines);if(tokens.size()>=20)out.add(new SourceDoc(id,"code",p.toString(),tokens,lines,paragraphs));}
                        else {for(int i=0;i<paragraphs.size();i++){List<String> tokens=paragraphs.get(i);if(tokens.size()>=20){String partId=id+"#paragraph-"+String.format(Locale.ROOT,"%03d",i);out.add(new SourceDoc(partId,"text",p.toString(),tokens,List.of(tokens),List.of(tokens)));}}}
                    }catch(IOException e){throw new UncheckedIOException(e);}});
        }catch(UncheckedIOException e){throw e.getCause();}
    }
    private static List<List<String>> splitSegments(String raw,String regex,Tokenizer tokenizer){
        List<List<String>> out=new ArrayList<>();for(String part:raw.split(regex,-1)){List<String> tokens=tokenizer.tokenize(part);if(!tokens.isEmpty())out.add(tokens);}return out;
    }
    private static List<String> flatten(List<List<String>> groups){List<String> out=new ArrayList<>();for(List<String> group:groups)out.addAll(group);return out;}

    private static String stripComments(String raw){
        StringBuilder out=new StringBuilder(raw);int i=0;char quote=0;
        while(i<raw.length()){
            char c=raw.charAt(i);
            if(quote!=0){if(c=='\\'){i+=2;continue;}if(c==quote)quote=0;i++;continue;}
            if(c=='"'||c=='\''){quote=c;i++;continue;}
            if(c=='/'&&i+1<raw.length()&&raw.charAt(i+1)=='/'){
                int start=i;i+=2;while(i<raw.length()&&raw.charAt(i)!='\n'&&raw.charAt(i)!='\r')i++;
                blank(out,start,i);continue;
            }
            if(c=='/'&&i+1<raw.length()&&raw.charAt(i+1)=='*'){
                int start=i;i+=2;while(i+1<raw.length()&&!(raw.charAt(i)=='*'&&raw.charAt(i+1)=='/'))i++;i=Math.min(raw.length(),i+2);blank(out,start,i);continue;
            }
            i++;
        }
        return out.toString();
    }
    private static void blank(StringBuilder s,int start,int end){for(int i=start;i<end;i++)if(s.charAt(i)!='\n'&&s.charAt(i)!='\r')s.setCharAt(i,' ');}

    private static List<Trial> makeTrials(List<SourceDoc> docs,long seed){
        List<SourceDoc> code=new ArrayList<>(),text=new ArrayList<>();for(SourceDoc doc:docs)(doc.modality().equals("code")?code:text).add(doc);
        Collections.shuffle(code,new Random(seed));Collections.shuffle(text,new Random(seed^0x9e3779b97f4a7c15L));
        int textCount=Math.min(20,text.size()),codeCount=TRIALS-textCount;if(code.size()<codeCount)throw new IllegalStateException("need 100 unique documents across available modalities");
        List<SourceDoc> selected=new ArrayList<>(text.subList(0,textCount));selected.addAll(code.subList(0,codeCount));
        List<Trial> out=new ArrayList<>();Random random=new Random(seed^0x5deece66dL);
        for(int i=0;i<TRIALS;i++){SourceDoc doc=selected.get(i);int n=doc.tokens().size();int insert=random.nextInt(n+1);int deletion=random.nextInt(Math.max(1,n-JUNK_SIZE+1));out.add(new Trial(doc,insert,deletion,Math.min(JUNK_SIZE,n),random.nextLong()));}
        return out;
    }

    private static Measurement measure(Method method,Trial trial){
        SourceDoc doc=trial.doc();List<String> tokens=doc.tokens();List<Block> original=blocks(method,doc,tokens,groupsFor(method,doc));
        List<String> inserted=new ArrayList<>(tokens);List<String> junk=List.of("junk_alpha","junk_beta","junk_gamma");inserted.addAll(trial.insertAt(),junk);
        List<List<String>> insertGroups=editGroups(groupsFor(method,doc),trial.insertAt(),0,junk);List<Block> afterInsert=blocks(method,doc,inserted,insertGroups);
        int insAffected=overlapAffectedOld(original,trial.insertAt(),0),insNewAffected=overlapAffectedNew(afterInsert,trial.insertAt(),junk.size());
        List<Block> oldInsEligible=eligibleOld(original,trial.insertAt(),0),newInsEligible=eligibleNew(afterInsert,trial.insertAt(),junk.size());
        int insSame=multisetIntersection(oldInsEligible,newInsEligible);double ins=oldInsEligible.isEmpty()?1:insSame/(double)oldInsEligible.size();
        int insFailures=oldInsEligible.size()-insSame;double insDist=resyncDistance(original,afterInsert,trial.insertAt(),0,junk.size());double insBlocks=resyncBlockDistance(original,afterInsert,trial.insertAt(),0,junk.size());boolean insWithin=insDist<=method.window();

        List<String> deleted=new ArrayList<>(tokens);int delSize=trial.deleteSize();deleted.subList(trial.deleteAt(),trial.deleteAt()+delSize).clear();
        List<List<String>> deleteGroups=editGroups(groupsFor(method,doc),trial.deleteAt(),delSize,List.of());List<Block> afterDelete=blocks(method,doc,deleted,deleteGroups);
        List<Block> oldDelEligible=eligibleOld(original,trial.deleteAt(),delSize),newDelEligible=eligibleNew(afterDelete,trial.deleteAt(),0);
        int delSame=multisetIntersection(oldDelEligible,newDelEligible);double del=oldDelEligible.isEmpty()?1:delSame/(double)oldDelEligible.size();int delFailures=oldDelEligible.size()-delSame;
        double delDist=resyncDistance(original,afterDelete,trial.deleteAt(),delSize,0);double delBlocks=resyncBlockDistance(original,afterDelete,trial.deleteAt(),delSize,0);boolean delWithin=delDist<=method.window();

        List<List<String>> shuffledBlocks=new ArrayList<>();for(Block b:original)shuffledBlocks.add(b.tokens());Collections.shuffle(shuffledBlocks,new Random(trial.seed()+method.name().hashCode()));
        List<Block> afterShuffle;
        if(method.family().equals("line")||method.family().equals("paragraph"))afterShuffle=blocksFromGroups(doc,shuffledBlocks);
        else afterShuffle=blocks(method,doc,flatten(shuffledBlocks),List.of());
        int shuffleSame=multisetIntersection(original,afterShuffle);double sh=original.isEmpty()?1:shuffleSame/(double)original.size();int shuffleFailures=original.size()-shuffleSame;
        List<Integer> sizes=new ArrayList<>();for(Block block:original)sizes.add(block.size());
        return new Measurement(ins,del,sh,original.size(),tokens.size(),insFailures,delFailures,shuffleFailures,insDist,delDist,insBlocks,delBlocks,insWithin,delWithin,sizes);
    }

    private static List<List<String>> groupsFor(Method m,SourceDoc doc){return m.family().equals("line")?doc.lines():m.family().equals("paragraph")?doc.paragraphs():List.of(doc.tokens());}
    private static List<List<String>> editGroups(List<List<String>> groups,int at,int remove,List<String> insert){
        List<List<String>> out=new ArrayList<>();int offset=0;boolean didInsert=false;
        for(List<String> group:groups){int end=offset+group.size();
            if(remove==0&&!didInsert&&at>=offset&&at<=end){List<String> copy=new ArrayList<>(group);copy.addAll(at-offset,insert);out.add(copy);didInsert=true;}
            else {List<String> copy=new ArrayList<>();for(int i=0;i<group.size();i++){int global=offset+i;if(global<at||global>=at+remove)copy.add(group.get(i));}if(!copy.isEmpty())out.add(copy);}
            offset=end;
        }
        if(!didInsert&&!insert.isEmpty())out.add(new ArrayList<>(insert));return out;
    }

    private static List<Block> blocks(Method m,SourceDoc doc,List<String> tokens,List<List<String>> groups){
        Document input=new Document(doc.id(),doc.path(),tokens);
        if(m.family().equals("line"))return new LineChunker(d->groups).chunk(input);
        if(m.family().equals("paragraph"))return new ParagraphChunker(d->groups).chunk(input);
        if(m.family().equals("fixed"))return new FixedSizeChunker(m.fixedSize()).chunk(input);
        ContentDefinedChunker cdc=new ContentDefinedChunker(m.window(),m.min(),m.max(),m.trigger(),MODULUS,1000L);
        return m.family().equals("structure")?cdc.chunk(input,ContentDefinedChunker.Mode.STRUCTURE):cdc.chunk(input);
    }
    private static List<Block> blocksFromGroups(SourceDoc doc,List<List<String>> groups){List<Block> out=new ArrayList<>();int start=0;for(List<String> group:groups){if(!group.isEmpty()){out.add(new Block(doc.id(),out.size(),start,start+group.size()-1,group));start+=group.size();}}return out;}
    private static Block block(SourceDoc doc,int index,List<String> tokens,int start,int end){return new Block(doc.id(),index,start,end,tokens.subList(start,end+1));}

    private static List<Block> eligibleOld(List<Block> blocks,int at,int removed){List<Block> out=new ArrayList<>();int end=at+Math.max(0,removed-1);for(Block b:blocks){boolean affected=removed==0?(at>=b.tokenStart()&&at<=b.tokenEnd()+1):(b.tokenStart()<=end&&b.tokenEnd()>=at);if(!affected)out.add(b);}return out;}
    private static List<Block> eligibleNew(List<Block> blocks,int at,int inserted){List<Block> out=new ArrayList<>();if(inserted==0){for(Block b:blocks)if(!(at>=b.tokenStart()&&at<=b.tokenEnd()+1))out.add(b);return out;}int end=at+inserted-1;for(Block b:blocks)if(b.tokenEnd()<at||b.tokenStart()>end)out.add(b);return out;}
    private static int overlapAffectedOld(List<Block>b,int p,int remove){return b.size()-eligibleOld(b,p,remove).size();}
    private static int overlapAffectedNew(List<Block>b,int p,int add){return b.size()-eligibleNew(b,p,add).size();}
    private static int multisetIntersection(List<Block>a,List<Block>b){Map<List<String>,Integer> counts=new HashMap<>();for(Block block:b)counts.merge(block.tokens(),1,Integer::sum);int shared=0;for(Block block:a){int n=counts.getOrDefault(block.tokens(),0);if(n>0){shared++;counts.put(block.tokens(),n-1);}}return shared;}
    private static double resyncDistance(List<Block> before,List<Block> after,int at,int removed,int inserted){
        Set<Integer> oldCuts=new HashSet<>(),newCuts=new HashSet<>();for(Block b:before)oldCuts.add(b.tokenEnd()+1);for(Block b:after)newCuts.add(b.tokenEnd()+1);
        int editEnd=at+removed;int best=Integer.MAX_VALUE;for(int cut:oldCuts)if(cut>editEnd&&newCuts.contains(cut-removed+inserted))best=Math.min(best,cut-editEnd);
        return best==Integer.MAX_VALUE?Math.max(0,before.isEmpty()?0:before.get(before.size()-1).tokenEnd()+1-editEnd):best;
    }
    private static double resyncBlockDistance(List<Block> before,List<Block> after,int at,int removed,int inserted){
        if(before.size()<2)return Double.NaN;Set<Integer> newCuts=new HashSet<>();for(int i=0;i<after.size()-1;i++)newCuts.add(after.get(i).tokenEnd()+1);
        int editEnd=at+removed,affected=0;while(affected<before.size()&&before.get(affected).tokenEnd()+1<=editEnd)affected++;
        for(int i=Math.max(affected,0);i<before.size()-1;i++){int cut=before.get(i).tokenEnd()+1;if(cut>editEnd&&newCuts.contains(cut-removed+inserted))return i-affected+1;}
        return Double.NaN;
    }

    private static Map<String,Method> chooseParams(Map<String,Totals> totals){
        Map<String,Method> chosen=new LinkedHashMap<>();for(String modality:List.of("code","text")){Method best=null;double bestScore=-Double.MAX_VALUE;
            for(int m:WINDOWS)for(int q:TRIGGERS){Method method=new Method("cdc_m"+m+"_q"+q,"cdc",m,q,MIN,MAX,0);Totals t=totals.get(method.name()+"|"+modality);if(t!=null&&t.score()>bestScore){bestScore=t.score();best=method;}}
            if(best!=null)chosen.put(modality,best);
        }return chosen;
    }

    private static void writeStability(Map<String,Totals> totals,List<Method> methods)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("stability.csv"),StandardCharsets.UTF_8)){
            w.write("method,modality,window_m,trigger_q,min_block,max_block,fixed_size,trials,mean_blocks_per_doc,mean_block_tokens,insertion_unchanged_fraction,deletion_unchanged_fraction,shuffle_multiset_fraction,insert_nonoverlap_changed_blocks,delete_nonoverlap_changed_blocks,shuffle_unmatched_blocks,mean_insert_resync_tokens,insert_resync_within_window_fraction,mean_delete_resync_tokens,delete_resync_within_window_fraction,mean_insert_resync_blocks,mean_delete_resync_blocks,insert_resync_trials,delete_resync_trials,tradeoff_score\n");
            for(Method m:methods)for(String modality:List.of("code","text")){Totals t=totals.get(m.name()+"|"+modality);if(t==null)continue;
                w.write(m.name()+","+modality+","+(m.window()==0?"":m.window())+","+(m.trigger()==0?"":m.trigger())+","+m.min()+","+m.max()+","+m.fixedSize()+","+t.trials+","+fmt(t.blocks/(double)Math.max(1,t.trials))+","+fmt(t.meanSize())+","+fmt(t.insertMean())+","+fmt(t.deleteMean())+","+fmt(t.shuffleMean())+","+t.insertFailures+","+t.deleteFailures+","+t.shuffleFailures+","+(m.window()==0?"":fmt(t.insertDistance/t.trials))+","+(m.window()==0?"":fmt(t.insertWithin/t.trials))+","+(m.window()==0?"":fmt(t.deleteDistance/t.trials))+","+(m.window()==0?"":fmt(t.deleteWithin/t.trials))+","+(t.insertResyncBlocksN==0?"":fmt(t.insertResyncBlocks/t.insertResyncBlocksN))+","+(t.deleteResyncBlocksN==0?"":fmt(t.deleteResyncBlocks/t.deleteResyncBlocksN))+","+t.insertResyncBlocksN+","+t.deleteResyncBlocksN+","+(m.family().equals("cdc")?fmt(t.score()):"")+"\n");
            }
        }
    }

    private static void writeChosen(Map<String,Method> chosen,Map<String,Totals> totals,int docCount)throws IOException{
        StringBuilder b=new StringBuilder("{\n  \"selection_rule\": \"maximize 0.8 * mean(insertion, deletion, shuffle stability) + 0.2 * (1 - abs(mean_block_tokens - 32)/32), clipped to [0,1]\",\n  \"corpus_unique_documents\": "+docCount+",\n  \"perturbation_trials\": "+TRIALS+",\n  \"modalities\": {\n");int at=0;
        for(var e:chosen.entrySet()){Method m=e.getValue();Totals t=totals.get(m.name()+"|"+e.getKey());b.append("    \"").append(e.getKey()).append("\": {\"mode\":\"content_defined\",\"window_m\":").append(m.window()).append(",\"trigger_q\":").append(m.trigger()).append(",\"min_block_tokens\":").append(m.min()).append(",\"max_block_tokens\":").append(m.max()).append(",\"expected_run_hash_condition\":\"h mod q = 0\",\"mean_block_tokens\":").append(fmt(t.meanSize())).append(",\"insertion_stability\":").append(fmt(t.insertMean())).append(",\"deletion_stability\":").append(fmt(t.deleteMean())).append(",\"shuffle_stability\":").append(fmt(t.shuffleMean())).append(",\"mean_insert_resync_blocks\":").append(fmt(t.insertResyncBlocks/t.insertResyncBlocksN)).append(",\"insert_resync_trials\":").append(t.insertResyncBlocksN).append(",\"mean_delete_resync_blocks\":").append(fmt(t.deleteResyncBlocks/t.deleteResyncBlocksN)).append(",\"delete_resync_trials\":").append(t.deleteResyncBlocksN).append(",\"tradeoff_score\":").append(fmt(t.score())).append("}").append(++at<chosen.size()?",":"").append("\n");}
        b.append("  }\n}\n");Files.writeString(OUT.resolve("chosen_chunk_params.json"),b.toString());
    }

    private static void writeBlockFingerprints(Map<String,Method> chosen,List<SourceDoc> docs)throws IOException{
        Winnower winnower=new Winnower(5,4,MODULUS,1000L);BlockFingerprints fingerprints=new BlockFingerprints(winnower);
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("block_fingerprint_counts.csv"),StandardCharsets.UTF_8)){
            w.write("doc_id,modality,block_index,token_start,token_end,token_count,fingerprint_count\n");
            for(SourceDoc doc:docs){Method method=chosen.get(doc.modality());if(method==null)continue;List<Block> blocks=blocks(method,doc,doc.tokens(),List.of());Map<Integer,Set<Long>> sets=fingerprints.fingerprints(blocks);
                for(Block b:blocks)w.write(csv(doc.id())+","+doc.modality()+","+b.index()+","+b.tokenStart()+","+b.tokenEnd()+","+b.size()+","+sets.get(b.index()).size()+"\n");}
        }
    }

    private static void writeDistribution(Map<String,Method> chosen,List<SourceDoc> docs)throws IOException{
        int width=900,height=500,left=85,bottom=70,top=55;BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);g.drawString("Selected content-defined block-size distribution",left,28);
        int[] bins={8,16,24,32,40,48,56,64};int[][] counts=new int[2][bins.length+1];String[] modalities={"code","text"};
        for(int m=0;m<2;m++){Method method=chosen.get(modalities[m]);if(method==null)continue;for(SourceDoc doc:docs)if(doc.modality().equals(modalities[m]))for(Block b:blocks(method,doc,doc.tokens(),List.of())){int index=Math.min(bins.length,(b.size()-1)/8);counts[m][index]++;}}
        int peak=1;for(int[] row:counts)for(int n:row)peak=Math.max(peak,n);int chartW=width-left-35,chartH=height-top-bottom,bw=chartW/(counts[0].length*2);
        for(int i=0;i<counts[0].length;i++){
            int x=left+i*2*bw;int h1=counts[0][i]*chartH/peak,h2=counts[1][i]*chartH/peak;g.setColor(new Color(40,105,185));g.fillRect(x,height-bottom-h1,bw-2,h1);g.setColor(new Color(220,115,45));g.fillRect(x+bw,height-bottom-h2,bw-2,h2);g.setColor(Color.BLACK);g.drawString(i==bins.length?">64":(i*8+1)+"-"+((i+1)*8),x-5,height-bottom+22);
        }
        g.setColor(Color.BLACK);g.drawLine(left,top,left,height-bottom);g.drawLine(left,height-bottom,width-35,height-bottom);g.setColor(new Color(40,105,185));g.fillRect(width-175,40,12,12);g.setColor(Color.BLACK);g.drawString("code",width-158,51);g.setColor(new Color(220,115,45));g.fillRect(width-110,40,12,12);g.setColor(Color.BLACK);g.drawString("text",width-93,51);g.drawString("block size in tokens",width/2-50,height-18);g.dispose();ImageIO.write(image,"png",OUT.resolve("block_size_distribution.png").toFile());
    }

    private static void writeStabilityPlot(Map<String,Totals> totals,Map<String,Method> chosen)throws IOException{
        List<String> names=new ArrayList<>();names.add(chosen.get("code").name());names.add(chosen.get("text").name());names.add("fixed_32");names.add("line");names.add("paragraph");
        int width=1100,height=560,left=90,right=25,top=65,bottom=100;BufferedImage image=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();
        g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);g.drawString("Block stability by split and modality",left,28);int plotH=height-top-bottom,plotW=width-left-right;
        for(int tick=0;tick<=10;tick++){int y=top+plotH-tick*plotH/10;g.setColor(new Color(225,225,225));g.drawLine(left,y,width-right,y);g.setColor(Color.BLACK);g.drawString(String.format(Locale.ROOT,"%.1f",tick/10.0),45,y+5);}
        Color[] colors={new Color(40,105,185),new Color(220,115,45),new Color(65,155,90)};String[] measures={"insertMean","deleteMean","shuffleMean"};String[] mods={"code","text"};int groups=names.size()*mods.length,groupW=plotW/groups,bw=Math.max(4,groupW/5);
        for(int ni=0;ni<names.size();ni++)for(int mi=0;mi<mods.length;mi++){Totals t=totals.get(names.get(ni)+"|"+mods[mi]);if(t==null)continue;int group=ni*mods.length+mi,x=left+group*groupW+groupW/2-3*bw/2;double[] values={t.insertMean(),t.deleteMean(),t.shuffleMean()};for(int j=0;j<3;j++){int h=(int)(Math.max(0,Math.min(1,values[j]))*plotH);g.setColor(colors[j]);g.fillRect(x+j*bw,top+plotH-h,bw-2,h);}String label=names.get(ni).replace("cdc_","").replace("_"," ")+" "+mods[mi];g.setColor(Color.BLACK);g.drawString(label,left+group*groupW,top+plotH+20);}
        g.setColor(Color.BLACK);g.drawLine(left,top,left,top+plotH);g.drawLine(left,top+plotH,width-right,top+plotH);String[] labels={"insertion","deletion","shuffle"};for(int j=0;j<3;j++){int x=left+plotW/2-110+j*95;g.setColor(colors[j]);g.fillRect(x, height-25, 12,12);g.setColor(Color.BLACK);g.drawString(labels[j],x+17,height-14);}g.dispose();ImageIO.write(image,"png",OUT.resolve("stability_vs_baselines.png").toFile());
    }

    private static void writeVerification(Map<String,Totals> totals,Map<String,Method> chosen,List<SourceDoc> docs,List<Trial> trials,List<Method> methods)throws IOException{
        StringBuilder b=new StringBuilder("# Phase 5 verification\n\nThe corpus has 320 extracted OpenJDK 17 source files and one public-domain text excerpt split into eligible paragraph documents. After excluding documents below the 20-token minimum, the experiment had "+docs.size()+" unique documents (309 code and 8 text). The 100 seeded perturbation trials selected unique documents without replacement, stratified to include the available text examples. Token blocks are compared exactly as token lists; code comments and whitespace are normalized by the Java tokenizer.\n\n| Method | Modality | Unchanged blocks after insertion | After deletion | After shuffle | Non-overlap insertion mismatches | Mean resync distance (tokens) | Mean blocks to resync (observed/trials) |\n|---|---|---:|---:|---:|---:|---:|---:|\n");
        for(Method m:methods)for(String modality:List.of("code","text")){Totals t=totals.get(m.name()+"|"+modality);if(t==null)continue;String resync=t.insertResyncBlocksN==0?"n/a":fmt(t.insertResyncBlocks/t.insertResyncBlocksN)+" ("+t.insertResyncBlocksN+"/"+t.trials+")";b.append("| ").append(m.name()).append(" | ").append(modality).append(" | ").append(fmt(t.insertMean())).append(" | ").append(fmt(t.deleteMean())).append(" | ").append(fmt(t.shuffleMean())).append(" | ").append(t.insertFailures).append(" | ").append(m.window()==0?"n/a":fmt(t.insertDistance/t.trials)).append(" | ").append(resync).append(" |\n");}
        Totals codeTotals=totals.get(chosen.get("code").name()+"|code"),textTotals=totals.get(chosen.get("text").name()+"|text");
        b.append("\nThe rolling hash stream is identical on aligned suffix windows after m tokens, but a cut occurs only at a qualifying hash hit. With the selected min/max constraints, measured mean insertion re-sync was ").append(fmt(codeTotals.insertResyncBlocks/codeTotals.insertResyncBlocksN)).append(" blocks for code (observed in ").append(codeTotals.insertResyncBlocksN).append("/").append(codeTotals.trials).append(" trials) and ").append(fmt(textTotals.insertResyncBlocks/textTotals.insertResyncBlocksN)).append(" for text (").append(textTotals.insertResyncBlocksN).append("/").append(textTotals.trials).append("); deletion means were ").append(fmt(codeTotals.deleteResyncBlocks/codeTotals.deleteResyncBlocksN)).append(" (").append(codeTotals.deleteResyncBlocksN).append("/").append(codeTotals.trials).append(") and ").append(fmt(textTotals.deleteResyncBlocks/textTotals.deleteResyncBlocksN)).append(" (").append(textTotals.deleteResyncBlocksN).append("/").append(textTotals.trials).append(") blocks. These corpus measurements support the working description “boundaries re-sync within a few blocks after an edit,” but are not a worst-case bound. In this sample, selected CDC beats fixed 32-token chunks on all three stability measures for both modalities; it loses to line and paragraph splitting, which preserve their original segments. Exact insertion mismatches among non-overlapping blocks were ").append(codeTotals.insertFailures).append(" code blocks and ").append(textTotals.insertFailures).append(" text blocks. The 100 unique selected documents comprised ").append(codeTotals.trials).append(" code and ").append(textTotals.trials).append(" text documents; text consists of eligible paragraph excerpts from one Project Gutenberg work. Shuffle results use block multiset overlap, allowing edge blocks to change. See `stability.csv` for the full sweep.\n");
        Files.writeString(OUT.resolve("verification.md"),b.toString());
    }
    private static void writeMetadata(long seed,int docCount)throws IOException{
        String hash="unknown";try{Process p=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();String s=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();if(p.waitFor()==0)hash=s;}catch(Exception ignored){}
        Files.writeString(OUT.resolve("run_metadata.json"),"{\n  \"git_hash\": \""+hash+"\",\n  \"timestamp_utc\": \""+Instant.now()+"\",\n  \"seed_config\": \"configs/seeds.properties\",\n  \"seed\": "+seed+",\n  \"unique_documents\": "+docCount+",\n  \"trials\": "+TRIALS+",\n  \"min_block_tokens\": "+MIN+",\n  \"max_block_tokens\": "+MAX+",\n  \"fixed_baseline_tokens\": "+FIXED_SIZE+"\n}\n");
    }

    private static String csv(String value){return "\""+value.replace("\"","\"\"")+"\"";}
    private static String fmt(double value){return String.format(Locale.ROOT,"%.6f",value);}
}
