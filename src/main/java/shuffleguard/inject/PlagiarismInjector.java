package shuffleguard.inject;

import shuffleguard.core.*;
import java.util.*;

public class PlagiarismInjector {
    private final Tokenizer tokenizer;
    private final ContentDefinedChunker chunker = new ContentDefinedChunker(4, 48);
    public PlagiarismInjector(Tokenizer tokenizer) { this.tokenizer = tokenizer; }

    public InjectedPair inject(Document source, RecipeParams params, Random random) {
        return inject(source, params, random, -1L);
    }

    public InjectedPair inject(Document source, RecipeParams params, Random random, long seed) {
        List<Block> blocks = chunker.chunk(source);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < blocks.size(); i++) order.add(i);
        if (params.shuffleBlocks()) Collections.shuffle(order, random);
        int[] permutation = order.stream().mapToInt(Integer::intValue).toArray();
        List<String> out = new ArrayList<>();
        List<Integer> alignment = new ArrayList<>();
        String[] junk = {"however", "therefore", "additional", "material", "appears", "here"};
        for (int originalIndex : order) {
            List<String> part = new ArrayList<>(blocks.get(originalIndex).tokens());
            for (int i = 0; i < part.size(); i++) {
                if (random.nextDouble() < params.deleteFrac()) { part.set(i, null); continue; }
                if (random.nextDouble() < params.editFrac()) part.set(i, "changed" + random.nextInt(17));
                else if (random.nextDouble() < params.renameFrac() && isRenameable(part.get(i)))
                    part.set(i, "renamed" + Math.floorMod(part.get(i).hashCode(), 997));
            }
            for (String token : part) if (token != null) { out.add(token); alignment.add(originalIndex); }
            int count = (int)Math.floor(source.size() * params.junkFrac() / Math.max(1, blocks.size()));
            for (int i = 0; i < count; i++) { out.add(junk[random.nextInt(junk.length)]); alignment.add(-1); }
        }
        Document copy = new Document(source.id() + "_copy_" + random.nextInt(Integer.MAX_VALUE), source.source(), out);
        return new InjectedPair(source, copy, blocks, permutation, alignment, params, seed);
    }

    private boolean isRenameable(String token) {
        if (token == null || token.isBlank()) return false;
        if (token.equals("NUM") || token.equals("STR")) return false;
        if (token.length() == 1 && !Character.isLetterOrDigit(token.charAt(0)) && token.charAt(0) != '_') return false;
        if (tokenizer.mode() == Tokenizer.Mode.CODE) return token.matches("[a-zA-Z_$][a-zA-Z0-9_$]*") && !JAVA_WORDS.contains(token);
        return token.matches("[a-zA-Z0-9]+");
    }

    private static final Set<String> JAVA_WORDS = Set.of("abstract","assert","boolean","break","byte","case","catch","char","class","const","continue","default","do","double","else","enum","extends","final","finally","float","for","goto","if","implements","import","instanceof","int","interface","long","native","new","package","private","protected","public","return","short","static","strictfp","super","switch","synchronized","this","throw","throws","transient","try","void","volatile","while","true","false","null","var","record","sealed","permits","yield","module","open","opens","exports","requires","transitive","to","uses","provides","with");
}
