# Phase 9 verification

Each size uses seeded synthetic 48-token documents from a fixed vocabulary and an exact planted query. The source was found in every timed query. Percentiles are computed from 30 sorted raw nanosecond samples and converted to milliseconds in `latency_by_db_size.csv`. The all-pairs comparator scans every indexed document with one-row plain LCS and reports one full-scan time per size. This synthetic query returned one candidate, so the latency results do not estimate broad real-world candidate fanout.

Hardware: Windows 11 amd64, Java 17.0.20.1, 18 available processors, 3968 MiB maximum JVM heap. Physical RAM was not available from the environment report.

| DB documents | Build ms | Total p95 ms | L1 p95 ms | L2+L3 p95 ms | All-pairs plain LCS scan ms | SQLite bytes |
|---:|---:|---:|---:|---:|---:|---:|
| 1000 | 1938 | 1.737500 | 0.658900 | 1.222200 | 28.759700 | 2007040 |
| 5000 | 7122 | 0.690800 | 0.274900 | 0.508200 | 67.071100 | 8679424 |
| 20000 | 31407 | 0.900300 | 0.560400 | 0.458900 | 140.107500 | 34775040 |
| 100000 | 684798 | 0.167600 | 0.078600 | 0.096300 | 839.199600 | 175681536 |

Total p95 is below one second at every completed size. The largest completed size was 100,000 documents. Values in this table match `latency_by_db_size.csv` exactly. The 100,000-document build took about 684.8 seconds; index-size measurements include the SQLite database, WAL, and shared-memory files while the index was open.
