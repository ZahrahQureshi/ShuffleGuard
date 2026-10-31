# Phase 4 verification

Property test: 5,000 random pairs with a planted run of at least `w+k-1` tokens were tested; see `WinnowerTest`. No counterexample was found.

Settings were selected using only index documents, minimizing off-diagonal candidate fraction across both index databases. Held-out benchmark pairs were used only after parameter selection to measure recall and candidate fraction. The index contains each positive source plus the index-side documents from negative pairs; each copy/query remains a query. The recorded benchmark evaluation used `top_c` equal to the database size. However, the current `chosen_params.json` records deployment caps of 12 code documents and 2 text documents; those caps can truncate a qualifying source and are not covered by the recall figures below. The saved output is inconsistent about the chosen cap, so the reported recall is for the untruncated evaluation configuration.

| Modality | k | w | tau1 | DB documents | Positive recall | Mean candidate fraction | Eligible long-run positives | Eligible retained |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| code | 10 | 8 | 1 | 12 | 0.884000 | 0.332099 | 1679 | 1679 |
| text | 10 | 8 | 1 | 2 | 0.500000 | 0.249875 | 999 | 999 |

Among 2678 benchmark positives containing a normalized shared run at least `w+k-1` tokens long, the true source was retained for 2678; counterexamples: 0. Other positives may have been altered so no run meets the guarantee threshold. Full parameter sweep results are in `sweep.csv`. The guarantee applies before top-C truncation; setting C to the full database preserves it for the selected configuration. `index_estimated_bytes` approximates the key/posting payload and UTF-8 document IDs; it excludes JVM map/list object overhead.
