package llap;

import java.util.List;

/** The LLAP problem: the goal is a prosperity level of 100. */
public class LLAPSearch extends Problem {

    /** The prosperity level the town has to reach. */
    public static final int GOAL_PROSPERITY = 100;

    public LLAPSearch(State initialState, List<Action> operators) {
        super(initialState, operators);
    }

    @Override
    public boolean goalTest(State state) {
        return state.getProsperity() >= GOAL_PROSPERITY;
    }
}
