package llap;

import java.util.Objects;

/**
 * The state of the town: prosperity, the three resource levels, the money
 * spent so far, and the remaining delay of each resource request
 * (0 means no delivery of that resource is on its way).
 */
public class State {

    private final int prosperity;
    private final int food;
    private final int materials;
    private final int energy;
    private final int moneySpent;
    private final int foodDelay;
    private final int materialsDelay;
    private final int energyDelay;

    /**
     * @param moneySpent     total money spent so far (the path cost)
     * @param foodDelay      steps until a food delivery arrives, 0 if none is pending
     * @param materialsDelay the same for materials
     * @param energyDelay    the same for energy
     */
    public State(int prosperity, int food, int materials, int energy, int moneySpent,
                 int foodDelay, int materialsDelay, int energyDelay) {
        this.prosperity = prosperity;
        this.food = food;
        this.materials = materials;
        this.energy = energy;
        this.moneySpent = moneySpent;
        this.foodDelay = foodDelay;
        this.materialsDelay = materialsDelay;
        this.energyDelay = energyDelay;
    }

    public int getProsperity() { return prosperity; }
    public int getFood() { return food; }
    public int getMaterials() { return materials; }
    public int getEnergy() { return energy; }
    public int getMoneySpent() { return moneySpent; }
    public int getFoodDelay() { return foodDelay; }
    public int getMaterialsDelay() { return materialsDelay; }
    public int getEnergyDelay() { return energyDelay; }

    /** True while a requested delivery has not arrived yet. */
    public boolean isWaiting() {
        return foodDelay > 0 || materialsDelay > 0 || energyDelay > 0;
    }

    /**
     * Two states are equal when every field is equal, including the money
     * spent. Repeated-state pruning relies on this, see {@link GeneralSearch}.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof State)) return false;
        State s = (State) o;
        return prosperity == s.prosperity && food == s.food && materials == s.materials
                && energy == s.energy && moneySpent == s.moneySpent
                && foodDelay == s.foodDelay && materialsDelay == s.materialsDelay
                && energyDelay == s.energyDelay;
    }

    @Override
    public int hashCode() {
        return Objects.hash(prosperity, food, materials, energy, moneySpent,
                foodDelay, materialsDelay, energyDelay);
    }

    /** The pending delivery in words, for example "food in 2", or "none". */
    public String pendingDelivery() {
        // At most one delay is non-zero: a request is not allowed while another is pending.
        if (foodDelay > 0) return "food in " + foodDelay;
        if (materialsDelay > 0) return "materials in " + materialsDelay;
        if (energyDelay > 0) return "energy in " + energyDelay;
        return "none";
    }

    @Override
    public String toString() {
        String pending = pendingDelivery();
        return "prosperity=" + prosperity + " food=" + food + " materials=" + materials
                + " energy=" + energy + " moneySpent=" + moneySpent + " delivery=" + pending;
    }
}
