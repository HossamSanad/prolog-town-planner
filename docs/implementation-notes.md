# Search agent: implementation notes

Design decisions of the Java search agent in `search-agent/`, the 2026 re-implementation that follows the [2023 report](search-agent-report.md). The report names the classes, the main methods, the actions, the strategies, the budget, the storage limit and the goal. The points below fill in the rest, each with the simplest design that fits the report's wording.

- **Input grammar.** Sections are separated by `;` and values by `,`, in the order the report lists them.
- **Output format.** `plan;monetaryCost;nodesExpanded`, with the actions of the plan separated by `,`. Failure gives `NOSOLUTION`, as in the report.
- **Strategy names.** The report uses BFS, DFS, UCS, ID, GR1, GR2, AS1, AS2. The code takes `BF`, `DF`, `ID`, `UC`, `GR1`, `GR2`, `AS1`, `AS2` and also `BFS`, `DFS`, `UCS`.
- **`visualize` parameter.** Prints a table with the state after each step of the plan.
- **Resource use.** Requests and `WAIT` use 1 food, 1 materials and 1 energy. A build uses the amounts in the input.
- **Money.** An action costs the resources it uses at their unit prices, plus the building price for builds. An action that would take total spending above 100,000 is not allowed.
- **Preconditions.** An action needs enough of every resource. A request is not allowed while another delivery is pending. `WAIT` is only allowed while a delivery is pending.
- **Deliveries.** A request with delay *d* arrives at the end of the *d*-th following action (`WAIT` or a build). A delay of 0 arrives at once. Units above the storage limit of 50 are discarded.
- **Goal.** Prosperity of 100 or more. The goal test is done when a node is taken off the queue.
- **Repeated states.** Two states are equal when all fields are equal, including money spent.
- **Nodes expanded.** Counts every node taken off the queue and not skipped as a repeat, including the goal node. For `ID` it is the sum over all depth limits.
- **Iterative deepening.** The loop over depth limits stops with `NOSOLUTION` when a pass reaches no node at the depth limit that still has children. Within one pass a state is expanded again if it is reached at a smaller depth.
- **Queue for UC, greedy and A\*.** A priority queue with ties broken by insertion order. It gives the same order as sorting the whole queue after each insertion, which is what the report describes, and is faster.
- **Operator order.** `REQUESTFOOD`, `REQUESTMATERIALS`, `REQUESTENERGY`, `WAIT`, `BUILD1`, `BUILD2`. This decides which plan DF and tie-breaks return.
- **Heuristic formulas.** See the Heuristics section of the [README](../README.md#heuristics). They use the ingredients and the admissibility argument of the report.
- **Class layout.** The code is in the `llap` package. `Main` adds the command line with `--help`, error messages and the `ALL` table, and there are JUnit tests. `Node`, `State`, `Action`, `Problem`, `LLAP`, `LLAPSearch`, `solve`, `GeneratePlan`, `parseInitialState`, `generateOperators`, `applyAction`, `generalSearch`, `expand`, `depthLimitedSearch`, `heuristicone`, `heuristictwo` and `expandedStates` are names from the report, as are the parameter lists `applyAction(State oldState, Action A)` and `generalSearch(Problem problem, String queueingFunction)`.
- **Performance figures.** All numbers in the README are measured with this implementation.
