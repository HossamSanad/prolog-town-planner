package llap;

/** A search-tree node: state, the action that led to it, parent, depth and path cost. */
public class Node {

    private State state;
    private Action action;
    private Node parent;
    private int depth;
    private int pathCost;

    /**
     * @param action   the action that produced this node, null for the root
     * @param parent   the node this one was expanded from, null for the root
     * @param depth    number of actions from the root
     * @param pathCost money spent from the root to this node
     */
    public Node(State state, Action action, Node parent, int depth, int pathCost) {
        this.state = state;
        this.action = action;
        this.parent = parent;
        this.depth = depth;
        this.pathCost = pathCost;
    }

    public State getState() { return state; }
    public void setState(State state) { this.state = state; }
    public Action getAction() { return action; }
    public void setAction(Action action) { this.action = action; }
    public Node getParent() { return parent; }
    public void setParent(Node parent) { this.parent = parent; }
    public int getDepth() { return depth; }
    public void setDepth(int depth) { this.depth = depth; }
    public int getPathCost() { return pathCost; }
    public void setPathCost(int pathCost) { this.pathCost = pathCost; }
}
