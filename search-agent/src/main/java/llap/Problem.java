package llap;

import java.util.List;

/** A generic search problem: an initial state, a set of operators and a goal test. */
public abstract class Problem {

    private final State initialState;
    private final List<Action> operators;

    protected Problem(State initialState, List<Action> operators) {
        this.initialState = initialState;
        this.operators = operators;
    }

    /** The state the search starts from. */
    public State getInitialState() { return initialState; }
    /** The actions to try in every state, in expansion order. */
    public List<Action> getOperators() { return operators; }

    /** True if the state satisfies the goal. */
    public abstract boolean goalTest(State state);
}
