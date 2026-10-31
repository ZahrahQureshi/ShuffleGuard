package shuffleguard.paper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Builds submission tables and copies experiment figures from saved results. */
public final class PaperAssets {
    private static final Path PAPER = Path.of("paper");
    private static final Path RESULTS = Path.of("results");
    private PaperAssets() { }

    public static void main(String[] args) throws Exception {
        Files.createDirectories(PAPER.resolve("tables"));
        Files.createDirectories(PAPER.resolve("figures"));
        writeMainTable();
        writeAblationTable();
        writeSignificanceTable();
        writeAdversaryTable();
        writeMetricMacros();
        copyFigures();
        System.out.println("Generated paper assets from saved result files.");
    }

    private static void writeMainTable() throws IOException {
        List<Map<String,String>> rows=csv(RESULTS.resolve("phase11_eval/main_table.csv"));
        StringBuilder b=new StringBuilder("% Generated from results/phase11_eval/main_table.csv\n")
                .append("\\begin{tabular}{llrrrrrr}\n\\toprule\nDetector & Recipe & AUC & CI low & CI high & Precision & Recall & F1 \\\\\n\\midrule\n");
        for(String recipe:List.of("ALL","SHUFFLE_ONLY","RENAME_ONLY","JUNK_ONLY","EASY","MEDIUM","HARD"))
            for(Map<String,String> r:rows) if("ALL".equals(r.get("modality"))&&recipe.equals(r.get("recipe"))&&
                    (r.get("detector").startsWith("pipeline_l3_mean_")||Set.of("plain_lcs","moss_winnowing","greedy_string_tiling","rk_kgram_set").contains(r.get("detector")))) {
                b.append(detector(r.get("detector"))).append(" & ").append(recipe.replace('_',' ')).append(" & ")
                        .append(r.get("auc")).append(" & ").append(r.get("auc_ci_low")).append(" & ").append(r.get("auc_ci_high")).append(" & ").append(r.get("precision")).append(" & ")
                        .append(r.get("recall")).append(" & ").append(r.get("f1")).append(" \\\\\n");
            }
        b.append("\\bottomrule\n\\end{tabular}\n");
        Files.writeString(PAPER.resolve("tables/main_comparison.tex"),b,StandardCharsets.UTF_8);
    }

    private static void writeAblationTable() throws IOException {
        List<Map<String,String>> rows=csv(RESULTS.resolve("phase11_eval/ablation_table.csv"));
        StringBuilder b=new StringBuilder("% Generated from results/phase11_eval/ablation_table.csv\n")
                .append("\\begin{tabular}{lrrlrrr}\n\\toprule\nVariant & AUC & $\\Delta$ AUC & 95\\% CI for $\\Delta$ AUC & $p$ & F1 & $\\Delta$ F1 \\\\\n\\midrule\n");
        for(Map<String,String> r:rows) if("ALL".equals(r.get("modality"))&&"ALL".equals(r.get("recipe")))
            b.append(r.get("variant").replace('_',' ')).append(" & ").append(r.get("auc")).append(" & ")
                    .append(r.get("auc_delta_vs_full")).append(" & [").append(r.get("auc_delta_ci_low")).append(", ").append(r.get("auc_delta_ci_high")).append("] & ").append(r.get("paired_bootstrap_p")).append(" & ").append(r.get("f1")).append(" & ")
                    .append(r.get("f1_delta_vs_full")).append(" \\\\\n");
        b.append("\\bottomrule\n\\end{tabular}\n");
        Files.writeString(PAPER.resolve("tables/ablation.tex"),b,StandardCharsets.UTF_8);
    }

    private static void writeSignificanceTable() throws IOException {
        List<Map<String,String>> rows=csv(RESULTS.resolve("phase11_eval/significance.csv"));
        StringBuilder b=new StringBuilder("% Generated from results/phase11_eval/significance.csv\n")
                .append("\\begin{tabular}{lrrrrr}\n\\toprule\nBaseline & $\\Delta$ AUC & 95\\% CI & $p$ & $\\Delta$ F1 & $d_z$ \\\\\n\\midrule\n");
        for(Map<String,String> r:rows) if("ALL".equals(r.get("modality"))&&"ALL".equals(r.get("recipe")))
            b.append(detector(r.get("comparison").replace("_vs_pipeline",""))).append(" & ")
                    .append(r.get("auc_diff_pipeline_minus_baseline")).append(" & [").append(r.get("auc_diff_ci_low")).append(", ")
                    .append(r.get("auc_diff_ci_high")).append("] & ").append(r.get("paired_bootstrap_p")).append(" & ")
                    .append(r.get("f1_diff_pipeline_minus_baseline")).append(" & ").append(r.get("paired_cohens_dz")).append(" \\\\\n");
        b.append("\\bottomrule\n\\end{tabular}\n");
        Files.writeString(PAPER.resolve("tables/significance.tex"),b,StandardCharsets.UTF_8);
    }

    private static void writeAdversaryTable() throws IOException {
        List<Map<String,String>> rows=csv(RESULTS.resolve("phase10_adversary/evasion_curves.csv"));
        double maxBudget=rows.stream().mapToDouble(r->Double.parseDouble(r.get("budget"))).max().orElseThrow();
        String budget=String.format(Locale.ROOT,"%.6f",maxBudget);
        StringBuilder b=new StringBuilder("% Generated from results/phase10_adversary/evasion_curves.csv\n")
                .append("\\begin{tabular}{llrrr}\n\\toprule\nDetector & Attack & Budget & Detection & Preserved \\\\\n\\midrule\n");
        for(Map<String,String> r:rows) if(budget.equals(r.get("budget")))
            b.append(detector(r.get("detector"))).append(" & ").append(r.get("attack")).append(" & ")
                    .append(r.get("budget")).append(" & ").append(r.get("detection_rate")).append(" & ")
                    .append(r.get("mean_preserved_fraction")).append(" \\\\\n");
        b.append("\\bottomrule\n\\end{tabular}\n");
        Files.writeString(PAPER.resolve("tables/adversary_80pct.tex"),b,StandardCharsets.UTF_8);
    }

    private static void writeMetricMacros() throws IOException {
        List<Map<String,String>> rows=csv(RESULTS.resolve("phase11_eval/main_table.csv"));
        Map<String,String> full=rows.stream().filter(r->r.get("detector").startsWith("pipeline_l3_mean_")&&
                "ALL".equals(r.get("modality"))&&"ALL".equals(r.get("recipe"))).findFirst().orElseThrow();
        StringBuilder b=new StringBuilder("% Generated from results/phase11_eval/main_table.csv. Do not edit.\n")
                .append("\\newcommand{\\SGPairs}{").append(full.get("pairs")).append("}\n")
                .append("\\newcommand{\\SGPositives}{").append(full.get("positives")).append("}\n")
                .append("\\newcommand{\\SGNegatives}{").append(full.get("negatives")).append("}\n")
                .append("\\newcommand{\\SGAUC}{").append(full.get("auc")).append("}\n")
                .append("\\newcommand{\\SGAUCLow}{").append(full.get("auc_ci_low")).append("}\n")
                .append("\\newcommand{\\SGAUCHigh}{").append(full.get("auc_ci_high")).append("}\n")
                .append("\\newcommand{\\SGPrecision}{").append(full.get("precision")).append("}\n")
                .append("\\newcommand{\\SGRecall}{").append(full.get("recall")).append("}\n")
                .append("\\newcommand{\\SGFone}{").append(full.get("f1")).append("}\n")
                .append("\\newcommand{\\SGFoneLow}{").append(full.get("f1_ci_low")).append("}\n")
                .append("\\newcommand{\\SGFoneHigh}{").append(full.get("f1_ci_high")).append("}\n")
                .append("\\newcommand{\\SGThreshold}{").append(full.get("threshold")).append("}\n")
                .append("\\newcommand{\\SGBootstrapReplicates}{").append(full.get("bootstrap_reps")).append("}\n");
        String stats=Files.readString(RESULTS.resolve("phase01_corpus/stats.json"),StandardCharsets.UTF_8);
        String code=section(stats,"code"),text=section(stats,"text");
        String attack=Files.readString(RESULTS.resolve("phase10_adversary/run_metadata.json"),StandardCharsets.UTF_8);
        List<Map<String,String>> sensitivity=csv(RESULTS.resolve("phase11_eval/sensitivity.csv"));
        List<Map<String,String>> evasion=csv(RESULTS.resolve("phase10_adversary/evasion_curves.csv"));
        double maxBudget=evasion.stream().mapToDouble(r->Double.parseDouble(r.get("budget"))).max().orElseThrow();
        b.append("\\newcommand{\\SGCodeDocuments}{").append(number(code,"documents")).append("}\n")
                .append("\\newcommand{\\SGTextDocuments}{").append(number(text,"documents")).append("}\n")
                .append("\\newcommand{\\SGCodePositiveSources}{").append(number(code,"positive_sources")).append("}\n")
                .append("\\newcommand{\\SGTextPositiveSources}{").append(number(text,"positive_sources")).append("}\n")
                .append("\\newcommand{\\SGTextNegativeQueries}{").append(number(text,"negative_queries")).append("}\n")
                .append("\\newcommand{\\SGNegativeSpanBound}{").append(number(stats,"negative_max_common_contiguous_tokens_bound")).append("}\n")
                .append("\\newcommand{\\SGSeedCount}{").append(full.get("seed_list").split(";").length).append("}\n")
                .append("\\newcommand{\\SGSensitivityPairs}{").append(sensitivity.get(0).get("pairs")).append("}\n")
                .append("\\newcommand{\\SGSensitivityNegatives}{").append(sensitivity.get(0).get("negatives")).append("}\n")
                .append("\\newcommand{\\SGAdversaryPositiveCount}{").append(number(attack,"positive_pairs")).append("}\n")
                .append("\\newcommand{\\SGAdversaryNegativeCount}{").append(number(attack,"negative_pairs")).append("}\n")
                .append("\\newcommand{\\SGAdversaryQueries}{").append(number(attack,"adaptive_queries_per_detector_pair")).append("}\n")
                .append("\\newcommand{\\SGPreservationFloor}{").append(Math.round(Double.parseDouble(number(attack,"preservation_floor"))*100)).append("\\%}\n")
                .append("\\newcommand{\\SGAdversaryMaxBudget}{").append(Math.round(maxBudget*100)).append("\\%}\n");
        Files.writeString(PAPER.resolve("generated_metrics.tex"),b,StandardCharsets.UTF_8);
    }

    private static String section(String json,String key) {
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\\""+key+"\\\"\\s*:\\s*\\{([^}]*)}").matcher(json);
        if(!m.find()) throw new IllegalArgumentException("missing JSON object "+key); return m.group(1);
    }
    private static String number(String json,String key) {
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("\\\""+key+"\\\"\\s*:\\s*([0-9.]+)").matcher(json);
        if(!m.find()) throw new IllegalArgumentException("missing JSON number "+key); return m.group(1);
    }

    private static void copyFigures() throws IOException {
        String[][] figures={
                {"phase02_baselines/roc_baselines.png","baseline_roc.png"},
                {"phase03_hashing/collision_vs_bound.png","hash_collisions.png"},
                {"phase04_l1/recall_vs_candidates.png","l1_candidates.png"},
                {"phase05_chunking/stability_vs_baselines.png","chunk_stability.png"},
                {"phase06_matching/greedy_vs_optimal_gap.png","matching_gap.png"},
                {"phase07_dp/memory_vs_length.png","lcs_memory.png"},
                {"phase07_dp/roc_pipeline.png","phase07_roc.png"},
                {"phase09_realtime/latency_breakdown.png","latency_breakdown.png"},
                {"phase10_adversary/evasion_curves.png","adversary_evasion.png"},
                {"phase11_eval/sensitivity_k.png","sensitivity_k.png"},
                {"phase11_eval/sensitivity_w.png","sensitivity_w.png"},
                {"phase11_eval/sensitivity_tau1.png","sensitivity_tau1.png"},
                {"phase11_eval/sensitivity_tau2.png","sensitivity_tau2.png"},
                {"phase11_eval/sensitivity_chunk_size.png","sensitivity_chunk_size.png"}
        };
        for(String[] f:figures) Files.copy(RESULTS.resolve(f[0]),PAPER.resolve("figures").resolve(f[1]),StandardCopyOption.REPLACE_EXISTING);
    }

    private static String detector(String key) {
        if(key.startsWith("pipeline_l3_mean_")) return "ShuffleGuard";
        return switch(key) {
            case "plain_lcs" -> "Plain LCS";
            case "moss_winnowing" -> "MOSS-style";
            case "greedy_string_tiling" -> "GST";
            case "rk_kgram_set" -> "Naive RK";
            case "pipeline_l3" -> "ShuffleGuard";
            default -> key.replace('_',' ');
        };
    }

    private static List<Map<String,String>> csv(Path path) throws IOException {
        List<String> lines=Files.readAllLines(path,StandardCharsets.UTF_8);
        List<String> header=parse(lines.get(0)); List<Map<String,String>> rows=new ArrayList<>();
        for(int i=1;i<lines.size();i++) { if(lines.get(i).isBlank()) continue; List<String> cells=parse(lines.get(i));
            Map<String,String> row=new HashMap<>(); for(int j=0;j<header.size();j++) row.put(header.get(j),cells.get(j)); rows.add(row); }
        return rows;
    }

    private static List<String> parse(String line) {
        List<String> cells=new ArrayList<>(); StringBuilder cell=new StringBuilder(); boolean quoted=false;
        for(int i=0;i<line.length();i++){char c=line.charAt(i);if(c=='"'){if(quoted&&i+1<line.length()&&line.charAt(i+1)=='"'){cell.append('"');i++;}else quoted=!quoted;}
            else if(c==','&&!quoted){cells.add(cell.toString());cell.setLength(0);}else cell.append(c);}
        cells.add(cell.toString());return cells;
    }
}
