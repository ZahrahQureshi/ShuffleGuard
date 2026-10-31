# Randomized polynomial rolling hash

Let a normalized token sequence be encoded injectively as field symbols
`x_i in F_p`, where `p` is prime. For a k-gram `x_0,...,x_(k-1)`, use

`H_b(x) = x_0 b^(k-1) + x_1 b^(k-2) + ... + x_(k-2)b + x_(k-1) (mod p)`.

The base `b` is sampled uniformly from `F_p \ {0}` using the experiment seed.
For two distinct k-grams `x` and `y`, injective symbol encoding means their
coefficient vectors differ. Thus `H_b(x)=H_b(y)` exactly when the nonzero
polynomial

`Q(b) = H_b(x) - H_b(y)`

is zero in `F_p`. Its degree is at most `k-1`. A nonzero degree-d polynomial
over a field has at most d roots, so for `k <= p`:

`Pr[H_b(x)=H_b(y)] <= (k-1)/(p-1) <= k/p`.

The final inequality follows from `p(k-1) <= k(p-1)`, which is equivalent to
`k <= p`. The bound is per pair of distinct k-grams. It is not a guarantee that
every finite observed sample will stay below the probability bound.

For two independently sampled bases `b_1` and `b_2` modulo the same prime, a
double-hash collision requires both single-hash collisions. Under independent
base choices the probability is at most `((k-1)/(p-1))^2`, and therefore at
most `(k/p)^2`.

## Rolling update

For a window hash `h` of length k, outgoing symbol `a`, incoming symbol `z`,
and `r=b^(k-1) mod p`, the next window is

`h' = ((h - a*r) mod p)*b + z (mod p)`.

The implementation caches `r` for each k. After its first computation, each
slide uses constant work. Hashing the initial window costs O(k); hashing all
windows of a sequence costs O(n+k), conventionally O(n) for k <= n.

The proof assumes an injective token-to-field-symbol encoding. The hashing
experiment uses `TokenEncoder.encodeTogether`, which assigns such symbols per
comparison vocabulary. Production `Winnower` and `ContentDefinedChunker`
now use a `TokenEncoder` dictionary that assigns each distinct token its own ID
in `[1,p-1]`. For an index/query comparison, the same Winnower instance must
encode both sides; its dictionary is retained as tokens are added. The bound
applies while the vocabulary has fewer than p tokens. Phase 9 persists each
encoder dictionary with the SQLite index and restores those IDs before loading
postings and cached block fingerprints after restart.

## Experimental check

`Phase03Hashing` samples distinct synthetic k-grams over an injectively encoded
128-symbol alphabet. For each k, modulus, and corpus size, it averages the
colliding-pair fraction across seeded base draws and compares the observed
single and double rates with `k/p` and `(k/p)^2`. These empirical rates are
diagnostics, not proofs; the probability bound assumes distinct coefficient
vectors and uniform independent bases. The symbol encoder enforces unique
field symbols for the comparison vocabulary, and the tests compare rolling
updates with direct recomputation on random windows.
