# Boundary re-synchronization

## Hash-window predicate

For a fixed token encoder and seed, the rolling hash of an m-token window is a
function only of those m tokens. After a single insertion, any window wholly
inside the unchanged suffix is token-identical to the corresponding original
window once m suffix tokens have passed. After a deletion, the same statement
holds for windows wholly after the deleted range. Therefore the predicate
`h mod q == 0` has the same value at corresponding positions after at most m
tokens.

The empirical property test uses minimum block size 1 and no finite forced
maximum. Those settings make each cut decision equal to the hash predicate;
the test checks 500 seeded insertion cases and 500 deletion cases. A pass means
the sequence of cut decisions is aligned on the suffix after m tokens.

This does not bound the distance to the next actual cut. If no window hash is
divisible by q for a while, both aligned streams contain no cut during that
interval. A finite maximum block size or minimum-size suppression can also
delay actual boundary alignment. Thus a universal “within m tokens” claim for
the next physical block boundary would be false for sparse hash triggers.

## Measured block re-sync

In the seeded Phase 5 corpus sweep, an insertion or deletion was considered
re-synchronized at the first non-terminal boundary whose token position
matched after adjusting for the edit length. Among trials with such a boundary,
selected CDC averaged 1.461 blocks from insertion to re-sync for code (76 of 92
trials) and 1.400 for text (5 of 8); deletion averaged 1.500 (78 of 92) and
1.333 blocks (3 of 8), respectively. Other trials had no matching
non-terminal boundary before EOF. These conditional means are not worst-case
bounds. The corpus, trial selection, and full sweep are recorded in
`results/phase05_chunking/verification.md` and `stability.csv`.
