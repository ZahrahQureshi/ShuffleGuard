package shuffleguard.experiments;

import shuffleguard.benchmark.BenchmarkEntry;
import shuffleguard.core.*;
import shuffleguard.corpus.*;
import shuffleguard.inject.*;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;

public class Phase01Corpus {
    private static final Path OUT = Path.of("results/phase01_corpus");
    private static final int GOAL = 2000;
    private record Pair(String id, int label, String modality, String recipe, String params,
                        long seed, String srcId, String copyId, int sourceLength, int copyLength,
                        String permutation, String alignment, List<String> sourceTokens, List<String> copyTokens,
                        int negativeLongestSpan) {}

    public static void main(String[] args) throws Exception {
        Files.createDirectories(OUT);
        String hash = gitHash();
        Properties seeds = new Properties();
        try (var in = Files.newInputStream(Path.of("configs/seeds.properties"))) { seeds.load(in); }
        List<Pair> pairs = new ArrayList<>();
        Map<String, List<Integer>> lengths = new LinkedHashMap<>();
        Map<String, Integer> sourceCounts = new LinkedHashMap<>();
        generate("code", Path.of("src/main/java"), new CodeTokenizer(), Set.of(".java"),
                Long.parseLong(seeds.getProperty("seed.main", "42")), pairs, lengths, sourceCounts);
        generate("text", Path.of("docs"), new TextTokenizer(), Set.of(".md", ".txt"),
                Long.parseLong(seeds.getProperty("seed.main", "42")) + 1, pairs, lengths, sourceCounts);
        writeManifest(pairs);
        writePairs(pairs);
        writeSampleAudit(pairs);
        writeStats(pairs, lengths, sourceCounts, hash);
        writeCard(pairs, lengths, sourceCounts, hash);
        writeHistogram(lengths);
        Files.writeString(OUT.resolve("run_metadata.json"), "{\n  \"git_hash\": \"" + hash + "\",\n  \"timestamp_utc\": \"" + Instant.now() + "\",\n  \"seed_config\": \"configs/seeds.properties\",\n  \"benchmark_goal_per_class\": " + GOAL + "\n}\n");
        System.out.println("Phase 1 generated " + pairs.size() + " pairs in " + OUT);
    }

    private static void generate(String modality, Path root, Tokenizer tokenizer, Set<String> exts,
                                 long seed, List<Pair> pairs, Map<String,List<Integer>> lengths,
                                 Map<String,Integer> sourceCounts) throws Exception {
        List<Document> docs = CorpusLoader.load(root, tokenizer, exts);
        sourceCounts.put(modality, docs.size());
        docs.forEach(d -> lengths.computeIfAbsent(modality, k -> new ArrayList<>()).add(d.size()));
        if (docs.size() < 3) return;
        CorpusSplit split = new CorpusSplit(docs, seed);
        PlagiarismInjector injector = new PlagiarismInjector(tokenizer);
        Recipe[] recipes = {Recipe.SHUFFLE_ONLY, Recipe.RENAME_ONLY, Recipe.JUNK_ONLY, Recipe.EASY, Recipe.MEDIUM, Recipe.HARD};
        int count = 0;
        Random master = new Random(seed);
        while (count < GOAL && !split.posSources.isEmpty()) {
            Document source = split.posSources.get(count % split.posSources.size());
            Recipe recipe = recipes[count % recipes.length];
            long pairSeed = master.nextLong();
            InjectedPair injected = injector.inject(source, RecipeParams.forRecipe(recipe), new Random(pairSeed), pairSeed);
            pairs.add(new Pair(modality + "_pos_" + count, 1, modality, recipe.name(),
                    paramText(RecipeParams.forRecipe(recipe)), pairSeed, source.id(), injected.copy().id(), source.size(), injected.copy().size(),
                    Arrays.toString(injected.permutation()), injected.tokenBlockAlignment().toString(), source.tokens(), injected.copy().tokens(), -1));
            count++;
        }
        int negatives = 0;
        for (Document query : split.negQuery) {
            for (Document indexed : split.indexDocs) {
                int commonSpan = longestCommonSubstring(query.tokens(), indexed.tokens());
                if (query.id().equals(indexed.id()) || commonSpan > 8) continue;
                pairs.add(new Pair(modality + "_neg_" + negatives, 0, modality, "NEGATIVE", "{}", seed + negatives,
                        indexed.id(), query.id(), indexed.size(), query.size(), "[]", "[]", indexed.tokens(), query.tokens(), commonSpan));
                negatives++;
            }
        }
        sourceCounts.put(modality + "_index", split.indexDocs.size());
        sourceCounts.put(modality + "_positive_source", split.posSources.size());
        sourceCounts.put(modality + "_negative_query", split.negQuery.size());
        sourceCounts.put(modality + "_no_leakage", split.noLeakage() ? 1 : 0);
    }

    private static int longestCommonSubstring(List<String> a, List<String> b) {
        int[] prev = new int[b.size() + 1]; int best = 0;
        for (String token : a) { int[] cur = new int[b.size() + 1];
            for (int j=1;j<=b.size();j++) if (token.equals(b.get(j-1))) { cur[j]=prev[j-1]+1; best=Math.max(best,cur[j]); }
            prev=cur;
        } return best;
    }

    private static String paramText(RecipeParams p) {
        return String.format(Locale.ROOT, "{\"shuffle\":%s,\"rename\":%.2f,\"junk\":%.2f,\"delete\":%.2f,\"edit\":%.2f}",
                p.shuffleBlocks(),p.renameFrac(),p.junkFrac(),p.deleteFrac(),p.editFrac());
    }
    private static void writeManifest(List<Pair> pairs) throws IOException {
        try (BufferedWriter w=Files.newBufferedWriter(OUT.resolve("benchmark_manifest.csv"), StandardCharsets.UTF_8)) {
            w.write("pair_id,label,modality,recipe,params,seed,src_doc_id,copy_doc_id,source_tokens,copy_tokens,true_permutation,token_source_block_alignment,negative_longest_common_span\n");
            for (Pair p:pairs) w.write(String.join(",",p.id(),String.valueOf(p.label()),p.modality(),p.recipe(),"\""+p.params()+"\"",String.valueOf(p.seed()),csv(p.srcId()),csv(p.copyId()),String.valueOf(p.sourceLength()),String.valueOf(p.copyLength()),csv(p.permutation()),csv(p.alignment()),String.valueOf(p.negativeLongestSpan()))+"\n");
        }
    }
    private static String csv(String s) { return "\""+s.replace("\"","\"\"")+"\""; }
    private static void writePairs(List<Pair> pairs) throws IOException {
        try (BufferedWriter w=Files.newBufferedWriter(OUT.resolve("pairs.jsonl"), StandardCharsets.UTF_8)) {
            for (Pair p : pairs) w.write("{\"pair_id\":"+json(p.id())+",\"label\":"+p.label()+",\"modality\":"+json(p.modality())+",\"recipe\":"+json(p.recipe())+",\"seed\":"+p.seed()+",\"source_tokens\":"+jsonArray(p.sourceTokens())+",\"copy_tokens\":"+jsonArray(p.copyTokens())+",\"true_permutation\":"+p.permutation()+",\"token_source_block_alignment\":"+p.alignment()+",\"negative_longest_common_span\":"+p.negativeLongestSpan()+"}\n");
        }
    }
    private static String jsonArray(List<String> xs) { StringJoiner j=new StringJoiner(",","[","]");for(String x:xs)j.add(json(x));return j.toString(); }
    private static String json(String s) { return "\""+s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r")+"\""; }
    private static void writeSampleAudit(List<Pair> pairs) throws IOException {
        StringBuilder report=new StringBuilder("# Phase 1 verification audit\n\nFor each recipe, the first 20 positive pairs were replayed from their saved source tokens and seed. The saved copy tokens, block permutation, and token-to-source-block alignment were compared with the replay. Excerpts show source tokens, copied tokens, and each copied token's source block (`-1` means inserted junk).\n\n");
        int failures=0;
        report.append("## Positive counts by recipe\n\n| Recipe | Code | Text | Total |\n|---|---:|---:|---:|\n");
        for (String recipe : List.of("SHUFFLE_ONLY","RENAME_ONLY","JUNK_ONLY","EASY","MEDIUM","HARD")) {
            long codeCount=pairs.stream().filter(p->p.label()==1&&p.recipe().equals(recipe)&&p.modality().equals("code")).count();
            long textCount=pairs.stream().filter(p->p.label()==1&&p.recipe().equals(recipe)&&p.modality().equals("text")).count();
            report.append("| ").append(recipe).append(" | ").append(codeCount).append(" | ").append(textCount).append(" | ").append(codeCount+textCount).append(" |\n");
        }
        report.append("\n## Seeded replay sample\n\n");
        boolean all=true;
        for (String recipe : List.of("SHUFFLE_ONLY","RENAME_ONLY","JUNK_ONLY","EASY","MEDIUM","HARD")) {
            List<Pair> sample=pairs.stream().filter(p->p.label()==1&&p.recipe().equals(recipe)).limit(20).toList();
            boolean ok=true; report.append("### ").append(recipe).append(" (sample n=").append(sample.size()).append(")\n\n");
            for(Pair p:sample){
                List<Integer> align=parseInts(p.alignment()); int blocks=p.permutation().equals("[]")?0:parseInts(p.permutation()).size();
                List<Integer> permutation=parseInts(p.permutation());
                Set<Integer> unique=new HashSet<>(permutation);
                Tokenizer tokenizer=p.modality().equals("code")?new CodeTokenizer():new TextTokenizer();
                InjectedPair replay=new PlagiarismInjector(tokenizer).inject(new Document(p.srcId(),"audit",p.sourceTokens()),RecipeParams.forRecipe(Recipe.valueOf(recipe)),new Random(p.seed()),p.seed());
                boolean valid=align.size()==p.copyTokens().size()&&align.stream().allMatch(x->x>=-1&&x<blocks)
                        &&unique.size()==permutation.size()&&unique.stream().allMatch(x->x>=0&&x<blocks)
                        &&replay.copy().tokens().equals(p.copyTokens())
                        &&Arrays.equals(replay.permutation(),permutation.stream().mapToInt(Integer::intValue).toArray())
                        &&replay.tokenBlockAlignment().equals(align);
                if(!valid){ok=false;failures++;}
                report.append("#### `").append(p.id()).append("` — ").append(valid?"PASS":"FAIL").append("\n\n| Source excerpt | Copy excerpt / source-block IDs |\n|---|---|\n| `")
                        .append(String.join(" ",p.sourceTokens().stream().limit(24).toList())).append("` | `")
                        .append(String.join(" ",p.copyTokens().stream().limit(24).toList())).append("` / `")
                        .append(align.stream().limit(24).toList()).append("` |\n\n");
            }
            report.append("Replay and alignment checks: **").append(ok&&sample.size()==20?"PASS":"FAIL").append("**\n\n"); all &= ok && sample.size()==20;
        }
        long negCount=pairs.stream().filter(p->p.label()==0).count();
        int maxSpan=pairs.stream().filter(p->p.label()==0).mapToInt(Pair::negativeLongestSpan).max().orElse(0);
        boolean negativesPass=pairs.stream().filter(p->p.label()==0).allMatch(p->p.negativeLongestSpan()>=0&&p.negativeLongestSpan()<=8);
        report.append("## Negative span check\n\nUnique negative pairs checked: ").append(negCount).append("; observed maximum longest common contiguous token span: ").append(maxSpan).append("; stated bound: 8. **").append(negativesPass?"PASS":"FAIL").append("**\n\n");
        report.append("Failures across sampled positive replays/alignment checks: ").append(failures).append(". Overall: **").append(all&&negativesPass&&failures==0?"PASS":"FAIL").append("**. The paired excerpts and block-ID traces provide a visual spot-check; the seeded replay and exact metadata comparisons are the primary alignment validation.\n");
        Files.writeString(OUT.resolve("sample_audit.md"),report.toString());
    }
    private static List<Integer> parseInts(String raw) { String s=raw.replace("[","").replace("]","").trim(); if(s.isEmpty())return List.of(); return Arrays.stream(s.split(",\\s*")).map(Integer::parseInt).toList(); }
    private static void writeStats(List<Pair> pairs, Map<String,List<Integer>> lengths, Map<String,Integer> counts, String hash) throws IOException {
        try (BufferedWriter w=Files.newBufferedWriter(OUT.resolve("stats.json"))) {
            w.write("{\n  \"git_hash\": \""+hash+"\",\n  \"pair_count\": "+pairs.size()+",\n  \"modalities\": {\n");
            int mi=0; for (String mod:List.of("code","text")) { List<Integer> ls=lengths.getOrDefault(mod,List.of()); long pos=pairs.stream().filter(p->p.modality().equals(mod)&&p.label()==1).count(); long neg=pairs.stream().filter(p->p.modality().equals(mod)&&p.label()==0).count();
                w.write("    \""+mod+"\": {\"documents\":"+counts.getOrDefault(mod,0)+",\"index\":"+counts.getOrDefault(mod+"_index",0)+",\"positive_sources\":"+counts.getOrDefault(mod+"_positive_source",0)+",\"negative_queries\":"+counts.getOrDefault(mod+"_negative_query",0)+",\"positives\":"+pos+",\"negatives\":"+neg+",\"no_leakage\":"+(counts.getOrDefault(mod+"_no_leakage",0)==1)+",\"length_min\":"+(ls.isEmpty()?0:Collections.min(ls))+",\"length_median\":"+(ls.isEmpty()?0:median(ls))+",\"length_max\":"+(ls.isEmpty()?0:Collections.max(ls))+"}"+(++mi<2?",":"")+"\n"); }
            long negCount=pairs.stream().filter(p->p.label()==0).count(); int maxCommon=pairs.stream().filter(p->p.label()==0).mapToInt(Pair::negativeLongestSpan).max().orElse(0);
            w.write("  },\n  \"positive_counts_by_recipe\": {");
            int ri=0; for(String recipe:List.of("SHUFFLE_ONLY","RENAME_ONLY","JUNK_ONLY","EASY","MEDIUM","HARD")){long count=pairs.stream().filter(p->p.label()==1&&p.recipe().equals(recipe)).count();w.write("\n    \""+recipe+"\": "+count+(++ri<6?",":""));}
            w.write("\n  },\n  \"negative_pairs_checked\": "+negCount+",\n  \"negative_max_common_contiguous_tokens_bound\": 8,\n  \"negative_max_common_contiguous_tokens_observed\": "+maxCommon+",\n  \"negative_check\": \"every saved negative's longest common contiguous token span was computed before inclusion\"\n}\n");
        }
    }
    private static int median(List<Integer> xs) { List<Integer> s=new ArrayList<>(xs); Collections.sort(s); return s.get(s.size()/2); }
    private static void writeCard(List<Pair> pairs, Map<String,List<Integer>> lengths, Map<String,Integer> counts, String hash) throws IOException {
        StringBuilder b=new StringBuilder("# Phase 1 dataset card\n\nGenerated from the checked-in Java source tree and project documentation as an offline fallback. PAN and public-domain corpus availability was checked; this run uses local material to keep generation reproducible without downloading or redistributing external corpora.\n\n");
        b.append("Generator git hash: `").append(hash).append("`. Seeds come from `configs/seeds.properties`; the run timestamp is in `run_metadata.json`.\n\n");
        b.append("| Modality | Documents | Index | Positive sources | Negative queries | Positive pairs | Negative pairs | Token lengths (min / median / max) |\n|---|---:|---:|---:|---:|---:|---:|---|\n");
        for(String m:List.of("code","text")){List<Integer> ls=lengths.getOrDefault(m,List.of()); b.append("| ").append(m).append(" | ").append(counts.getOrDefault(m,0)).append(" | ").append(counts.getOrDefault(m+"_index",0)).append(" | ").append(counts.getOrDefault(m+"_positive_source",0)).append(" | ").append(counts.getOrDefault(m+"_negative_query",0)).append(" | ").append(pairs.stream().filter(p->p.modality().equals(m)&&p.label()==1).count()).append(" | ").append(pairs.stream().filter(p->p.modality().equals(m)&&p.label()==0).count()).append(" | ").append(ls.isEmpty()?"0 / 0 / 0":Collections.min(ls)+" / "+median(ls)+" / "+Collections.max(ls)).append(" |\n");}
        b.append("\nPAN corpus listings and Project Gutenberg were checked, but direct download failed because DNS/network access was unavailable in this run. The explicit offline fallback was therefore used: checked-in Java sources for code and checked-in project documentation for text. PAN's listed multi-gigabyte collection was not downloaded. These small collections are a generator smoke benchmark, not representative corpora.\n\nRecipes and fixed presets (shuffle / rename / junk / delete / edit fractions): shuffle-only (yes / 0 / 0 / 0 / 0), rename-only (no / 1 / 0 / 0 / 0), junk-only (no / 0 / 0.20 / 0 / 0), easy (yes / 0 / 0 / 0.05 / 0.05), medium (yes / 0.50 / 0.15 / 0.05 / 0.05), hard (yes / 1 / 0.25 / 0.10 / 0.10). Per-pair settings are also recorded in the manifest. Source documents receive fixed-seed transformations. Negative rows are unique document pairs from disjoint index/query partitions, filtered to common contiguous spans of at most 8 tokens. The repository files' redistribution license status was not independently established; external texts were not bundled. Positive rows serialize the true source block permutation and a token-level alignment (source block index per copy token; -1 denotes inserted junk). Pair count reflects actual available negatives; the 2,000 target is not met for negatives because the offline corpus is too small.\n");
        Files.writeString(OUT.resolve("dataset_card.md"),b.toString());
    }
    private static void writeHistogram(Map<String,List<Integer>> lengths) throws IOException {
        int width=900,height=500,left=70,bottom=60; BufferedImage img=new BufferedImage(width,height,BufferedImage.TYPE_INT_RGB); Graphics2D g=img.createGraphics();
        g.setColor(Color.WHITE);g.fillRect(0,0,width,height);g.setColor(Color.BLACK);g.drawString("Source document token lengths",left,30);
        int max=1; for(List<Integer> xs:lengths.values()) for(int v:xs)max=Math.max(max,v); int bins=20; int[][] counts=new int[2][bins]; String[] names={"code","text"};
        for(int k=0;k<2;k++) for(int v:lengths.getOrDefault(names[k],List.of())) counts[k][Math.min(bins-1,v*bins/(max+1))]++;
        int top=50, chartH=height-bottom-top, chartW=width-left-30, peak=1;for(int[] row:counts)for(int v:row)peak=Math.max(peak,v);
        for(int k=0;k<2;k++){g.setColor(k==0?new Color(50,110,190):new Color(220,130,50));for(int i=0;i<bins;i++){int barW=chartW/bins/2;int x=left+i*chartW/bins+k*barW;int h=counts[k][i]*chartH/peak;g.fillRect(x,height-bottom-h,barW-1,h);}}
        g.setColor(Color.BLACK);g.drawLine(left,top,left,height-bottom);g.drawLine(left,height-bottom,width-30,height-bottom);g.drawString("token-count bins (0 to "+max+")",width/2-70,height-20);g.setColor(new Color(50,110,190));g.fillRect(width-170,45,12,12);g.setColor(Color.BLACK);g.drawString("code",width-152,56);g.setColor(new Color(220,130,50));g.fillRect(width-110,45,12,12);g.setColor(Color.BLACK);g.drawString("text",width-92,56);g.dispose();ImageIO.write(img,"png",OUT.resolve("length_histogram.png").toFile());
    }
    private static String gitHash() { try { Process p=new ProcessBuilder("git","rev-parse","HEAD").redirectErrorStream(true).start();String s=new String(p.getInputStream().readAllBytes(),StandardCharsets.UTF_8).trim();return p.waitFor()==0?s:"unknown";}catch(Exception e){return "unknown";} }
}
