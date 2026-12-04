package llap;

/**
 * An operator of the LLAP problem. One class covers the six actions
 * (REQUESTFOOD, REQUESTMATERIALS, REQUESTENERGY, WAIT, BUILD1, BUILD2);
 * applyAction holds the rules for how each one changes the state.
 */
public class Action {

    public static final String REQUESTFOOD = "REQUESTFOOD";
    public static final String REQUESTMATERIALS = "REQUESTMATERIALS";
    public static final String REQUESTENERGY = "REQUESTENERGY";
    public static final String WAIT = "WAIT";
    public static final String BUILD1 = "BUILD1";
    public static final String BUILD2 = "BUILD2";

    /** The town can store at most this many units of each resource. */
    public static final int RESOURCE_LIMIT = 50;
    /** The total money the agent may spend. */
    public static final int BUDGET = 100000;

    private final String name;

    // Town-wide parameters, shared by all actions.
    private final int unitPriceFood;
    private final int unitPriceMaterials;
    private final int unitPriceEnergy;
    private final int amountRequestFood;
    private final int amountRequestMaterials;
    private final int amountRequestEnergy;

    // Request actions: steps until the delivery arrives.
    private final int delay;

    // Build actions.
    private final int price;
    private final int foodUse;
    private final int materialsUse;
    private final int energyUse;
    private final int prosperity;

    /**
     * @param name     one of the six action-name constants of this class
     * @param delay    for a request: steps until the delivery arrives; otherwise 0
     * @param price    for a build: the building price; otherwise 0
     * @param foodUse  food consumed by doing the action (likewise materialsUse, energyUse)
     * @param prosperity prosperity added by the action; 0 for requests and WAIT
     */
    public Action(String name,
                  int unitPriceFood, int unitPriceMaterials, int unitPriceEnergy,
                  int amountRequestFood, int amountRequestMaterials, int amountRequestEnergy,
                  int delay, int price, int foodUse, int materialsUse, int energyUse, int prosperity) {
        this.name = name;
        this.unitPriceFood = unitPriceFood;
        this.unitPriceMaterials = unitPriceMaterials;
        this.unitPriceEnergy = unitPriceEnergy;
        this.amountRequestFood = amountRequestFood;
        this.amountRequestMaterials = amountRequestMaterials;
        this.amountRequestEnergy = amountRequestEnergy;
        this.delay = delay;
        this.price = price;
        this.foodUse = foodUse;
        this.materialsUse = materialsUse;
        this.energyUse = energyUse;
        this.prosperity = prosperity;
    }

    public String getName() { return name; }
    public int getUnitPriceFood() { return unitPriceFood; }
    public int getUnitPriceMaterials() { return unitPriceMaterials; }
    public int getUnitPriceEnergy() { return unitPriceEnergy; }
    public int getDelay() { return delay; }
    public int getPrice() { return price; }
    public int getFoodUse() { return foodUse; }
    public int getMaterialsUse() { return materialsUse; }
    public int getEnergyUse() { return energyUse; }
    public int getProsperity() { return prosperity; }

    /** True for BUILD1 and BUILD2. */
    public boolean isBuild() {
        return name.equals(BUILD1) || name.equals(BUILD2);
    }

    /** True for the three request actions. */
    public boolean isRequest() {
        return name.equals(REQUESTFOOD) || name.equals(REQUESTMATERIALS) || name.equals(REQUESTENERGY);
    }

    /** Money spent by doing this action once: resources consumed plus the building price. */
    public int getCost() {
        return price + foodUse * unitPriceFood + materialsUse * unitPriceMaterials
                + energyUse * unitPriceEnergy;
    }

    /**
     * Returns the state that results from doing action A in oldState,
     * or null if the action cannot be done there: a resource would go
     * negative, the budget would be exceeded, a request is made while a
     * delivery is pending, or WAIT is used with nothing to wait for.
     * The parameter name A is the one used in the report.
     */
    public static State applyAction(State oldState, Action A) {
        boolean waiting = oldState.isWaiting();
        if (A.isRequest() && waiting) return null;          // one delivery at a time
        if (A.name.equals(WAIT) && !waiting) return null;   // nothing to wait for

        int food = oldState.getFood() - A.foodUse;
        int materials = oldState.getMaterials() - A.materialsUse;
        int energy = oldState.getEnergy() - A.energyUse;
        if (food < 0 || materials < 0 || energy < 0) return null;

        int moneySpent = oldState.getMoneySpent() + A.getCost();
        if (moneySpent > BUDGET) return null;

        int prosperity = oldState.getProsperity() + A.prosperity;
        int foodDelay = oldState.getFoodDelay();
        int materialsDelay = oldState.getMaterialsDelay();
        int energyDelay = oldState.getEnergyDelay();

        if (A.isRequest()) {
            // Start a new request. A delay of 0 delivers at once.
            if (A.name.equals(REQUESTFOOD)) {
                foodDelay = A.delay;
                if (foodDelay == 0) food = deliver(food, A.amountRequestFood);
            } else if (A.name.equals(REQUESTMATERIALS)) {
                materialsDelay = A.delay;
                if (materialsDelay == 0) materials = deliver(materials, A.amountRequestMaterials);
            } else {
                energyDelay = A.delay;
                if (energyDelay == 0) energy = deliver(energy, A.amountRequestEnergy);
            }
        } else {
            // WAIT, BUILD1, BUILD2: one step passes for the pending delivery, if any.
            if (foodDelay > 0 && --foodDelay == 0) food = deliver(food, A.amountRequestFood);
            if (materialsDelay > 0 && --materialsDelay == 0) materials = deliver(materials, A.amountRequestMaterials);
            if (energyDelay > 0 && --energyDelay == 0) energy = deliver(energy, A.amountRequestEnergy);
        }

        return new State(prosperity, food, materials, energy, moneySpent,
                foodDelay, materialsDelay, energyDelay);
    }

    /** Adds a delivery to a resource level. Anything above the storage limit is lost. */
    private static int deliver(int level, int amount) {
        return Math.min(RESOURCE_LIMIT, level + amount);
    }

    @Override
    public String toString() {
        return name;
    }
}
