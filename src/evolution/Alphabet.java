package evolution;

/**
 * The symbols a gene can take, one alphabet for each place a gene lives: the actions a chromosome
 * of one stimulus can queue — one list for each stimulus, because splitting only makes sense with
 * another bacterium and attacking only with one that feeds on plants —, the plants of the plant
 * chain and the genes of the carnivore chain. A gene is born and mutates only within the alphabet
 * of its own place, so a plant gene can never turn into an action, a carnivore gene into a plant
 * nor an action of one stimulus into an action that stimulus cannot use: what a lost symbol loses
 * is nothing, because the mutation of the genes around it goes on drawing from the same alphabet.
 */
final class Alphabet {
    /** Actions of a chromosome for no stimulus at all: it has no target, so only moving. */
    private static final Action[] NONE_ACTIONS = {
            Action.TURN_LEFT, Action.TURN_RIGHT, Action.ADVANCE};
    /** Actions of a chromosome for any plant: eating it, walking to it or away from it. */
    private static final Action[] PLANT_ACTIONS = {
            Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
            Action.TURN_RIGHT};
    /** Actions of a chromosome for a yellow plant, the same as for any plant. */
    private static final Action[] YELLOW_ACTIONS = {
            Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
            Action.TURN_RIGHT};
    /** Actions of a chromosome for a green plant, the same as for any plant. */
    private static final Action[] GREEN_ACTIONS = {
            Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
            Action.TURN_RIGHT};
    /** Actions of a chromosome for a blue plant, the same as for any plant. */
    private static final Action[] BLUE_ACTIONS = {
            Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
            Action.TURN_RIGHT};
    /** Actions of a chromosome for meat: eating it, walking to it or away from it. */
    private static final Action[] MEAT_ACTIONS = {
            Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
            Action.TURN_RIGHT};
    /** Actions of a chromosome for another bacterium: splitting and walking to it. */
    private static final Action[] BACTERIUM_ACTIONS = {
            Action.SPLIT, Action.TURN_TO, Action.ADVANCE, Action.TURN_LEFT, Action.TURN_RIGHT};
    /** Actions of a chromosome for one that feeds on plants: attacking it, walking to it or away. */
    private static final Action[] HERBIVORE_ACTIONS = {
            Action.ATTACK, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
            Action.TURN_RIGHT};
    /**
     * Actions of a chromosome for one that feeds on meat: there is nothing to attack, because an
     * attack leaves carnivores alone, so what is left is walking to it or away from it.
     */
    private static final Action[] CARNIVORE_ACTIONS = {
            Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT, Action.TURN_RIGHT};
    /** Actions of a chromosome for no bacterium around: fission is the split with no partner. */
    private static final Action[] ALONE_ACTIONS = {
            Action.SPLIT, Action.ADVANCE, Action.TURN_LEFT, Action.TURN_RIGHT};
    /** The yellow plant of the grid as a gene of the plant chain. */
    static final byte YELLOW = (byte) CellGrid.YELLOW;
    /** The green plant of the grid as a gene of the plant chain. */
    static final byte GREEN = (byte) CellGrid.GREEN;
    /** The blue plant of the grid as a gene of the plant chain. */
    static final byte BLUE = (byte) CellGrid.BLUE;
    /** The gene of a herbivore in the carnivore chain. */
    static final byte HERBIVORE = 0;
    /** The gene of a carnivore in the carnivore chain. */
    static final byte CARNIVORE = 1;
    /** Symbols of the plant chain: one gene per plant of the world, in this order. */
    static final byte[] PLANTS = {YELLOW, GREEN, BLUE};
    /** Symbols of the carnivore chain: the gene of a herbivore and the gene of a carnivore. */
    static final byte[] CARNIVORES = {HERBIVORE, CARNIVORE};

    /** The actions a chromosome of one stimulus can queue, the list of that very stimulus. */
    static Action[] actions(Stimulus stimulus) {
        return switch (stimulus) {
            case PLANT -> PLANT_ACTIONS;
            case YELLOW -> YELLOW_ACTIONS;
            case GREEN -> GREEN_ACTIONS;
            case BLUE -> BLUE_ACTIONS;
            case MEAT -> MEAT_ACTIONS;
            case BACTERIUM -> BACTERIUM_ACTIONS;
            case HERBIVORE -> HERBIVORE_ACTIONS;
            case CARNIVORE -> CARNIVORE_ACTIONS;
            case ALONE -> ALONE_ACTIONS;
            case NONE -> NONE_ACTIONS;
        };
    }

    private Alphabet() {
    }
}
