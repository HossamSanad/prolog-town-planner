package llap;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Command-line runner for the search agent.
 *
 * <pre>
 * Main                      compare all strategies on example 1
 * Main AS2                  run one strategy on example 1
 * Main AS2 2                run one strategy on example 2
 * Main UC "50;...;"         run one strategy on a problem string
 * Main AS2 1 visualize      also print the state after every step
 * Main ALL 2                compare all strategies on example 2
 * Main --help               print the usage text
 * </pre>
 *
 * Exit status: 0 on success (including NOSOLUTION, which is a valid answer),
 * 2 on bad arguments or a malformed problem string.
 */
public class Main {

    /** Example problems, written for this re-implementation (the report contains none). */
    public static final String[] EXAMPLES = {
            "30;8,8,8;20,30,40;10,1;10,1;10,2;300,3,3,3,25;500,5,4,4,40;",
            "0;10,10,10;50,50,50;20,2;20,1;20,1;1000,6,8,4,30;1500,9,7,10,45;",
            "0;1,1,1;1,1,1;1,1;1,1;1,1;100000,1,1,1,10;100000,1,1,1,10;",
    };

    /** The eight strategy names, in the order the comparison table prints them. */
    public static final String[] STRATEGIES = {"BF", "DF", "ID", "UC", "GR1", "GR2", "AS1", "AS2"};

    /** Exit status for bad arguments, following the usual shell convention. */
    static final int EXIT_USAGE = 2;

    private static final String USAGE = String.join(System.lineSeparator(),
            "Usage: llap.Main [STRATEGY] [PROBLEM] [visualize]",
            "",
            "  STRATEGY   BF, DF, ID, UC, GR1, GR2, AS1, AS2 (BFS, DFS, IDS, UCS also work),",
            "             or ALL to compare the eight strategies in one table. Default: ALL.",
            "  PROBLEM    1, 2 or 3 for a built-in example, or a problem string. Default: 1.",
            "  visualize  print the state of the town after every step of the plan.",
            "",
            "Problem string, on one line (quote it, the shell treats ';' as a separator):",
            "  prosperity;food,materials,energy;priceFood,priceMaterials,priceEnergy;",
            "  amountFood,delayFood;amountMaterials,delayMaterials;amountEnergy,delayEnergy;",
            "  priceBUILD1,foodBUILD1,materialsBUILD1,energyBUILD1,prosperityBUILD1;",
            "  priceBUILD2,foodBUILD2,materialsBUILD2,energyBUILD2,prosperityBUILD2;",
            "All values are non-negative whole numbers.",
            "",
            "Examples:",
            "  llap.Main                  compare all strategies on example 1",
            "  llap.Main AS2 2            A* with heuristic two on example 2",
            "  llap.Main UC 1 visualize   uniform cost on example 1, step by step",
            "  llap.Main ALL \"" + EXAMPLES[1] + "\"");

    /** Program entry point. Exits with the status returned by {@link #run}. */
    public static void main(String[] args) {
        int status = run(args, System.out, System.err);
        if (status != 0) System.exit(status);
    }

    /**
     * Runs the command line and returns the exit status. Kept apart from
     * {@link #main} so tests can call it without the JVM exiting.
     *
     * @param args command-line arguments, see the class comment
     * @param out  where results go
     * @param err  where error messages go
     * @return 0 on success, {@link #EXIT_USAGE} on bad input
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        for (String arg : args) {
            if (arg.equals("-h") || arg.equals("--help") || arg.equalsIgnoreCase("help")) {
                out.println(USAGE);
                return 0;
            }
        }
        if (args.length > 3) {
            return fail(err, "Too many arguments. Did you forget to quote the problem string?");
        }

        String strategy = args.length > 0 ? args[0].trim().toUpperCase() : "ALL";
        boolean all = strategy.equals("ALL");
        if (!all) {
            try {
                strategy = GeneralSearch.normalize(strategy);
            } catch (IllegalArgumentException e) {
                return fail(err, "Unknown strategy \"" + args[0] + "\". Use one of "
                        + String.join(", ", STRATEGIES) + " or ALL.");
            }
        }

        String problem = EXAMPLES[0];
        if (args.length > 1) {
            if (args[1].contains(";")) {
                problem = args[1];
            } else {
                int index;
                try {
                    index = Integer.parseInt(args[1].trim());
                } catch (NumberFormatException e) {
                    return fail(err, "\"" + args[1] + "\" is neither an example number nor a problem string.");
                }
                if (index < 1 || index > EXAMPLES.length) {
                    return fail(err, "There is no example " + index + ". Examples are numbered 1 to "
                            + EXAMPLES.length + ".");
                }
                problem = EXAMPLES[index - 1];
            }
        }

        boolean visualize = false;
        if (args.length > 2) {
            if (!args[2].toLowerCase().startsWith("vis")) {
                return fail(err, "Unexpected argument \"" + args[2] + "\". The third argument can only be \"visualize\".");
            }
            visualize = true;
        }

        // Parse once up front so a malformed string gives one clear message
        // instead of failing somewhere inside the search.
        try {
            LLAP.parseInitialState(problem);
        } catch (IllegalArgumentException e) {
            return fail(err, "Bad problem string: " + e.getMessage());
        }

        out.println("Problem: " + problem);
        if (all) {
            if (visualize) out.println("(visualize is ignored when comparing all strategies)");
            compare(problem, out);
            return 0;
        }

        // LLAP.solve prints the visualisation to System.out, as in the report's
        // solve(initialState, strategy, visualize) signature.
        String result = LLAP.solve(problem, strategy, visualize);
        out.println("Strategy:       " + strategy + " (" + describe(strategy) + ")");
        out.println("Result:         " + result);
        if (!result.equals(LLAP.NO_SOLUTION)) {
            String[] parts = result.split(";");
            out.println("Plan:           " + (parts[0].isEmpty() ? "(empty, the start state is already a goal)" : parts[0]));
            out.println("Steps:          " + planLength(parts[0]));
            out.println("Monetary cost:  " + parts[1]);
            out.println("Nodes expanded: " + parts[2]);
        } else {
            out.println("No sequence of actions reaches prosperity " + LLAPSearch.GOAL_PROSPERITY
                    + " within the budget of " + Action.BUDGET + ".");
        }
        return 0;
    }

    private static int fail(PrintStream err, String message) {
        err.println("Error: " + message);
        err.println("Run with --help for usage.");
        return EXIT_USAGE;
    }

    /** Full name of a normalised strategy code, for the output. */
    static String describe(String strategy) {
        switch (strategy) {
            case "BF": return "breadth-first";
            case "DF": return "depth-first";
            case "ID": return "iterative deepening";
            case "UC": return "uniform cost";
            case "GR1": return "greedy, heuristic one";
            case "GR2": return "greedy, heuristic two";
            case "AS1": return "A*, heuristic one";
            case "AS2": return "A*, heuristic two";
            default: return strategy;
        }
    }

    private static int planLength(String plan) {
        return plan.isEmpty() ? 0 : plan.split(",").length;
    }

    /**
     * Runs every strategy on the problem and prints one table row per strategy.
     * Rows whose cost equals the lowest cost found are marked, so it is easy to
     * see which strategies returned the cheapest plan.
     */
    private static void compare(String problem, PrintStream out) {
        LLAP.solve(problem, "BF", false); // warm up the JVM so the first timed row is not penalised

        List<String[]> rows = new ArrayList<>();
        int best = Integer.MAX_VALUE;
        for (String strategy : STRATEGIES) {
            long start = System.nanoTime();
            String result = LLAP.solve(problem, strategy, false);
            String ms = String.format("%.1f", (System.nanoTime() - start) / 1e6);
            if (result.equals(LLAP.NO_SOLUTION)) {
                rows.add(new String[] {strategy, "-", "-", "-", ms, LLAP.NO_SOLUTION});
                continue;
            }
            String[] parts = result.split(";");
            best = Math.min(best, Integer.parseInt(parts[1]));
            rows.add(new String[] {strategy, parts[1], String.valueOf(planLength(parts[0])), parts[2], ms, ""});
        }

        String format = "%-8s %8s %6s %10s %9s  %s%n";
        out.printf(format, "Strategy", "Cost", "Steps", "Expanded", "Time(ms)", "Note");
        out.printf(format, "--------", "----", "-----", "--------", "--------", "----");
        for (String[] row : rows) {
            String note = row[5];
            if (note.isEmpty() && Integer.parseInt(row[1]) == best) note = "lowest cost";
            out.printf(format, row[0], row[1], row[2], row[3], row[4], note);
        }
        out.println("Times are from a single run and are only a rough guide.");
    }
}
