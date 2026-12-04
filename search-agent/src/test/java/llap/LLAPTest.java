package llap;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class LLAPTest {

    static final String EX1 = Main.EXAMPLES[0];
    static final String EX2 = Main.EXAMPLES[1];
    static final String UNSOLVABLE = Main.EXAMPLES[2];
    // Small enough to check by hand: two BUILD1 are needed and there are materials for only one.
    static final String TINY = "60;8,3,8;10,10,10;5,1;5,1;5,1;100,3,3,3,20;400,4,4,4,30;";

    // unit prices 2,3,4; requests: food 10 after 2 steps, materials 20 after 1, energy 30 after 3
    static final List<Action> OPS = LLAP.generateOperators(2, 3, 4, 10, 2, 20, 1, 30, 3,
            300, 5, 6, 7, 25, 500, 8, 9, 10, 40);

    static Action op(String name) {
        return OPS.stream().filter(a -> a.getName().equals(name)).findFirst().orElseThrow();
    }

    static State state(int prosperity, int food, int materials, int energy, int money) {
        return new State(prosperity, food, materials, energy, money, 0, 0, 0);
    }

    // ---- parsing ----------------------------------------------------------

    @Test
    void parsesInitialState() {
        LLAPSearch p = LLAP.parseInitialState("17;49,30,46;7,57,6;7,1;20,2;29,2;350,10,9,8,28;408,8,12,13,61;");
        State s = p.getInitialState();
        assertEquals(new State(17, 49, 30, 46, 0, 0, 0, 0), s);
        assertFalse(s.isWaiting());

        List<Action> ops = p.getOperators();
        assertEquals(List.of("REQUESTFOOD", "REQUESTMATERIALS", "REQUESTENERGY", "WAIT", "BUILD1", "BUILD2"),
                ops.stream().map(Action::getName).toList());
        assertEquals(1, ops.get(0).getDelay());
        assertEquals(2, ops.get(1).getDelay());
        assertEquals(2, ops.get(2).getDelay());
        Action b2 = ops.get(5);
        assertEquals(408, b2.getPrice());
        assertEquals(8, b2.getFoodUse());
        assertEquals(12, b2.getMaterialsUse());
        assertEquals(13, b2.getEnergyUse());
        assertEquals(61, b2.getProsperity());
        assertEquals(408 + 8 * 7 + 12 * 57 + 13 * 6, b2.getCost());
        assertEquals(7 + 57 + 6, ops.get(3).getCost());
    }

    @Test
    void rejectsMalformedInput() {
        assertThrows(IllegalArgumentException.class, () -> LLAP.parseInitialState("17;49,30,46;"));
        assertThrows(IllegalArgumentException.class,
                () -> LLAP.parseInitialState("17;49,30;7,57,6;7,1;20,2;29,2;350,10,9,8,28;408,8,12,13,61;"));
    }

    // ---- operators --------------------------------------------------------

    @Test
    void requestStartsADeliveryAndConsumesOneOfEach() {
        State s = Action.applyAction(state(10, 5, 5, 5, 0), op("REQUESTFOOD"));
        assertEquals(new State(10, 4, 4, 4, 9, 2, 0, 0), s);
        assertTrue(s.isWaiting());

        assertEquals(new State(10, 4, 4, 4, 9, 0, 1, 0),
                Action.applyAction(state(10, 5, 5, 5, 0), op("REQUESTMATERIALS")));
        assertEquals(new State(10, 4, 4, 4, 9, 0, 0, 3),
                Action.applyAction(state(10, 5, 5, 5, 0), op("REQUESTENERGY")));
    }

    @Test
    void requestNotAllowedWhileWaiting() {
        State waiting = new State(10, 5, 5, 5, 0, 2, 0, 0);
        assertNull(Action.applyAction(waiting, op("REQUESTFOOD")));
        assertNull(Action.applyAction(waiting, op("REQUESTMATERIALS")));
        assertNull(Action.applyAction(waiting, op("REQUESTENERGY")));
    }

    @Test
    void waitOnlyWhileWaitingAndDeliveryArrivesAfterDelay() {
        assertNull(Action.applyAction(state(10, 5, 5, 5, 0), op("WAIT")));

        State s1 = Action.applyAction(new State(10, 5, 5, 5, 9, 2, 0, 0), op("WAIT"));
        assertEquals(new State(10, 4, 4, 4, 18, 1, 0, 0), s1);
        State s2 = Action.applyAction(s1, op("WAIT"));
        assertEquals(new State(10, 13, 3, 3, 27, 0, 0, 0), s2); // 4 - 1 + 10 food
        assertNull(Action.applyAction(s2, op("WAIT")));
    }

    @Test
    void deliveryIsCappedAtFifty() {
        State s = Action.applyAction(new State(0, 45, 45, 45, 0, 0, 1, 0), op("WAIT"));
        assertEquals(50, s.getMaterials()); // 44 + 20, capped
        assertEquals(44, s.getFood());
    }

    @Test
    void buildConsumesResourcesAndAddsProsperity() {
        State s = Action.applyAction(state(10, 20, 20, 20, 100), op("BUILD1"));
        assertEquals(new State(35, 15, 14, 13, 100 + 300 + 5 * 2 + 6 * 3 + 7 * 4, 0, 0, 0), s);

        State t = Action.applyAction(state(10, 20, 20, 20, 0), op("BUILD2"));
        assertEquals(new State(50, 12, 11, 10, 500 + 8 * 2 + 9 * 3 + 10 * 4, 0, 0, 0), t);
    }

    @Test
    void buildCountsAsAStepForAPendingDelivery() {
        State s = Action.applyAction(new State(0, 20, 20, 20, 0, 0, 0, 1), op("BUILD1"));
        assertEquals(20 - 7 + 30, s.getEnergy());
        assertFalse(s.isWaiting());
    }

    @Test
    void actionsNeedEnoughResources() {
        assertNull(Action.applyAction(state(0, 4, 20, 20, 0), op("BUILD1")));
        assertNull(Action.applyAction(state(0, 20, 5, 20, 0), op("BUILD1")));
        assertNull(Action.applyAction(state(0, 20, 20, 6, 0), op("BUILD1")));
        assertNull(Action.applyAction(state(0, 0, 5, 5, 0), op("REQUESTFOOD")));
        assertNull(Action.applyAction(new State(0, 5, 0, 5, 0, 1, 0, 0), op("WAIT")));
    }

    @Test
    void actionsMustStayWithinBudget() {
        assertNotNull(Action.applyAction(state(0, 5, 5, 5, Action.BUDGET - 9), op("REQUESTFOOD")));
        assertNull(Action.applyAction(state(0, 5, 5, 5, Action.BUDGET - 8), op("REQUESTFOOD")));
        assertNull(Action.applyAction(state(0, 20, 20, 20, Action.BUDGET - 300), op("BUILD1")));
    }

    // ---- search -----------------------------------------------------------

    /** Replays a result string on the problem and checks that it is a valid plan with the stated cost. */
    static int[] check(String problemString, String result) {
        assertNotEquals(LLAP.NO_SOLUTION, result);
        String[] parts = result.split(";");
        assertEquals(3, parts.length, result);
        LLAPSearch problem = LLAP.parseInitialState(problemString);
        State s = problem.getInitialState();
        for (String name : parts[0].split(",")) {
            Action a = problem.getOperators().stream()
                    .filter(o -> o.getName().equals(name)).findFirst().orElseThrow();
            s = Action.applyAction(s, a);
            assertNotNull(s, "plan uses an action that is not applicable: " + name);
        }
        assertTrue(problem.goalTest(s));
        int cost = Integer.parseInt(parts[1]);
        assertEquals(s.getMoneySpent(), cost);
        assertTrue(cost <= Action.BUDGET);
        return new int[] {cost, Integer.parseInt(parts[2])};
    }

    @Test
    void everyStrategyFindsAValidPlan() {
        for (String problem : new String[] {TINY, EX1, EX2}) {
            for (String strategy : Main.STRATEGIES) {
                int[] r = check(problem, LLAP.solve(problem, strategy, false));
                assertTrue(r[1] > 0);
            }
        }
    }

    @Test
    void tinyProblemHasTheHandComputedOptimum() {
        // A step costs 30 and BUILD1 costs 100 + 3 * 30 = 190. Building first leaves 0 materials
        // and no further action is possible, so the materials request has to come first:
        // REQUESTMATERIALS (30), WAIT (30, delivery arrives), BUILD1 (190), BUILD1 (190) = 440.
        for (String strategy : new String[] {"UC", "AS1", "AS2"}) {
            String result = LLAP.solve(TINY, strategy, false);
            assertTrue(result.startsWith("REQUESTMATERIALS,WAIT,BUILD1,BUILD1;440;"), result);
        }
    }

    @Test
    void ucsAndAStarAgreeAndAreNeverWorseThanTheOthers() {
        for (String problem : new String[] {TINY, EX1, EX2}) {
            int uc = check(problem, LLAP.solve(problem, "UC", false))[0];
            assertEquals(uc, check(problem, LLAP.solve(problem, "AS1", false))[0]);
            assertEquals(uc, check(problem, LLAP.solve(problem, "AS2", false))[0]);
            for (String strategy : new String[] {"BF", "DF", "ID", "GR1", "GR2"}) {
                int cost = check(problem, LLAP.solve(problem, strategy, false))[0];
                assertTrue(uc <= cost, strategy + " beat UCS on " + problem);
            }
        }
    }

    @Test
    void aStarExpandsNoMoreNodesThanUcs() {
        for (String problem : new String[] {EX1, EX2}) {
            int uc = check(problem, LLAP.solve(problem, "UC", false))[1];
            assertTrue(check(problem, LLAP.solve(problem, "AS1", false))[1] <= uc);
            assertTrue(check(problem, LLAP.solve(problem, "AS2", false))[1] <= uc);
        }
    }

    @Test
    void strategyNamesAcceptLongForms() {
        assertEquals(LLAP.solve(EX1, "BF", false), LLAP.solve(EX1, "bfs", false));
        assertEquals(LLAP.solve(EX1, "UC", false), LLAP.solve(EX1, "UCS", false));
        assertThrows(IllegalArgumentException.class, () -> LLAP.solve(EX1, "XYZ", false));
    }

    @Test
    void goalAlreadyReachedGivesEmptyPlan() {
        assertEquals(";0;1", LLAP.solve("100;5,5,5;1,1,1;1,1;1,1;1,1;10,1,1,1,10;10,1,1,1,10;", "BF", false));
    }

    @Test
    void unsolvableProblemReturnsNoSolution() {
        for (String strategy : Main.STRATEGIES) {
            assertEquals("NOSOLUTION", LLAP.solve(UNSOLVABLE, strategy, false), strategy);
        }
        // One build is affordable, the second one would exceed the budget.
        String overBudget = "0;3,3,3;1,1,1;1,1;1,1;1,1;60000,1,1,1,50;60000,1,1,1,50;";
        for (String strategy : Main.STRATEGIES) {
            assertEquals("NOSOLUTION", LLAP.solve(overBudget, strategy, false), strategy);
        }
    }

    // ---- repeated states --------------------------------------------------

    @Test
    void equalStatesAreEqual() {
        State a = new State(10, 5, 6, 7, 90, 0, 1, 0);
        State b = new State(10, 5, 6, 7, 90, 0, 1, 0);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, new State(10, 5, 6, 7, 90, 0, 2, 0));
        assertNotEquals(a, new State(10, 5, 6, 7, 91, 0, 1, 0));
    }

    /** Counts how often expand is called and with which states. */
    static class CountingSearch extends GeneralSearch {
        int expansions;
        final Set<State> seen = new HashSet<>();
        boolean repeated;

        @Override
        public List<Node> expand(Node node, Problem problem) {
            expansions++;
            if (!seen.add(node.getState())) repeated = true;
            return super.expand(node, problem);
        }
    }

    @Test
    void noStateIsExpandedTwice() {
        for (String strategy : new String[] {"BF", "DF", "UC", "GR1", "GR2", "AS1", "AS2"}) {
            CountingSearch search = new CountingSearch();
            Node goal = search.generalSearch(LLAP.parseInitialState(EX1), strategy);
            assertNotNull(goal);
            assertFalse(search.repeated, strategy + " expanded a state twice");
            // every node taken off the queue is recorded once; the goal node is counted but not expanded
            assertEquals(search.getExpandedStates().size(), search.getNodesExpanded());
            assertEquals(search.expansions + 1, search.getNodesExpanded());
        }
    }

    @Test
    void repeatedStatesArePruned() {
        // In EX1 the same state is reachable by different action orders
        // (e.g. request, BUILD1, ... versus BUILD1 after the delivery), so a
        // search without the expanded-state set would generate more nodes.
        CountingSearch search = new CountingSearch();
        LLAPSearch problem = LLAP.parseInitialState(EX1);
        search.generalSearch(problem, "UC");
        int generated = 1;
        for (State s : search.seen) {
            for (Action a : problem.getOperators()) {
                if (Action.applyAction(s, a) != null) generated++;
            }
        }
        assertTrue(generated > search.getNodesExpanded(),
                "expected duplicates among the generated nodes");
    }

    // ---- heuristics -------------------------------------------------------

    @Test
    void heuristicsAreZeroAtGoalAndNeverAboveTheOptimalCost() {
        GeneralSearch search = new GeneralSearch();
        for (String problemString : new String[] {TINY, EX1, EX2}) {
            LLAPSearch problem = LLAP.parseInitialState(problemString);
            int optimal = check(problemString, LLAP.solve(problemString, "UC", false))[0];
            State start = problem.getInitialState();
            double h1 = search.heuristicone(start, problem);
            double h2 = search.heuristictwo(start, problem);
            assertTrue(h1 > 0 && h1 <= optimal);
            assertTrue(h2 > 0 && h2 <= optimal);
            assertTrue(h1 <= h2);
            State goal = new State(100, 0, 0, 0, 0, 0, 0, 0);
            assertEquals(0, search.heuristicone(goal, problem));
            assertEquals(0, search.heuristictwo(goal, problem));
        }
    }
}
