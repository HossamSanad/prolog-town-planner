# Changelog

The coursework is from Winter 2023. The entries below are from 2026.

## 2026

### Prolog logic agent (`LLAP.pl`, `kb.pl`)

- Comments explain the situation-calculus encoding and why iterative deepening is needed. The clauses are those of the 2023 submission.
- The README shows real output from SWI-Prolog 11.0.1.
- The three test queries of the 2023 report were re-run with the knowledge base printed in the report. The answers match the report, including the plan for `goal(S)`.
- The README notes that `kb.pl` in this repository differs from the knowledge base in the report (`materials(0)` and `build2(4,1,2)` instead of `materials(1)` and `build2(4,3,2)`).

### Java search agent (`search-agent/`)

- Re-implemented from the 2023 report. Class and method names follow the report. `docs/implementation-notes.md` lists the design decisions.
- `llap.Main`, a command-line runner with three example problems. It has `--help`, one-line error messages for a bad strategy, example number or problem string (exit status 2), a step-by-step table for `visualize`, and `ALL` to compare the eight strategies in one table.
- Parse errors name the section of the problem string that is wrong.
- Javadoc on the public classes and methods.
- JUnit 5 tests (`mvn test`): 21 for parsing, the action rules, the strategies, repeated states and the heuristics, and 9 for the command line.

### Repository

- README and this changelog.
- The search-agent report as Markdown (`docs/search-agent-report.md`), converted from the Word document with the wording unchanged.
