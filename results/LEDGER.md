# ShuffleGuard — Results Ledger

One section per phase.  Every number referenced in a write-up must trace to a
file listed here.  Do not invent figures.

---

## Phase 00 — Formalization & Repo Setup

**Date**: 2026-10-31
**Commit**: *(updated after `git commit`)*

### Saved files

| File | Description |
|------|-------------|
| `results/phase00_setup/env_report.json` | JVM version, OS, CPU cores, max heap, network reachability |
| `docs/problem.md` | Formal definitions: document, block, copy ops, S(A,B), threshold |
| `docs/threat_model.md` | Adversary model: capabilities, black-box observability, budget α |
| `docs/claims.md` | Three falsifiable paper claims with named experiments |
| `configs/seeds.properties` | Fixed random seeds for all experiments |

### One-line findings

- Maven Wrapper (mvnw.cmd) downloads Maven 3.9.6 on first run — no manual install needed.
- All three claims are falsifiable: each references a named experiment class and a results directory.
- S(A,B) is explicitly asymmetric (containment-based); S(A,B) ≠ S(B,A) documented in problem.md.
- Network access: see `env_report.json` → `network_access` field.
- Java version: see `env_report.json` → `java_version` field.

---

*(Future phases append below this line)*
