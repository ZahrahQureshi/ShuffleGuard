# Phase 8: limits of an adversary bound

The detector's score and recall depend on candidate truncation, CDC boundaries,
fingerprint edges, and matching conflicts. Consequently no unconditional
lower bound expressed only using `w`, `k`, and maximum block size can say how
many tokens a black-box adversary must change to force the implemented score
below a threshold. In particular, a single edit can split a short boundary
case, while a long intact block may remain easy to match. The Phase 5
re-synchronization values are conditional empirical means, not worst-case
bounds.

## A narrow L1 statement

For `L = k+w-1` and a fixed copied run of N tokens, if every length-L window
must be destroyed by substitutions or deletions, at least `floor(N/L)` token
positions must be altered/deleted: partition the run into `floor(N/L)`
disjoint length-L windows; each must contain an alteration. This is only a
necessary condition for eliminating the *guaranteed shared-run certificate*
from that fixed interval. It is not sufficient to evade L1 because other
shared runs/fingerprints can remain, and it says nothing about the ranked
top-C cap. For the selected L1 settings L=17.

An insertion inside the copied stream can break token adjacency without
changing an original token. The same disjoint-window argument implies at
least `floor(N/L)` inserted separators are needed to hit every disjoint
length-L interval, if insertion is the only operation and all original tokens
remain in order. Again, this removes only this certificate; it does not imply
the detector score falls.

## Score-specific conditional statement

If an idealized detector initially credits all `n` source tokens, and an
adversary removes or makes unmatchable `r` of those tokens while all remaining
tokens retain their exact matching blocks, the resulting L3 score is
`(n-r)/n`. It falls strictly below threshold `theta` only when
`r > (1-theta)n`. This is arithmetic conditional on that idealized alignment,
not a guarantee for ShuffleGuard: one changed token can alter block matching,
and L3 credits only selected block pairs.

## Executable counterexamples and Phase 10 obligation

The L1 certificate statement has a small test showing that inserting one
separator into a run of exactly L tokens removes the exact shared L-token run;
the test does not claim that all detector fingerprints vanish. A top-C test
shows a qualifying source can be discarded by rank. These are counterexamples
to an unconditional evasion-resistance claim. Phase 10 must measure adaptive
black-box evasion under the stated token-change/addition budget before any
empirical robustness claim is made. No lower-bound claim is made for that
experiment here.
