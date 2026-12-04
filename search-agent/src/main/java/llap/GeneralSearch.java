package llap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * The generic search procedure. generalSearch runs one of the strategies
 * BF, DF, ID, UC, GR1, GR2, AS1, AS2 on a problem; each strategy has its own
 * enqueueing function. States that were already expanded are not expanded again.
 *
 * <p>Why pruning repeated states does not cost UC and A* their optimality:
 * a {@link State} includes the money spent, which is also the path cost. Two
 * nodes with equal states therefore always have equal path costs, so the
 * second one can never be a cheaper way to the same state. An admissible
 * heuristic is enough; consistency is not needed.
 *
 * <p>An instance keeps the counters of its last search, so it is not safe to
 * share between threads. {@link LLAP#solve} creates a new one per call.
 */
public class GeneralSearch {

    private HashSet<State> expandedStates = new HashSet<>();
    private int nodesExpanded;
    private long sequence;

    /** The states expanded by the last search (for ID: by its last depth-limited pass). */
    public HashSet<State> getExpandedStates() { return expandedStates; }

    /** Number of nodes taken off the queue and expanded (for ID: summed over all iterations). */
    public int getNodesExpanded() { return nodesExpanded; }

    /** A queue entry for the cost-ordered strategies; ties keep insertion order. */
    private static final class Entry implements Comparable<Entry> {
        final Node node;
        final double priority;
        final long order;

        Entry(Node node, double priority, long order) {
            this.node = node;
            this.priority = priority;
            this.order = order;
        }

        @Override
        public int compareTo(Entry other) {
            int c = Double.compare(priority, other.priority);
            return c != 0 ? c : Long.compare(order, other.order);
        }
    }

    /**
     * Searches the problem with the given strategy.
     *
     * @param problem          initial state, operators and goal test
     * @param queueingFunction strategy name: BF, DF, ID, UC, GR1, GR2, AS1 or AS2
     *                         (BFS, DFS, IDS and UCS are accepted too; case is ignored)
     * @return a goal node, from which the plan can be read through the parent links,
     *         or null if there is no solution
     * @throws IllegalArgumentException if the strategy name is not known
     */
    public Node generalSearch(Problem problem, String queueingFunction) {
        expandedStates = new HashSet<>();
        nodesExpanded = 0;
        sequence = 0;

        String strategy = normalize(queueingFunction);
        Node root = new Node(problem.getInitialState(), null, null, 0,
                problem.getInitialState().getMoneySpent());

        if (strategy.equals("ID")) {
            return iterativeDeepeningSearch(problem, root);
        }

        boolean ordered = !strategy.equals("BF") && !strategy.equals("DF");
        Deque<Node> queue = new ArrayDeque<>();
        PriorityQueue<Entry> priorityQueue = new PriorityQueue<>();

        List<Node> first = new ArrayList<>();
        first.add(root);
        enqueue(strategy, problem, queue, priorityQueue, first);

        while (ordered ? !priorityQueue.isEmpty() : !queue.isEmpty()) {
            Node node = ordered ? priorityQueue.poll().node : queue.pollFirst();
            if (!expandedStates.add(node.getState())) continue; // repeated state
            nodesExpanded++;
            if (problem.goalTest(node.getState())) return node;
            enqueue(strategy, problem, queue, priorityQueue, expand(node, problem));
        }
        return null;
    }

    private void enqueue(String strategy, Problem problem, Deque<Node> queue,
                         PriorityQueue<Entry> priorityQueue, List<Node> nodes) {
        switch (strategy) {
            case "BF": breadthFirstSearch(queue, nodes); break;
            case "DF": depthFirstSearch(queue, nodes); break;
            case "UC": uniformCostSearch(priorityQueue, nodes); break;
            case "GR1": greedySearch(priorityQueue, nodes, problem, 1); break;
            case "GR2": greedySearch(priorityQueue, nodes, problem, 2); break;
            case "AS1": aStarSearch(priorityQueue, nodes, problem, 1); break;
            case "AS2": aStarSearch(priorityQueue, nodes, problem, 2); break;
            default: throw new IllegalArgumentException("Unknown strategy: " + strategy);
        }
    }

    /**
     * Maps a strategy name to its two- or three-letter code (for example "bfs" to "BF").
     *
     * @throws IllegalArgumentException if the name is not a known strategy
     */
    public static String normalize(String queueingFunction) {
        String s = queueingFunction.trim().toUpperCase();
        switch (s) {
            case "BFS": return "BF";
            case "DFS": return "DF";
            case "UCS": return "UC";
            case "IDS": return "ID";
            case "BF": case "DF": case "ID": case "UC":
            case "GR1": case "GR2": case "AS1": case "AS2":
                return s;
            default:
                throw new IllegalArgumentException("Unknown strategy: " + queueingFunction);
        }
    }

    /** Generates the children of a node by applying every operator that is applicable. */
    public List<Node> expand(Node node, Problem problem) {
        List<Node> children = new ArrayList<>();
        for (Action action : problem.getOperators()) {
            State next = Action.applyAction(node.getState(), action);
            if (next != null) {
                children.add(new Node(next, action, node, node.getDepth() + 1, next.getMoneySpent()));
            }
        }
        return children;
    }

    // ---- enqueueing functions -------------------------------------------------

    /** BFS: new nodes go to the end of the queue. */
    private void breadthFirstSearch(Deque<Node> queue, List<Node> nodes) {
        for (Node n : nodes) queue.addLast(n);
    }

    /** DFS: new nodes go to the front of the queue (first operator ends up first). */
    private void depthFirstSearch(Deque<Node> queue, List<Node> nodes) {
        for (int i = nodes.size() - 1; i >= 0; i--) queue.addFirst(nodes.get(i));
    }

    /** UCS: the queue is ordered by path cost. */
    private void uniformCostSearch(PriorityQueue<Entry> queue, List<Node> nodes) {
        for (Node n : nodes) queue.add(new Entry(n, n.getPathCost(), sequence++));
    }

    /** Greedy: the queue is ordered by the heuristic value only. */
    private void greedySearch(PriorityQueue<Entry> queue, List<Node> nodes, Problem problem, int num) {
        for (Node n : nodes) queue.add(new Entry(n, heuristic(n.getState(), problem, num), sequence++));
    }

    /** A*: the queue is ordered by path cost plus heuristic value. */
    private void aStarSearch(PriorityQueue<Entry> queue, List<Node> nodes, Problem problem, int num) {
        for (Node n : nodes) {
            queue.add(new Entry(n, n.getPathCost() + heuristic(n.getState(), problem, num), sequence++));
        }
    }

    // ---- iterative deepening --------------------------------------------------

    /** Set by depthLimitedSearch when it left a node with children unexpanded at the limit. */
    private boolean cutoff;

    /**
     * Depth-limited search with limit 0, 1, 2, ... The report loops forever;
     * here the loop ends when a pass was not cut off, because then the whole
     * reachable space has been searched and a deeper limit cannot help. The
     * space is finite: every action costs money or is blocked by the budget.
     */
    private Node iterativeDeepeningSearch(Problem problem, Node root) {
        int depth = 0;
        while (true) {
            Node result = depthLimitedSearch(problem, root, depth);
            if (result != null) return result;
            if (!cutoff) return null; // the whole space fit under the limit: no solution
            depth++;
        }
    }

    /** DFS that does not expand nodes at the depth limit. Sets cutoff if the limit was hit. */
    private Node depthLimitedSearch(Problem problem, Node root, int limit) {
        cutoff = false;
        expandedStates = new HashSet<>();
        // A state seen again at a smaller depth is expanded again, so the limit cannot hide a solution.
        Map<State, Integer> bestDepth = new HashMap<>();
        Deque<Node> stack = new ArrayDeque<>();
        stack.addFirst(root);

        while (!stack.isEmpty()) {
            Node node = stack.pollFirst();
            Integer seen = bestDepth.get(node.getState());
            if (seen != null && seen <= node.getDepth()) continue; // repeated state
            bestDepth.put(node.getState(), node.getDepth());
            expandedStates.add(node.getState());
            nodesExpanded++;
            if (problem.goalTest(node.getState())) return node;
            if (node.getDepth() >= limit) {
                if (!expand(node, problem).isEmpty()) cutoff = true;
                continue;
            }
            depthFirstSearch(stack, expand(node, problem));
        }
        return null;
    }

    // ---- heuristics -----------------------------------------------------------

    private double heuristic(State state, Problem problem, int num) {
        return num == 1 ? heuristicone(state, problem) : heuristictwo(state, problem);
    }

    /**
     * Sum of the smallest price and the smallest food, materials and energy
     * costs over BUILD1 and BUILD2. No build can cost less than this.
     */
    private static double minimumBuildCost(Problem problem) {
        int price = Integer.MAX_VALUE, food = Integer.MAX_VALUE;
        int materials = Integer.MAX_VALUE, energy = Integer.MAX_VALUE;
        boolean found = false;
        for (Action a : problem.getOperators()) {
            if (!a.isBuild()) continue;
            found = true;
            price = Math.min(price, a.getPrice());
            food = Math.min(food, a.getFoodUse() * a.getUnitPriceFood());
            materials = Math.min(materials, a.getMaterialsUse() * a.getUnitPriceMaterials());
            energy = Math.min(energy, a.getEnergyUse() * a.getUnitPriceEnergy());
        }
        return found ? (double) price + food + materials + energy : 0;
    }

    /**
     * Heuristic one: the minimum build cost, weighted by the fraction of
     * prosperity still missing. The weight shrinks as prosperity grows.
     * Admissible: the weight is at most 1, and any state short of the goal
     * still needs at least one build.
     *
     * @return an estimate of the money still needed; 0 at a goal state
     */
    public double heuristicone(State state, Problem problem) {
        int remaining = LLAPSearch.GOAL_PROSPERITY - state.getProsperity();
        if (remaining <= 0) return 0;
        return minimumBuildCost(problem) * remaining / (double) LLAPSearch.GOAL_PROSPERITY;
    }

    /**
     * Heuristic two: the minimum build cost times the smallest number of
     * builds that could close the prosperity gap, i.e. the gap divided by the
     * larger prosperity effect of the two builds, rounded up.
     * Admissible: no build adds more prosperity than the maximum, and no
     * build costs less than the minimum.
     *
     * @return an estimate of the money still needed; 0 at a goal state
     */
    public double heuristictwo(State state, Problem problem) {
        int remaining = LLAPSearch.GOAL_PROSPERITY - state.getProsperity();
        if (remaining <= 0) return 0;
        int maxProsperity = 0;
        for (Action a : problem.getOperators()) {
            if (a.isBuild()) maxProsperity = Math.max(maxProsperity, a.getProsperity());
        }
        if (maxProsperity <= 0) return 0;
        int buildsNeeded = (remaining + maxProsperity - 1) / maxProsperity;
        return minimumBuildCost(problem) * buildsNeeded;
    }
}
