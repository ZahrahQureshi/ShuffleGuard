# Phase 1 dataset card

Generated from the checked-in Java source tree and project documentation as an offline fallback. PAN and public-domain corpus availability was checked; this run uses local material to keep generation reproducible without downloading or redistributing external corpora.

Generator git hash: `d7136c6708c610f72c15ec1c72b097e2aa07f916`. Seeds come from `configs/seeds.properties`; the run timestamp is in `run_metadata.json`.

| Modality | Documents | Index | Positive sources | Negative queries | Positive pairs | Negative pairs | Token lengths (min / median / max) |
|---|---:|---:|---:|---:|---:|---:|---|
| code | 16 | 9 | 3 | 4 | 2000 | 25 | 21 / 257 / 4460 |
| text | 3 | 1 | 1 | 1 | 2000 | 1 | 348 / 349 / 391 |

PAN corpus listings and Project Gutenberg were checked, but direct download failed because DNS/network access was unavailable in this run. The explicit offline fallback was therefore used: checked-in Java sources for code and checked-in project documentation for text. PAN's listed multi-gigabyte collection was not downloaded. These small collections are a generator smoke benchmark, not representative corpora.

Recipes and fixed presets (shuffle / rename / junk / delete / edit fractions): shuffle-only (yes / 0 / 0 / 0 / 0), rename-only (no / 1 / 0 / 0 / 0), junk-only (no / 0 / 0.20 / 0 / 0), easy (yes / 0 / 0 / 0.05 / 0.05), medium (yes / 0.50 / 0.15 / 0.05 / 0.05), hard (yes / 1 / 0.25 / 0.10 / 0.10). Per-pair settings are also recorded in the manifest. Source documents receive fixed-seed transformations. Negative rows are unique document pairs from disjoint index/query partitions, filtered to common contiguous spans of at most 8 tokens. The repository files' redistribution license status was not independently established; external texts were not bundled. Positive rows serialize the true source block permutation and a token-level alignment (source block index per copy token; -1 denotes inserted junk). Pair count reflects actual available negatives; the 2,000 target is not met for negatives because the offline corpus is too small.
