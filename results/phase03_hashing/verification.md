# Phase 3 verification

- Rolling hashes were compared with direct recomputation on 10,000 seeded random windows; see `RandomizedRabinKarpTest`.
- Renamed code identifiers normalized to identical token sequences and k-gram hashes; see `RandomizedRabinKarpTest`.
- Single-hash measured rates at or below `k/p`: 27 / 27 settings.
- Double-hash measured rates at or below `(k/p)^2`: 27 / 27 settings.
- Double-hash collision rate no greater than the single-hash rate in every setting: true.

The experiment uses distinct synthetic k-grams, three prime moduli, three k values, three corpus sizes, and 256 seeded base draws per setting. The stated bounds are probabilities under uniform random bases; empirical rates are estimates across seeded draws.
