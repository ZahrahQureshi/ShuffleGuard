# Phase 8: conditional recall theorem

## Notation and scope

Let `N(A)` and `N(B)` be the token sequences after the same deterministic
normalization. L1 uses `k1=10`, `w1=8`, and `tau1=1`, so its shared-run
threshold is `L1 = k1+w1-1 = 17`. L2 currently builds block fingerprints
with `k2=5`, `w2=4`, and keeps edges with containment at least `tau2=0.10`.
The production L2 matcher in Phase 7 is greedy. L3 computes exact token LCS
only on selected block pairs and divides the total by the source length.

## Lemma 1: shared-run survival through untruncated L1

If `N(A)` and `N(B)` contain the same contiguous token run of length at least
17, and both use the same deterministic hash parameters and tie rule, then
their winnowing fingerprint multisets share at least one fingerprint. The
index query therefore gives the indexed document at least one shared count;
with `tau1=1`, it passes the count threshold before top-C truncation.

**Proof.** The run contains at least eight consecutive identical 10-grams.
The window consisting of those eight hashes is identical in both streams.
Its rightmost minimum has the same hash value and is emitted (or was already
emitted) by the unchanged winnowing rule. The shared count is positive.

**Assumptions and weakest step.** Tokens in the run must be identical after
normalization, hash parameters must match, and the index must contain the
source document. This proves survival of the threshold, not top-C ranking.
Passing the L1 count threshold is separate from top-C ranking. The selected
parameters actually set `top_c=12` (code) and `top_c=2` (text), so the source
can be discarded if enough documents rank ahead of it. The Phase 4 evaluation
used C equal to database size, while the saved selected parameter file has
smaller values; that evaluation does not establish recall under those caps.

## Lemma 2: a shared complete block creates an L2 edge

Suppose a source block and a query block contain the same normalized token
sequence of length at least eight. Their L2 fingerprints intersect, so the
graph contains an edge with weight 1; it passes `tau2=0.10`.

**Proof.** Apply the same shared-run argument with `k2=5`, `w2=4`. The
fingerprint sets are equal and nonempty. The graph weight is
`|F(a) intersect F(b)| / |F(a)| = 1`.

This lemma establishes an edge, not that a matching selects it. For example,
greedy matching may prefer a higher-weight conflicting edge. A CDC edit can
also split a source run across blocks; Phase 5 reports empirical re-sync, not
a worst-case block identity theorem. Therefore the end-to-end result below
requires an intact complete block and selected edge.

## Theorem: conditional exact credit in L3

Assume (i) L1 returns the source candidate, (ii) the source and copy contain
an identical complete block of at least eight normalized tokens, (iii) the
L2 graph is built with the settings above, and (iv) the chosen matching
contains the corresponding edge. Then L3 gives that block pair positive exact
credit. If the entire matched blocks are identical, L3 credits every token in
the source block. The normalized score is that exact credit divided by the
source document's token count.

**Proof.** Lemma 2 supplies the edge. By assumption it is selected. L3 runs
Hirschberg LCS on that pair; an identical block has LCS equal to its length.
The scorer sums this length and divides by total source tokens.

This is the strongest defensible end-to-end statement. There is no unconditional
recall theorem for arbitrary copying: top-C can prune L1 candidates, CDC does
not promise unchanged block boundaries under every edit, and matching can
choose a different edge. Exact hashes are not needed to avoid missed equal
tokens (equal inputs hash equally); a collision may add a spurious edge.

## Skeptical review / counterexamples

| Statement | Status | Weakest assumption or counterexample |
|---|---|---|
| Shared 17-token run implies shared L1 fingerprint | Proven under identical normalized tokens and deterministic settings; 5,000 seeded cases pass | A normalizer mismatch or inconsistent parameters voids the premise |
| Shared 17-token run passes the L1 threshold | Proven before ranking | Top-C is a separate subsequent stage |
| Shared 17-token run survives top-C | False without ranking assumption | `top_c` is 12/2 in saved settings; a source ranked lower is dropped |
| Identical complete 8-token block creates L2 edge | Proven for implemented fingerprint sets and `tau2<=1`; executable check included | Requires same L2 parameters and a nonempty fingerprint set |
| Any positive L2 edge is selected | False | A conflicting higher-weight edge can occupy one endpoint |
| Every copied run yields positive L3 score | Not proven | Chunk boundaries or matching may prevent the exact pair from being selected |
| L3 score is exact credit on selected pairs | Proven by code definition | It is not a global longest subsequence across unmatched blocks |
| Hash collision probability is bounded by k/p | Proven under the Phase 3 assumptions | The same exact token dictionary must be used for indexed documents and queries, vocabulary size must be below the modulus, and base selection is modeled as uniform over nonzero field elements |

The executable checks are summarized in
`results/phase08_theory/proof_checks.json`; deterministic property tests live
in `src/test/java/shuffleguard/theory/Phase08TheoryTest.java`.
