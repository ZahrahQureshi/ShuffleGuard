package shuffleguard.benchmark;

// One row in benchmark_manifest.csv.
public record BenchmarkEntry(
        String pairId,
        int label,            // 1 = positive (copy), 0 = negative (genuine)
        String modality,      // "text" or "code"
        String recipe,        // recipe name or "NEGATIVE"
        boolean shuffleBlocks,
        double renameFrac,
        double junkFrac,
        double deleteFrac,
        double editFrac,
        long seed,
        String srcDocId,
        String copyDocId
) {
    public static String csvHeader() {
        return "pair_id,label,modality,recipe,shuffle_blocks,rename_frac,"
                + "junk_frac,delete_frac,edit_frac,seed,src_doc_id,copy_doc_id";
    }

    public String toCsvRow() {
        return String.join(",",
                pairId,
                String.valueOf(label),
                modality,
                recipe,
                shuffleBlocks ? "1" : "0",
                String.format("%.2f", renameFrac),
                String.format("%.2f", junkFrac),
                String.format("%.2f", deleteFrac),
                String.format("%.2f", editFrac),
                String.valueOf(seed),
                srcDocId,
                copyDocId);
    }
}
