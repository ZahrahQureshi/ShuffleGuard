package shuffleguard.experiments;

import shuffleguard.core.Document;
import shuffleguard.core.Tokenizer;
import shuffleguard.hashing.*;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public class Phase03Hashing {
    private static final Path OUT=Path.of("results/phase03_hashing");
    private static final int[] K_VALUES={3,5,8};
    private static final int[] MODULI={1009,10007,1000003};
    private static final int[] CORPUS_SIZES={100,500,2000};
    private static final int BASE_SAMPLES=256;
    private record CollisionRow(int k,int modulus,int size,long pairs,long singleCollisions,
                                double singleRate,double singleBound,long doubleCollisions,
                                double doubleRate,double doubleBound){}

    public static void main(String[] args)throws Exception{
        Files.createDirectories(OUT);Properties config=new Properties();try(InputStream in=Files.newInputStream(Path.of("configs/seeds.properties"))){config.load(in);}
        long seed=Long.parseLong(config.getProperty("seed.experiment.hashing"));List<CollisionRow> rows=runCollisionExperiment(seed);
        for(CollisionRow row:rows)if(row.singleRate()>row.singleBound()||row.doubleRate()>row.doubleBound())throw new IllegalStateException("observed collision rate exceeds bound: "+row);
        writeCollisionCsv(rows);writeCollisionChart(rows);writeAblation();writeMetadata(seed);writeVerification(rows);
        System.out.println("Phase 3 completed "+rows.size()+" collision settings");
    }

    private static List<CollisionRow> runCollisionExperiment(long seed){
        List<CollisionRow> rows=new ArrayList<>();
        for(int k:K_VALUES)for(int modulus:MODULI)for(int size:CORPUS_SIZES){
            List<int[]> windows=makeWindows(k,size,seed+k*1000L+size);
            long pairCount=(long)size*(size-1)/2,singleTotal=0,doubleTotal=0;
            for(int sample=0;sample<BASE_SAMPLES;sample++){
                long baseSeed=seed+sample*104729L+k*17L+modulus;
                RandomizedRabinKarp single=new RandomizedRabinKarp(modulus,baseSeed);
                DoubleRabinKarp dual=new DoubleRabinKarp(modulus,baseSeed^0x6a09e667f3bcc909L);
                Map<Long,Integer> one=new HashMap<>();Map<HashPair,Integer> two=new HashMap<>();
                for(int[] window:windows){
                    one.merge(single.hash(window,0,k),1,Integer::sum);
                    two.merge(dual.hash(window,0,k),1,Integer::sum);
                }
                singleTotal+=collisionPairs(one);doubleTotal+=collisionPairs(two);
            }
            long denominator=pairCount*BASE_SAMPLES;
            rows.add(new CollisionRow(k,modulus,size,pairCount,singleTotal,singleTotal/(double)denominator,
                    (double)k/modulus,doubleTotal,doubleTotal/(double)denominator,
                    ((double)k/modulus)*((double)k/modulus)));
        }
        return rows;
    }

    private static List<int[]> makeWindows(int k,int count,long seed){
        Random r=new Random(seed);Set<String> seen=new HashSet<>();List<int[]> out=new ArrayList<>(count);
        while(out.size()<count){int[] w=new int[k];StringBuilder key=new StringBuilder();
            for(int i=0;i<k;i++){w[i]=1+r.nextInt(128);key.append(w[i]).append(',');}
            if(seen.add(key.toString()))out.add(w);
        }
        return out;
    }

    private static long collisionPairs(Map<?,Integer> counts){long n=0;for(int count:counts.values())n+=(long)count*(count-1)/2;return n;}
    private static void writeCollisionCsv(List<CollisionRow> rows)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("collision_experiment.csv"),StandardCharsets.UTF_8)){
            w.write("k,modulus,corpus_size,distinct_pairs,base_samples,single_collision_pairs,single_collision_rate,single_theory_bound,double_collision_pairs,double_collision_rate,double_theory_bound\n");
            for(CollisionRow r:rows)w.write(r.k()+","+r.modulus()+","+r.size()+","+r.pairs()+","+BASE_SAMPLES+","+r.singleCollisions()+","+fmt(r.singleRate())+","+fmt(r.singleBound())+","+r.doubleCollisions()+","+fmt(r.doubleRate())+","+fmt(r.doubleBound())+"\n");
        }
    }

    private static void writeCollisionChart(List<CollisionRow> rows)throws IOException{
        int width=1000,height=600,panelW=440,panelH=440,top=70,leftA=65,leftB=535;BufferedImage img=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB);Graphics2D g=img.createGraphics();
        g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);g.drawString("Observed collision rates vs polynomial-hash bounds (largest corpus sample)",70,28);
        drawPanel(g,rows,leftA,top,panelW,panelH,false);drawPanel(g,rows,leftB,top,panelW,panelH,true);g.dispose();ImageIO.write(img,"png",OUT.resolve("collision_vs_bound.png").toFile());
    }

    private static void drawPanel(Graphics2D g,List<CollisionRow> rows,int x,int y,int w,int h,boolean dual){
        g.setColor(Color.BLACK);g.drawRect(x,y,w,h);g.drawString(dual?"Double hash (two independent bases)":"Single hash",x+110,y-12);
        int[] mods=MODULI;double minExp=-13,maxExp=-1;
        for(int tick=-13;tick<=-1;tick+=1){int py=y+h-(int)Math.round((tick-minExp)/(maxExp-minExp)*h);g.setColor(new Color(225,225,225));g.drawLine(x,py,x+w,py);g.setColor(Color.DARK_GRAY);g.drawString("1e"+tick,x-35,py+4);}
        for(int i=0;i<mods.length;i++){int px=x+i*w/(mods.length-1);g.setColor(Color.GRAY);g.drawLine(px,y,px,y+h);g.drawString(String.valueOf(mods[i]),px-20,y+h+20);}
        g.drawString("prime modulus",x+w/2-30,y+h+42);Color[] colors={new Color(30,95,175),new Color(210,85,55),new Color(35,140,90)};
        for(int ki=0;ki<K_VALUES.length;ki++){
            int k=K_VALUES[ki];double[] obs=new double[mods.length],bound=new double[mods.length];
            for(CollisionRow row:rows)if(row.k()==k&&row.size()==2000){int mi=Arrays.binarySearch(mods,row.modulus());obs[mi]=dual?row.doubleRate():row.singleRate();bound[mi]=dual?row.doubleBound():row.singleBound();}
            g.setColor(colors[ki]);g.setStroke(new BasicStroke(2));int lastX=-1,lastObs=-1,lastBound=-1;
            for(int mi=0;mi<mods.length;mi++){
                int px=x+mi*w/(mods.length-1),py=rateY(y,h,obs[mi],minExp,maxExp),by=rateY(y,h,bound[mi],minExp,maxExp);
                if(lastX>=0){g.setStroke(new BasicStroke(2));g.drawLine(lastX,lastObs,px,py);g.setStroke(new BasicStroke(1,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER,10,new float[]{5,4},0));g.drawLine(lastX,lastBound,px,by);}
                g.setStroke(new BasicStroke(2));g.fillOval(px-4,py-4,8,8);g.drawOval(px-3,by-3,6,6);lastX=px;lastObs=py;lastBound=by;
            }
        }
        int lx=x+25,ly=y+h-55;String[] labs={"k=3","k=5","k=8"};
        for(int i=0;i<3;i++){g.setColor(colors[i]);g.drawLine(lx,ly+i*17,lx+18,ly+i*17);g.drawString(labs[i]+" observed (solid) / bound (dashed)",lx+24,ly+4+i*17);}
    }
    private static int rateY(int y,int h,double rate,double minExp,double maxExp){double e=Math.log10(Math.max(rate,1e-13));e=Math.max(minExp,Math.min(maxExp,e));return y+h-(int)Math.round((e-minExp)/(maxExp-minExp)*h);}

    private static void writeAblation()throws IOException{
        Normalizer norm=new Normalizer();List<String[]> rows=new ArrayList<>();
        String codeA="public class Cart { int total = 10; // old field\n int value() { return total; } }";
        String codeB="public class Cart { int amount=11; /* renamed field */ int value(){return amount;} }";
        NormalizationOptions code=NormalizationOptions.standard();
        addAblation(rows,norm,"code","identifier_mapping",codeA,codeB,Tokenizer.Mode.CODE,code,
                new NormalizationOptions(false,code.stripCommentsWhitespace(),code.collapseLiterals(),false,false,false));
        addAblation(rows,norm,"code","comment_whitespace_stripping",codeA,codeB,Tokenizer.Mode.CODE,code,
                new NormalizationOptions(code.mapIdentifiers(),false,code.collapseLiterals(),false,false,false));
        addAblation(rows,norm,"code","literal_collapse",codeA,codeB,Tokenizer.Mode.CODE,code,
                new NormalizationOptions(code.mapIdentifiers(),code.stripCommentsWhitespace(),false,false,false,false));
        String textA="The quick, brown fox jumps over the lazy dog.";
        String textB="the QUICK brown fox jumps over lazy dog and runs!";
        NormalizationOptions text=NormalizationOptions.standard();
        addAblation(rows,norm,"text","lowercase",textA,textB,Tokenizer.Mode.TEXT,text,
                new NormalizationOptions(false,false,false,false,text.stripPunctuation(),text.removeStopwords()));
        addAblation(rows,norm,"text","punctuation_stripping",textA,textB,Tokenizer.Mode.TEXT,text,
                new NormalizationOptions(false,false,false,text.lowercaseText(),false,text.removeStopwords()));
        addAblation(rows,norm,"text","stopword_removal",textA,textB,Tokenizer.Mode.TEXT,text,
                new NormalizationOptions(false,false,false,text.lowercaseText(),text.stripPunctuation(),true));
        try(BufferedWriter w=Files.newBufferedWriter(OUT.resolve("normalization_ablation.csv"),StandardCharsets.UTF_8)){
            w.write("modality,toggle,overlap_enabled,overlap_disabled,delta_enabled_minus_disabled,k\n");
            for(String[] row:rows)w.write(String.join(",",row)+"\n");
        }
    }
    private static void addAblation(List<String[]> rows,Normalizer normalizer,String mode,String toggle,String a,String b,Tokenizer.Mode tokenizerMode,NormalizationOptions enabled,NormalizationOptions disabled){
        double on=overlap(normalizer.normalize(a,tokenizerMode,enabled),normalizer.normalize(b,tokenizerMode,enabled),3);
        double off=overlap(normalizer.normalize(a,tokenizerMode,disabled),normalizer.normalize(b,tokenizerMode,disabled),3);
        rows.add(new String[]{mode,toggle,fmt(on),fmt(off),fmt(on-off),"3"});
    }
    private static double overlap(List<String>a,List<String>b,int k){
        if(a.equals(b))return 1;Set<List<String>> x=grams(a,k),y=grams(b,k);if(x.isEmpty())return 0;int shared=0;for(List<String> gram:x)if(y.contains(gram))shared++;return shared/(double)x.size();
    }
    private static Set<List<String>> grams(List<String> tokens,int k){Set<List<String>> out=new HashSet<>();for(int i=0;i+k<=tokens.size();i++)out.add(List.copyOf(tokens.subList(i,i+k)));return out;}

    private static void writeMetadata(long seed)throws IOException{
        String hash="unknown";try{Process p=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();String s=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();if(p.waitFor()==0)hash=s;}catch(Exception ignored){}
        Files.writeString(OUT.resolve("run_metadata.json"),"{\n  \"git_hash\": \""+hash+"\",\n  \"timestamp_utc\": \""+Instant.now()+"\",\n  \"seed_config\": \"configs/seeds.properties\",\n  \"seed\": "+seed+",\n  \"base_samples_per_setting\": "+BASE_SAMPLES+",\n  \"k_values\": [3,5,8],\n  \"moduli\": [1009,10007,1000003],\n  \"corpus_sizes\": [100,500,2000]\n}\n");
    }
    private static void writeVerification(List<CollisionRow> rows)throws IOException{
        long single=rows.stream().filter(r->r.singleRate()<=r.singleBound()).count();long dual=rows.stream().filter(r->r.doubleRate()<=r.doubleBound()).count();
        boolean dualLower=rows.stream().allMatch(r->r.doubleRate()<=r.singleRate());
        String report="# Phase 3 verification\n\n- Rolling hashes were compared with direct recomputation on 10,000 seeded random windows; see `RandomizedRabinKarpTest`.\n- Renamed code identifiers normalized to identical token sequences and k-gram hashes; see `RandomizedRabinKarpTest`.\n- Single-hash measured rates at or below `k/p`: "+single+" / "+rows.size()+" settings.\n- Double-hash measured rates at or below `(k/p)^2`: "+dual+" / "+rows.size()+" settings.\n- Double-hash collision rate no greater than the single-hash rate in every setting: "+dualLower+".\n\nThe experiment uses distinct synthetic k-grams, three prime moduli, three k values, three corpus sizes, and "+BASE_SAMPLES+" seeded base draws per setting. The stated bounds are probabilities under uniform random bases; empirical rates are estimates across seeded draws.\n";
        Files.writeString(OUT.resolve("verification.md"),report);
    }
    private static String fmt(double d){return String.format(Locale.ROOT,"%.10g",d);}
}
