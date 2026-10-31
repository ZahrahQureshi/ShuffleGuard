# Phase 11 error analysis

All cases use the held-out Phase 1 split and the mean ShuffleGuard score across seeds 3141;3142;3143;3144;3145 at the fixed threshold 0.5. `error_cases.csv` contains up to 30 lowest-scoring false negatives and up to 30 highest-scoring false positives; it contains all of a class when fewer than 30 exist.

The mean-score ensemble detects 2062/4000 positives (recall 0.515500), leaving 1938 false negatives. It has 0 false positives among 26 negatives. This is distinct from the table's mean of per-seed recall (0.500500).

## False-negative categories

| Category | Count |
|---|---:|
| combined edits (easy) | 455 |
| combined edits (hard) | 604 |
| combined edits (medium) | 502 |
| identifier normalization | 334 |
| order-free recall / block permutation | 43 |

Recipe counts: `{EASY=455, HARD=604, MEDIUM=502, RENAME_ONLY=334, SHUFFLE_ONLY=43}`. Categories are based on the injected recipe and are diagnostic labels, not manual semantic judgments.

## False-positive categories

No false positives occurred at the fixed threshold in this benchmark; there are no case rows to categorize.

This corpus has 26 negatives (one text query), so false-positive categories are limited. A nonzero score does not establish copied content; the saved negative audit bounds contiguous shared spans at eight tokens.
