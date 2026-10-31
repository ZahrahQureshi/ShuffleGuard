# Problem Definition

## Document

A **document** `D` is a finite sequence of tokens

    D = (t_1, t_2, ..., t_n),  t_i ∈ Σ

where `Σ` is a finite alphabet of token strings produced by a deterministic
tokenizer `T : raw_text → Σ*`.  Two tokenizer modes are supported:

| Mode | Alphabet | Normalisation |
|------|----------|---------------|
| `TEXT` | whitespace-split words | lowercase, strip punctuation |
| `CODE` | identifiers, operators, literals | lowercase identifiers; `NUM`, `STR` for literals |

The **length** of a document is `|D| = n`.

## Block

A **block** is a maximal contiguous sub-sequence of `D` produced by
*content-defined chunking* (CDC):

    boundary at position i  ⟺  RK(t_{i-w+1}, ..., t_i) mod p = 0

where
- `RK(·)` is the Rabin-Karp rolling hash over a window of `w` tokens,
- `p` is the target block size (tunable; default `p = 32`).

A block `B_k` of document `D` is written `B_k = (docId, k, s, e, tokens)`,
where `s` and `e` are the start and end token indices (inclusive) in `D`.

Key property: CDC boundaries depend only on the local token content, not on
absolute positions.  Inserting junk or shuffling other blocks does **not** shift
boundaries inside an unchanged region.

## Copy Operation Set

Let `O` be an original document and `C` a suspected copy.  The adversary may
apply any finite composition of:

| Operation | Description |
|-----------|-------------|
| **Shuffle** | Reorder the blocks of `C` in any permutation. |
| **Rename** | Replace every occurrence of an identifier with a fresh one (one-to-one substitution, semantics-preserving). |
| **Junk insert** | Insert arbitrary new tokens at any position, including whole new blocks. |
| **Delete** | Remove any contiguous token sub-sequence. |
| **Small edit** | Locally replace tokens; bounded by Levenshtein distance ≤ κ per block (default κ = 3). |

## Similarity Score

The similarity score `S(A, B)` measures the fraction of document `A` that is
covered by content matched from document `B`:

    S(A, B) = (Σ_{k : B_k matched} |B_k|) / |A|

where the sum runs over all blocks of `A` that the L2 bipartite matcher
pairs with a block in `B`.

**`S` is asymmetric**: `S(A, B) ≠ S(B, A)` in general.  A large `S(A, B)`
means "most of `A` is covered by material from `B`" (i.e. `A` may be a copy of
`B`).  A large `S(B, A)` means the reverse.  Junk padding added to `B` inflates
`|B|` but does not add covered tokens in `A`, so `S(A, B)` is unaffected —
this is the *containment* property.

## Decision Threshold

Given threshold `θ ∈ (0, 1)` (default `θ = 0.5`), the detector declares:

    A is plagiarised from B  ⟺  S(A, B) ≥ θ

`θ` is a configurable parameter; higher values reduce false positives at the
cost of recall.
