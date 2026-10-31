# Threat Model

## Scenario

An adversary holds a *copy* `C` of an original document `O` stored in the
ShuffleGuard index.  The adversary wants to submit `C'` (a transformed version
of `C`) such that the detector assigns `S(O, C') < θ`, thereby evading
detection, while retaining enough semantic content that `C'` is still a
meaningful copy.

## What the Adversary Can Do

The adversary may apply any composition of the copy operations defined in
`docs/problem.md`:

- Shuffle blocks in any order.
- Rename any identifiers (one-to-one, bijective substitution).
- Insert junk tokens or entire junk blocks anywhere.
- Delete any tokens up to the budget limit.
- Apply small local edits (Levenshtein ≤ κ per block).

## What the Adversary Observes

The adversary has **black-box access only**: it may submit a document and
receive the scalar score `S(O, C') ∈ [0, 1]`.  It cannot:

- Read the inverted index or stored fingerprints.
- Know which blocks matched or how they were weighted.
- Observe intermediate pipeline outputs (L1 candidates, L2 matches, L3 alignment).

This models a realistic submission API where the detector is a closed service.

## Budget

The adversary operates under a *token-change budget* `α ∈ (0, 1)`:

    |changed_tokens(C → C')| / |C|  ≤  α

where `changed_tokens` counts insertions, deletions, and substitutions
(i.e., the token-level edit distance, normalised by `|C|`).

Default budget: **α = 0.30** (the adversary may change up to 30 % of the
tokens in `C`).

**Content-preservation invariant**: at least `(1 − α)|C|` original tokens
from `C` must survive in `C'` (possibly reordered).  This prevents the
trivial evasion strategy of discarding all content.

## Adaptive Adversary (Hill-Climbing)

The implemented adversary (`shuffleguard.adversary.Adversary`) is an
adaptive black-box hill-climber:

1. Start with `C' = C`.
2. Propose a mutation (randomly chosen from the allowed operations).
3. Query the detector for `S(O, C')`.
4. Accept the mutation if the score decreases *and* the budget and
   content-preservation constraints are both satisfied.
5. Repeat until `S(O, C') < θ` (success) or the budget is exhausted.

This is a greedy local search, not an exhaustive attack.  It serves as a
realistic stress test of the detector, not a proof of security.

## Out of Scope

- White-box attacks (attacker sees index internals).
- Semantic paraphrasing (changing meaning while preserving surface form).
- Colluding multiple users to pool budget.
