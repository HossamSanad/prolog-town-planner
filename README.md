# Town Planner Agent

Two approaches to the same planning problem: an agent has to gather food, materials and energy and construct buildings for a town.
Team projects for the Artificial Intelligence course at the German University in Cairo, Winter 2023.

| Part | What it is | Status |
| --- | --- | --- |
| Logic agent, Prolog (`LLAP.pl`, `kb.pl`) | Situation calculus with iterative deepening | Original 2023 submission. Comments added in 2026. |
| Search agent, Java (`search-agent/`) | Eight search strategies over the same town problem | Re-implemented in 2026 from the original report. The original agent passed the course tests in 2023. |

See [CHANGELOG.md](CHANGELOG.md) for what was added in 2026.

The eight search strategies of the Java agent on one example problem (details under [Comparison](#comparison)):

```
$ java -cp target/classes llap.Main ALL 1
Problem: 30;8,8,8;20,30,40;10,1;10,1;10,2;300,3,3,3,25;500,5,4,4,40;
Strategy     Cost  Steps   Expanded  Time(ms)  Note
--------     ----  -----   --------  --------  ----
BF           2390      9        257       0.5
DF          99860   1092       8229       4.0
ID           2390      9       1088       0.8
UC           2340     10       1179       2.1  lowest cost
GR1          2390      9        209       0.6
GR2          2390      9        209       0.5
AS1          2340     10        978       0.7  lowest cost
AS2          2340     10        301       0.3  lowest cost
Times are from a single run and are only a rough guide.
```

## Architecture

![Two solvers: the Java search agent with GeneralSearch, the action model and two admissible heuristics, and the Prolog logic agent with kb.pl, LLAP.pl and goal/1](docs/architecture.drawio.svg)

## Logic agent in Prolog (course project 2)

`LLAP.pl` describes the problem in situation calculus.
A situation is `s0` or `result(Action, Situation)`.
The actions are `reqf`, `reqm`, `reqe` (request one unit of food, materials or energy) and `b1`, `b2` (construct building 1 or 2).
Each action has one successor-state clause of `req/6`.
A build is only possible if no resource goes below zero.
`goal(S)` holds when both buildings have been built exactly once in `S`.
This version has no money, prosperity or delivery delay. Those belong to the Java part.

`goal/1` uses iterative deepening built on `call_with_depth_limit/3`.
It is needed because `req/6` recurses before it checks anything, so a plain depth-first search with `S` unbound does not return.

`kb.pl` holds the resources in `s0` and what each building consumes. Report: [docs/logic-agent-report.pdf](docs/logic-agent-report.pdf).

### How to run

Needs [SWI-Prolog](https://www.swi-prolog.org/) (`brew install swi-prolog` on macOS).

```
$ swipl LLAP.pl
?- goal(S).
```

Loading prints a singleton-variable warning for line 47. It is harmless and was left as in the submission.
To load from inside the toplevel, write `['LLAP'].` with quotes. `[LLAP].` does not work, because Prolog reads `LLAP` as a variable.
After the first answer press Enter. Pressing `;` starts the search for a second plan at a larger depth, which takes a long time.
If the knowledge base has no solution, `goal(S)` with `S` unbound does not stop.

### Transcripts

Run in 2026 with SWI-Prolog 11.0.1 on an Apple M5 laptop. The output is copied as printed, without the load warning.

Find a plan with `kb.pl` as it is in this repository (`food(1). materials(0). energy(2). build1(1,2,1). build2(4,1,2).`):

```
$ swipl -g "consult('LLAP.pl')" -g "time(goal(S)), print(S), nl" -t halt
% 487,324,453 inferences, 10.473 CPU in 10.792 seconds (97% CPU, 46529293 Lips)
result(b1,result(reqf,result(reqm,result(reqm,result(reqe,result(b2,result(reqf,result(reqf,result(reqf,result(reqm,s0))))))))))
```

Read from the inside out: request 1 materials and 3 food, build 2, then request 1 energy, 2 materials and 1 food, build 1. Ten actions.

Check a given plan. These are queries 1 and 2 from the report:

```
$ swipl -g "consult('LLAP.pl')" \
    -g "(goal(result(b1, result(reqm, result(reqf, result(reqe, result(reqm, result(b2, result(reqm, result(reqf, result(reqf, result(reqf, result(reqm, s0)))))))))))) -> writeln(true) ; writeln(false))" \
    -g "(goal(result(b1, result(reqm, result(reqe, result(reqe, result(reqm, result(b2, result(reqm, result(reqf, result(reqf, result(reqf, result(reqm, s0)))))))))))) -> writeln(true) ; writeln(false))" \
    -g "(goal(result(b2, result(b1, s0))) -> writeln(true) ; writeln(false))" \
    -t halt
true
false
false
```

The first plan is valid. The second requests energy twice and no food before build 1, so build 1 has no food. The third tries to build with the starting resources only.

### Comparison with the report

The report's test cases use a different knowledge base from the `kb.pl` in this repository: `food(1). materials(1). energy(2). build1(1,2,1). build2(4,3,2).`
With that knowledge base in a scratch copy, the same `LLAP.pl` gives:

| Query | Report (2023) | Re-run (2026) |
| --- | --- | --- |
| 1: check the first plan above | true | true |
| 2: check the second plan above | false | false |
| 3: `time(goal(S))` | an 11-action plan, 136.766 s | the same 11-action plan, 53.6 s, 2,534,151,115 inferences |

The plan for query 3, identical in the report and the re-run:

```
result(b1,result(reqf,result(reqm,result(reqm,result(reqe,result(b2,result(reqf,result(reqf,result(reqf,result(reqm,result(reqm,s0)))))))))))
```

The search is uninformed and re-proves everything at each depth limit, which is why a ten-action plan already takes about ten seconds.

## Search agent in Java (course project 1)

Code: [search-agent/](search-agent/). Report: [docs/search-agent-report.md](docs/search-agent-report.md).

### Problem

A town has a prosperity level and stocks of food, materials and energy.
The agent has a budget of 100,000 and must bring prosperity to 100.
The town stores at most 50 units of each resource.
Every action uses up resources, and resources cost money.
More resources can be ordered, but a delivery takes time to arrive.
Prosperity only goes up by constructing buildings.

### State

`State` holds prosperity, food, materials, energy, money spent, and the remaining delay of each resource request.
A search-tree `Node` holds a state, the action that produced it, its parent, its depth and its path cost (money spent so far).

### Actions

| Action | Effect |
| --- | --- |
| `REQUESTFOOD`, `REQUESTMATERIALS`, `REQUESTENERGY` | Orders a fixed amount of one resource. It arrives after a fixed number of steps. |
| `WAIT` | Lets one step pass while a delivery is on its way. |
| `BUILD1`, `BUILD2` | Pays the building price, uses its food, materials and energy, and adds its prosperity. |

`Action.applyAction(State oldState, Action A)` returns the new state, or `null` if the action cannot be done.

### Strategies

`GeneralSearch.generalSearch(Problem problem, String queueingFunction)` runs one of eight strategies.
Each has its own enqueueing function. States that were already expanded are kept in a hash set (`expandedStates`) and are not expanded again.

| Name | Strategy | Queue order |
| --- | --- | --- |
| `BF` | Breadth-first | New nodes go to the end. |
| `DF` | Depth-first | New nodes go to the front. |
| `ID` | Iterative deepening | Depth-limited search with limit 0, 1, 2, ... |
| `UC` | Uniform cost | By path cost. |
| `GR1`, `GR2` | Greedy | By heuristic one or two. |
| `AS1`, `AS2` | A* | By path cost plus heuristic one or two. |

### Heuristics

Both estimate the money still needed to reach prosperity 100. Both are 0 at the goal. The heuristics are implemented as follows.

- **Heuristic one.** The minimum cost of a build (smallest price, food cost, materials cost and energy cost over `BUILD1` and `BUILD2`), multiplied by the fraction of prosperity still missing. Admissible: it uses minimum costs only, and the factor is at most 1 and shrinks as prosperity grows. Any state short of the goal still needs at least one build, which costs at least that minimum.
- **Heuristic two.** The same minimum cost, with the missing prosperity divided by the larger prosperity effect of the two builds (rounded up). That is the smallest number of builds that can close the gap. Admissible: no build adds more than the maximum effect, and no build costs less than the minimum.

### Input and output

`LLAP.solve(String initialState, String strategy, boolean visualize)` parses the problem, searches, and returns a string.

Input, on one line:

```
initialProsperity;
initialFood,initialMaterials,initialEnergy;
unitPriceFood,unitPriceMaterials,unitPriceEnergy;
amountRequestFood,delayRequestFood;
amountRequestMaterials,delayRequestMaterials;
amountRequestEnergy,delayRequestEnergy;
priceBUILD1,foodUseBUILD1,materialsUseBUILD1,energyUseBUILD1,prosperityBUILD1;
priceBUILD2,foodUseBUILD2,materialsUseBUILD2,energyUseBUILD2,prosperityBUILD2;
```

Output: `plan;monetaryCost;nodesExpanded`, where the plan is a comma-separated list of actions. If there is no plan the output is `NOSOLUTION`.

Example problems (see `Main.EXAMPLES`):

```
30;8,8,8;20,30,40;10,1;10,1;10,2;300,3,3,3,25;500,5,4,4,40;
0;10,10,10;50,50,50;20,2;20,1;20,1;1000,6,8,4,30;1500,9,7,10,45;
0;1,1,1;1,1,1;1,1;1,1;1,1;100000,1,1,1,10;100000,1,1,1,10;
```

The third one has no solution.

### How to run

Needs a JDK (17 or newer) and Maven.

```
cd search-agent
mvn test                                   # run the tests
mvn -q compile
java -cp target/classes llap.Main --help   # usage
java -cp target/classes llap.Main          # compare all strategies on example 1
java -cp target/classes llap.Main AS2 1    # one strategy on example 1
java -cp target/classes llap.Main AS2 1 visualize
java -cp target/classes llap.Main UC "60;8,3,8;10,10,10;5,1;5,1;5,1;100,3,3,3,20;400,4,4,4,30;"
mvn -q exec:java -Dexec.args="BF 2"        # same thing through Maven
```

Quote a problem string, because the shell treats `;` as a separator.
A bad strategy name, example number or problem string prints one error line and exits with status 2:

```
$ java -cp target/classes llap.Main BF "0;1,1,x;1,1,1;1,1;1,1;1,1;1,1,1,1,1;1,1,1,1,1;"
Error: Bad problem string: section 2 (initial resources) "1,1,x": "x" is not a whole number
Run with --help for usage.
```

### Example output

```
$ java -cp target/classes llap.Main AS2 1 visualize
Problem: 30;8,8,8;20,30,40;10,1;10,1;10,2;300,3,3,3,25;500,5,4,4,40;
Step  Action            Prosperity  Food  Materials  Energy  Money spent  Delivery
----  ------            ----------  ----  ---------  ------  -----------  --------
   0  (start)                   30     8          8       8            0  none
   1  REQUESTFOOD               30     7          7       7           90  food in 1
   2  WAIT                      30    16          6       6          180  none
   3  REQUESTMATERIALS          30    15          5       5          270  materials in 1
   4  WAIT                      30    14         14       4          360  none
   5  REQUESTENERGY             30    13         13       3          450  energy in 2
   6  WAIT                      30    12         12       2          540  energy in 1
   7  WAIT                      30    11         11      11          630  none
   8  BUILD1                    55     8          8       8         1200  none
   9  BUILD1                    80     5          5       5         1770  none
  10  BUILD1                   105     2          2       2         2340  none

Strategy:       AS2 (A*, heuristic two)
Result:         REQUESTFOOD,WAIT,REQUESTMATERIALS,WAIT,REQUESTENERGY,WAIT,WAIT,BUILD1,BUILD1,BUILD1;2340;301
Plan:           REQUESTFOOD,WAIT,REQUESTMATERIALS,WAIT,REQUESTENERGY,WAIT,WAIT,BUILD1,BUILD1,BUILD1
Steps:          10
Monetary cost:  2340
Nodes expanded: 301
```

The `Result:` line is the exact string `LLAP.solve` returns. The lines after it are the same values split up.

### Comparison

`ALL` runs the eight strategies and prints one table. One run on one laptop (Apple M5, JDK 22), so the times are only a rough guide.
The table for example 1 is at the top of this page. Example 2:

```
$ java -cp target/classes llap.Main ALL 2
Problem: 0;10,10,10;50,50,50;20,2;20,1;20,1;1000,6,8,4,30;1500,9,7,10,45;
Strategy     Cost  Steps   Expanded  Time(ms)  Note
--------     ----  -----   --------  --------  ----
BF           7500      9        180       0.5  lowest cost
DF          99900    625     813984     199.1
ID           7500      9        582       0.4  lowest cost
UC           7500      9     397499     229.7  lowest cost
GR1          7500      9         41       0.2  lowest cost
GR2          7500      9         41       0.2  lowest cost
AS1          7500      9      74097      50.5  lowest cost
AS2          7500      9        536       0.6  lowest cost
Times are from a single run and are only a rough guide.
```

UC, AS1 and AS2 always return the cheapest plan.
On example 1 the cheapest plan (2340, 10 steps) is not the shortest one, so BF, ID and greedy return 2390 in 9 steps.
On example 2 the shortest plan happens to be the cheapest too, so they all match.
DF follows the first applicable action as deep as the budget allows, so its plan uses almost all of the money.
Heuristic two is much stronger than heuristic one: on example 2, AS2 expands 536 nodes where AS1 expands 74,097.
UC and AS1 expand many nodes on example 2 because money spent is part of the state, so the same town reached at a different cost counts as a new state.

### Implementation notes

The class and method names follow the 2023 report. [docs/implementation-notes.md](docs/implementation-notes.md) lists the design decisions of the implementation: the input grammar, the output format, the preconditions of the actions, how deliveries arrive, how repeated states and expanded nodes are counted, and the order of the operators.

## History

The Prolog logic agent (`LLAP.pl`, `kb.pl`) is the original 2023 submission. In 2026 comments were added and the queries were re-run. The clauses were not changed.
The original Java search agent ran and passed the course's tests in 2023. Its source was not preserved. The code in `search-agent/` is a 2026 re-implementation that follows the original report.
Details are in [CHANGELOG.md](CHANGELOG.md).
