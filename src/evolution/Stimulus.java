package evolution;

/**
 * What a chromosome watches for: a plant, one colour of plant, meat, another bacterium, the kind
 * of bacterium it is, or nothing at all. Every one of them is looked for inside the influence of
 * the anchor of the organism that carries it.
 */
enum Stimulus {
    /** Any plant. */
    PLANT(0),
    /** A yellow plant. */
    YELLOW(CellGrid.YELLOW),
    /** A green plant. */
    GREEN(CellGrid.GREEN),
    /** A blue plant. */
    BLUE(CellGrid.BLUE),
    /** Meat left by a bacterium that died. */
    MEAT(0),
    /** Another bacterium. */
    BACTERIUM(0),
    /** Another bacterium that feeds on plants. */
    HERBIVORE(0),
    /** Another bacterium that feeds on meat. */
    CARNIVORE(0),
    /**
     * No other bacterium within the influence: the stimulus of a bacterium on its own. It watches
     * for an absence, so it has no target cell of its own and a turn towards it does nothing.
     */
    ALONE(0),
    /**
     * Nothing at all: the chromosome of the default run. It never has a target, so the only way it
     * runs is when no other chromosome of the turn has anything to do, which keeps a bacterium
     * surrounded by the wrong food from standing still until it starves.
     */
    NONE(0);

    /** Species of plant it watches, as the palette index the grid uses, or 0 for none. */
    private final int plant;

    Stimulus(int plant) {
        this.plant = plant;
    }

    /** Species of plant it watches, or 0 when it watches none. */
    int getPlant() {
        return plant;
    }
}
