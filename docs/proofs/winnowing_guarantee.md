# Winnowing shared-run guarantee

Let a normalized token document produce a stream of k-gram hashes. Winnowing
examines every consecutive window of w hashes, chooses the minimum hash in
that window, and emits the selected fingerprint when its selected position
differs from the previous window. Ties choose the **rightmost minimum**: while
maintaining the monotone deque, the implementation removes trailing hashes
that are greater than or equal to the new hash.

Suppose documents A and B contain the same normalized token run of length at
least `w + k - 1`. That run contains at least w consecutive k-grams. Since the
run is token-identical, these w k-grams have identical hash values in A and B.
Consider the window consisting of those w k-grams. Both runs therefore have
the same minimum hash and, with the deterministic rightmost-minimum rule, the
same selected position within the run. Winnowing emits the same fingerprint
for both documents (or has already emitted it for that selected position).

Thus the fingerprint sets intersect. With candidate threshold `tau1 <= 1`,
the shared fingerprint gives the true document at least one shared count, so
it passes the L1 count threshold. Top-C ranking happens afterward and is a
separate operation. The chosen Phase 4 configuration uses `tau1 = 1`. A hash collision can cause
additional fingerprints or documents to match, creating extra candidates;
it cannot invalidate the shared-run argument because the full window inside
the shared run has identical hash values in both documents.

The guarantee applies before top-C truncation. A top-C cap smaller than the
database could discard the true document by rank, even when it has a shared
fingerprint. `results/phase04_l1/verification.md` describes an evaluation
with C set to the database size, but the saved selected settings in
`results/phase04_l1/chosen_params.json` now specify C=12 for code and C=2 for
text. Thus the guarantee does not extend to the currently saved capped query
configuration. It is conditional on a shared normalized run of the stated
length and does not promise recall when edits leave no such run.

## Greedy choice and tie behavior

The minimum selection is greedy: each window emits its lowest hash without
looking at later windows. A monotone deque computes these minima in linear time.
For equal hashes, removing the earlier deque entry on `>=` retains the rightmost
minimum. The selected position is emitted only when it changes from the prior
window, avoiding redundant repeats of the same selected k-gram.
