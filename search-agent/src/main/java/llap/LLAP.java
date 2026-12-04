package llap;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Entry point of the LLAP search agent: parses a problem string, searches, formats the result. */
public class LLAP extends GeneralSearch {

    /** Returned by {@link #solve} when no plan reaches the goal within the budget. */
    public static final String NO_SOLUTION = "NOSOLUTION";

    /**
     * Solves the problem described by initialState with the given strategy.
     *
     * @param initialState problem string, see {@link #parseInitialState}
     * @param strategy     BF, DF, ID, UC, GR1, GR2, AS1 or AS2
     * @param visualize    if true, a table with the state after every step of
     *                     the plan is printed to standard output
     * @return "plan;monetaryCost;nodesExpanded" where plan is a comma-separated
     *         list of action names, or "NOSOLUTION"
     * @throws IllegalArgumentException if the problem string is malformed or
     *                                  the strategy is not known
     */
    public static String solve(String initialState, String strategy, boolean visualize) {
        LLAP search = new LLAP();
        LLAPSearch problem = parseInitialState(initialState);
        Node goal = search.generalSearch(problem, strategy);
        if (goal == null) return NO_SOLUTION;

        if (visualize) visualize(goal);
        return GeneratePlan(goal) + ";" + goal.getPathCost() + ";" + search.getNodesExpanded();
    }

    /** Walks from the goal node back to the root and returns the actions in order, comma separated. */
    public static String GeneratePlan(Node goal) {
        List<String> actions = new ArrayList<>();
        for (Node n = goal; n.getParent() != null; n = n.getParent()) {
            actions.add(n.getAction().getName());
        }
        Collections.reverse(actions);
        return String.join(",", actions);
    }

    /** Prints one table row per step of the plan: the action and the state it leads to. */
    private static void visualize(Node goal) {
        List<Node> path = new ArrayList<>();
        for (Node n = goal; n != null; n = n.getParent()) path.add(n);
        Collections.reverse(path);

        String format = "%4s  %-16s  %10s  %4s  %9s  %6s  %11s  %s%n";
        System.out.printf(format, "Step", "Action", "Prosperity", "Food", "Materials", "Energy", "Money spent", "Delivery");
        System.out.printf(format, "----", "------", "----------", "----", "---------", "------", "-----------", "--------");
        for (Node n : path) {
            State s = n.getState();
            String label = n.getAction() == null ? "(start)" : n.getAction().getName();
            System.out.printf(format, n.getDepth(), label, s.getProsperity(), s.getFood(),
                    s.getMaterials(), s.getEnergy(), s.getMoneySpent(), s.pendingDelivery());
        }
        System.out.println();
    }

    /**
     * Parses a string of the form
     * <pre>
     * initialProsperity;
     * initialFood,initialMaterials,initialEnergy;
     * unitPriceFood,unitPriceMaterials,unitPriceEnergy;
     * amountRequestFood,delayRequestFood;
     * amountRequestMaterials,delayRequestMaterials;
     * amountRequestEnergy,delayRequestEnergy;
     * priceBUILD1,foodUseBUILD1,materialsUseBUILD1,energyUseBUILD1,prosperityBUILD1;
     * priceBUILD2,foodUseBUILD2,materialsUseBUILD2,energyUseBUILD2,prosperityBUILD2;
     * </pre>
     * (written on one line) into a problem with its initial state and operators.
     * A trailing ';' is optional. Spaces around values are ignored.
     *
     * @throws IllegalArgumentException if a section is missing, has the wrong
     *                                  number of values, or holds something
     *                                  other than a non-negative whole number
     */
    public static LLAPSearch parseInitialState(String initialState) {
        if (initialState == null) throw new IllegalArgumentException("The problem string is missing");
        String[] parts = initialState.trim().split(";");
        if (parts.length != SECTIONS.length) {
            throw new IllegalArgumentException(
                    "expected " + SECTIONS.length + " sections separated by ';', got " + parts.length);
        }
        int[] prosperity = numbers(parts, 0, 1);
        int[] resources = numbers(parts, 1, 3);
        int[] prices = numbers(parts, 2, 3);
        int[] requestFood = numbers(parts, 3, 2);
        int[] requestMaterials = numbers(parts, 4, 2);
        int[] requestEnergy = numbers(parts, 5, 2);
        int[] build1 = numbers(parts, 6, 5);
        int[] build2 = numbers(parts, 7, 5);

        State state = new State(prosperity[0], resources[0], resources[1], resources[2], 0, 0, 0, 0);
        List<Action> operators = generateOperators(
                prices[0], prices[1], prices[2],
                requestFood[0], requestFood[1],
                requestMaterials[0], requestMaterials[1],
                requestEnergy[0], requestEnergy[1],
                build1[0], build1[1], build1[2], build1[3], build1[4],
                build2[0], build2[1], build2[2], build2[3], build2[4]);
        return new LLAPSearch(state, operators);
    }

    /** What each section of the problem string holds; used in error messages. */
    private static final String[] SECTIONS = {
            "initial prosperity", "initial resources", "unit prices",
            "food request", "materials request", "energy request", "BUILD1", "BUILD2"};

    /** Parses section number index (0-based) into exactly `expected` non-negative integers. */
    private static int[] numbers(String[] parts, int index, int expected) {
        String section = parts[index];
        String where = "section " + (index + 1) + " (" + SECTIONS[index] + ") \"" + section.trim() + "\"";
        // limit -1 keeps trailing empty fields, so "1,2," is reported as three values, not two
        String[] fields = section.trim().split(",", -1);
        if (fields.length != expected) {
            throw new IllegalArgumentException(
                    where + " should have " + expected + " value" + (expected == 1 ? "" : "s")
                            + ", got " + fields.length);
        }
        int[] values = new int[expected];
        for (int i = 0; i < expected; i++) {
            try {
                values[i] = Integer.parseInt(fields[i].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        where + ": \"" + fields[i].trim() + "\" is not a whole number");
            }
            if (values[i] < 0) throw new IllegalArgumentException(where + ": values cannot be negative");
        }
        return values;
    }

    /**
     * Builds the six operators in the order REQUESTFOOD, REQUESTMATERIALS,
     * REQUESTENERGY, WAIT, BUILD1, BUILD2. The order matters: it decides which
     * plan depth-first search returns and how ties are broken elsewhere.
     */
    public static List<Action> generateOperators(
            int unitPriceFood, int unitPriceMaterials, int unitPriceEnergy,
            int amountRequestFood, int delayRequestFood,
            int amountRequestMaterials, int delayRequestMaterials,
            int amountRequestEnergy, int delayRequestEnergy,
            int priceBUILD1, int foodUseBUILD1, int materialsUseBUILD1, int energyUseBUILD1, int prosperityBUILD1,
            int priceBUILD2, int foodUseBUILD2, int materialsUseBUILD2, int energyUseBUILD2, int prosperityBUILD2) {

        List<Action> operators = new ArrayList<>();
        String[] names = {Action.REQUESTFOOD, Action.REQUESTMATERIALS, Action.REQUESTENERGY, Action.WAIT};
        int[] delays = {delayRequestFood, delayRequestMaterials, delayRequestEnergy, 0};
        // Requests and WAIT use up one unit of each resource and add no prosperity.
        for (int i = 0; i < names.length; i++) {
            operators.add(new Action(names[i], unitPriceFood, unitPriceMaterials, unitPriceEnergy,
                    amountRequestFood, amountRequestMaterials, amountRequestEnergy,
                    delays[i], 0, 1, 1, 1, 0));
        }
        operators.add(new Action(Action.BUILD1, unitPriceFood, unitPriceMaterials, unitPriceEnergy,
                amountRequestFood, amountRequestMaterials, amountRequestEnergy,
                0, priceBUILD1, foodUseBUILD1, materialsUseBUILD1, energyUseBUILD1, prosperityBUILD1));
        operators.add(new Action(Action.BUILD2, unitPriceFood, unitPriceMaterials, unitPriceEnergy,
                amountRequestFood, amountRequestMaterials, amountRequestEnergy,
                0, priceBUILD2, foodUseBUILD2, materialsUseBUILD2, energyUseBUILD2, prosperityBUILD2));
        return operators;
    }
}
