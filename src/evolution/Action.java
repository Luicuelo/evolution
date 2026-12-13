package evolution;

/** What one gene makes a bacterium do, and the energy it costs to run it. */
enum Action {
    /** Turn towards the target of the stimulus. */
    TURN_TO(1),
    /** Turn away from it. */
    TURN_AWAY(1),
    /** Run one cell forward. */
    ADVANCE(2),
    /** Turn right. */
    TURN_RIGHT(1),
    /** Turn left. */
    TURN_LEFT(1),
    /** Eat every plant around. */
    EAT(15),
    /** Attack every bacterium around: the share of carnivore is the chance of hurting each one. */
    ATTACK(5),
    /**
     * Split into a child: the young leaves with this plus the attempt, so the two together are
     * what a birth takes from the parent and nothing is made or destroyed.
     */
    SPLIT(175);

    /** Energy the action takes away from the bacterium that runs it. */
    private final int cost;

    Action(int cost) {
        this.cost = cost;
    }

    /** Energy the action takes away from the bacterium that runs it. */
    int getCost() {
        return cost;
    }
}
