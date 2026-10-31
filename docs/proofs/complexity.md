# Phase 8: complexity

Let `n` be query tokens, `d` indexed documents, `P` total fingerprint postings
(one posting per distinct fingerprint per document), `R` postings visited by
the query, `M` documents receiving a nonzero shared count, `C` candidates
actually sent to L2/L3, `bA,bB` block counts, and `E` retained L2 edges. Let
`f` be the maximum number of distinct fingerprints in one block and `Ndb`
the total indexed token count. Treat k, w, token hashing, and configured block
limits as constants for the linear claims.

| Stage | Time | Extra space | Notes |
|---|---:|---:|---|
| Normalize/tokenize | O(n) | O(n) | Excludes raw input byte length |
| L1 query fingerprinting | O(n) | O(n) | Rolling hashes + monotone-deque winnowing |
| Inverted-index query | O(R + M log M) | O(M + n) | R can be P in the worst case; then top-C truncation |
| L1 full scan fallback | O(d*n) for equal-length docs; more generally O(sum lengths) | O(n) per comparison | This is the unindexed document-level baseline cost |
| Index construction | O(Ndb + P) | O(P + d) | Fingerprints are stored as counted postings |
| CDC + block fingerprints, one doc | O(n) | O(n + b*f) | Bounded block sizes are parameters; sets stored per block |
| L2 dense edge construction | O(bA*bB*f) | O(E + bA*f + bB*f) | Each left fingerprint set is scanned for each right block |
| Greedy weighted matching | O(E log E) | O(E + bA + bB) | Current production matcher |
| Hopcroft–Karp | O(E*sqrt(V)) | O(E + V) | V=bA+bB; thresholded unweighted graph |
| Hungarian max-weight | O(V^3) | O(V^2 + E) | Implementation pads to `max(bA,bB)` and allocates a dense matrix |
| L3 Hirschberg on matched blocks | O(sum_i n_i*m_i) | O(max_i min(n_i,m_i) + output) | Output alignment is retained by the implementation |
| L3 full-table reference | O(sum_i n_i*m_i) | O(max_i n_i*m_i) | Reference only |
| Smith–Waterman regions | O(sum_i n_i*m_i) | O(max_i n_i*m_i) | Full score and trace matrices in current code |

Here `V=bA+bB` is used as a simple vertex-count bound; HK's usual
`O(E sqrt(V))` and Hungarian's cubic bound are conservative in the padded
dimensions. The matching+L3 cost for one candidate is the sum of the relevant
L2 and L3 rows. An indexed query is approximately
`O(n + R + M log M + C * (chunking + L2 + L3))`; a scan must evaluate all d
documents. No worst-case sublinear query guarantee follows because common
fingerprints can make R large. top-C bounds expensive follow-up work but may
reduce recall.

The reported Phase 7 memory experiment measures DP payload, not JVM RSS or
array headers, and Hirschberg output alignment is excluded; see
`results/phase07_dp/space_time.csv`.
