package evolution;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The bacteria. Every {@link #TICKS_PER_TURN} ticks each of them reads its chromosomes, queues the
 * actions of those whose stimulus holds, and then runs one action per tick. When no chromosome of
 * the turn has anything to do, it runs its default chromosome instead. Energy is the fade of the
 * picture: it falls with time and with every action, rises with every plant eaten and pays the
 * split of a child.
 *
 * <p>The world is closed: the column past the right edge is the first one and the row past the
 * bottom edge is the top one, so a bacterium never finds a wall. Everything that looks around an
 * anchor or steps away from it goes round the edges, and it measures the shorter of the two ways
 * round between two cells.
 */
final class Simulation {
    /** Ticks of one turn: the chromosomes are read at the start and one action runs per tick. */
    private static final int TICKS_PER_TURN = 10;
    /** Ticks between two generations of the background plants, which keep their own clock. */
    private static final int TICKS_PER_GENERATION = 25;
    /** Plant generations grown before the bacteria are put down, so they land on a living world. */
    private static final int PLANT_WARM_UP = 400;
    /** Energy a bacterium spends every turn only by living. */
    private static final int ENERGY_PER_TURN = 2;
    /** Energy the child of a split is born with. */
    private static final int CHILD_ENERGY = 180;
    /** Units of plant life that make one unit of energy, so a plant is worth a few meals. */
    private static final int LIFE_PER_ENERGY = 1;
    /** Cells around the anchor where the stimuli and the food are looked for. */
    private static final int INFLUENCE = 2;
    /** Bacteria the world starts with. */
    private static final int BACTERIA = 200;
    /** Cells tried to find a plant for a bacterium to be born on before taking any cell. */
    private static final int PLANT_TRIES = 5000;
    /** Direction to face for a target, by row and column of the sign of its offsets. */
    private static final Organism.Direction[][] TOWARDS = {
            {Organism.Direction.NW, Organism.Direction.N, Organism.Direction.NE},
            {Organism.Direction.W, null, Organism.Direction.E},
            {Organism.Direction.SW, Organism.Direction.S, Organism.Direction.SE}};

    private final Random random = new Random();
    private final List<Organism> bacteria = new ArrayList<>();
    /** Cell where the last search found what it was looking for. */
    private int targetX;
    private int targetY;
    /** Bacterium the last search found to be the nearest one. */
    private Organism partner;

    void initialize(CellGrid cells) {
        for (int generation = 0; generation < PLANT_WARM_UP; generation++) {
            cells.grow(random);
        }
        Sprite sprite = new SpriteFactory().getBacteria();
        Organism.Direction[] directions = Organism.Direction.values();
        for (int i = 0; i < BACTERIA; i++) {
            Organism bacterium = new Organism(sprite, Genome.random(random));
            bacterium.setDirection(directions[random.nextInt(directions.length)]);
            place(cells, bacterium);
            cells.addOrganism(bacterium);
            bacteria.add(bacterium);
        }
    }

    /**
     * One tick: every {@link #TICKS_PER_TURN} ticks a new turn starts and every tick each
     * bacterium runs one action of the turn.
     */
    void step(CellGrid cells, long iterations) {
        if (iterations % TICKS_PER_GENERATION == 0) {
            cells.grow(random);
        }
        if (iterations % TICKS_PER_TURN == 0) {
            startTurn(cells);
        }
        for (int i = 0; i < bacteria.size(); i++) {
            Organism bacterium = bacteria.get(i);
            if (!act(cells, bacterium)) {
                bacteria.remove(i--);
                cells.removeOrganism(bacterium);
            }
        }
    }

    /**
     * Charges the turn and reads the chromosomes again. A bacterium that finds nothing to sense
     * runs its default chromosome, the one for no stimulus, so it is never left standing still.
     */
    private void startTurn(CellGrid cells) {
        for (int i = 0; i < bacteria.size(); i++) {
            Organism bacterium = bacteria.get(i);
            bacterium.setEnergy(bacterium.getEnergy() - ENERGY_PER_TURN);
            if (bacterium.getEnergy() <= 0) {
                bacteria.remove(i--);
                cells.removeOrganism(bacterium);
                continue;
            }
            bacterium.startTurn();
            boolean queued = false;
            for (Chromosome chromosome : bacterium.getGenome().chromosomes()) {
                if (chromosome != null && find(cells, bacterium, chromosome.getStimulus())) {
                    bacterium.queue(chromosome);
                    queued = true;
                }
            }
            if (!queued) {
                bacterium.queue(bacterium.getGenome().chromosomes()[Stimulus.NONE.ordinal()]);
            }
        }
    }

    /** Runs the next action of the turn and answers whether the bacterium is still alive. */
    private boolean act(CellGrid cells, Organism bacterium) {
        Organism.Step step = bacterium.nextStep();
        if (step == null) {
            return bacterium.getEnergy() > 0;
        }
        switch (step.getAction()) {
            case TURN_TO:
                turn(cells, bacterium, step.getStimulus(), false);
                break;
            case TURN_AWAY:
                turn(cells, bacterium, step.getStimulus(), true);
                break;
            case ADVANCE:
                move(cells, bacterium);
                break;
            case TURN_RIGHT:
                bacterium.setDirection(bacterium.getDirection().rotate());
                break;
            case TURN_LEFT:
                bacterium.setDirection(bacterium.getDirection().antiRotate());
                break;
            case EAT:
                eat(cells, bacterium);
                break;
            case SPLIT:
                if (!split(cells, bacterium)) {
                    return true;        // a split that does not happen costs nothing
                }
                break;
            default:
                break;
        }
        bacterium.setEnergy(bacterium.getEnergy() - step.getAction().getCost());
        return bacterium.getEnergy() > 0;
    }

    /** Faces the target of one stimulus, or the other way round when the action asks for it. */
    private void turn(CellGrid cells, Organism bacterium, Stimulus stimulus, boolean away) {
        if (!find(cells, bacterium, stimulus)) {
            return;
        }
        int dx = sign(bacterium.getX(), targetX, cells.columns()) + 1;
        int dy = sign(bacterium.getY(), targetY, cells.rows()) + 1;
        Organism.Direction towards = TOWARDS[dy][dx];
        if (towards != null) {
            bacterium.setDirection(away ? towards.opposite() : towards);
        }
    }

    /**
     * Eats the plants around the anchor, one roll each: the affinity of the genome is the chance
     * that a plant goes down, so a genome fit for a plant eats most of them and a genome unfit for
     * it leaves them standing. A plant that goes down gives the share of its life the affinity can
     * use, and the cell it leaves empty is the mark the bacterium makes on the world.
     */
    private void eat(CellGrid cells, Organism bacterium) {
        int gain = 0;
        for (int offsetY = -INFLUENCE; offsetY <= INFLUENCE; offsetY++) {
            int y = wrap(bacterium.getY() + offsetY, cells.rows());
            for (int offsetX = -INFLUENCE; offsetX <= INFLUENCE; offsetX++) {
                int x = wrap(bacterium.getX() + offsetX, cells.columns());
                int plant = cells.plantAt(x, y);
                if (plant == 0) {
                    continue;
                }
                float affinity = bacterium.getGenome().affinity(plant);
                if (random.nextFloat() >= affinity) {
                    continue;           // the roll fails: the plant is left for another try
                }
                int life = cells.eat(x, y);
                gain += Math.round(affinity * life / LIFE_PER_ENERGY);
            }
        }
        bacterium.setEnergy(bacterium.getEnergy() + gain);
    }

    /**
     * Splits in two: the child is born next to it, with the genome both parents make together.
     *
     * @return whether the child was born, in which case the split is paid for
     */
    private boolean split(CellGrid cells, Organism bacterium) {
        if (bacterium.getEnergy() <= Action.SPLIT.getCost() || !findBacterium(cells, bacterium)) {
            return false;
        }
        int[] room = freeCell(cells, bacterium);
        Genome genome = bacterium.getGenome().child(partner.getGenome(), random);
        Organism child = new Organism(bacterium.getSprite(), genome);
        child.setDirection(bacterium.getDirection());
        child.setX(room[0]);
        child.setY(room[1]);
        child.setEnergy(CHILD_ENERGY);
        bacteria.add(child);
        cells.addOrganism(child);
        return true;
    }

    /**
     * Looks for the nearest thing one stimulus watches, inside the influence of the anchor and
     * round the edges of the world as well, and leaves the cell found in {@link #targetX} and
     * {@link #targetY}.
     */
    private boolean find(CellGrid cells, Organism bacterium, Stimulus stimulus) {
        if (stimulus == Stimulus.BACTERIUM) {
            return findBacterium(cells, bacterium);
        }
        int closest = Integer.MAX_VALUE;
        boolean found = false;
        for (int offsetY = -INFLUENCE; offsetY <= INFLUENCE; offsetY++) {
            int y = wrap(bacterium.getY() + offsetY, cells.rows());
            for (int offsetX = -INFLUENCE; offsetX <= INFLUENCE; offsetX++) {
                int x = wrap(bacterium.getX() + offsetX, cells.columns());
                int plant = cells.plantAt(x, y);
                if (plant == 0 || (stimulus != Stimulus.PLANT && plant != stimulus.getPlant())) {
                    continue;
                }
                int distance = Math.max(Math.abs(offsetX), Math.abs(offsetY));
                if (distance < closest) {
                    closest = distance;
                    targetX = x;
                    targetY = y;
                    found = true;
                }
            }
        }
        return found;
    }

    /**
     * Looks for the nearest other bacterium, inside the influence, and leaves it in {@link #partner}.
     * Only the cells of the neighbourhood are read, because the grid keeps the organisms grouped by
     * the cell their anchor falls on: the search never walks the bacteria of the whole world.
     */
    private boolean findBacterium(CellGrid cells, Organism bacterium) {
        int closest = Integer.MAX_VALUE;
        boolean found = false;
        for (int offsetY = -INFLUENCE; offsetY <= INFLUENCE; offsetY++) {
            int y = wrap(bacterium.getY() + offsetY, cells.rows());
            for (int offsetX = -INFLUENCE; offsetX <= INFLUENCE; offsetX++) {
                int distance = Math.max(Math.abs(offsetX), Math.abs(offsetY));
                if (distance >= closest) {
                    continue;           // a nearer one is already kept
                }
                List<Organism> near = cells.organismsAt(
                        wrap(bacterium.getX() + offsetX, cells.columns()), y);
                if (near == null) {
                    continue;
                }
                for (int i = 0; i < near.size(); i++) {
                    Organism other = near.get(i);
                    if (other != bacterium) {
                        closest = distance;
                        targetX = other.getX();
                        targetY = other.getY();
                        partner = other;
                        found = true;
                    }
                }
            }
        }
        return found;
    }

    /** Moves a bacterium one cell the way it faces, over the edges of the closed world. */
    private static void move(CellGrid cells, Organism bacterium) {
        int[] step = bacterium.getDirection().move();
        cells.moveOrganism(bacterium, wrap(bacterium.getX() + step[0], cells.columns()),
                wrap(bacterium.getY() + step[1], cells.rows()));
    }

    /** A cell next to the bacterium to be born at: one of the eight around it, picked at random. */
    private int[] freeCell(CellGrid cells, Organism bacterium) {
        Organism.Direction[] directions = Organism.Direction.values();
        int[] step = directions[random.nextInt(directions.length)].move();
        return new int[] {
                wrap(bacterium.getX() + step[0], cells.columns()),
                wrap(bacterium.getY() + step[1], cells.rows())
        };
    }

    /** Puts a bacterium on a plant, chosen at random, so that it is born with something to sense. */
    private void place(CellGrid cells, Organism bacterium) {
        int x = random.nextInt(cells.columns());
        int y = random.nextInt(cells.rows());
        for (int tries = 0; tries < PLANT_TRIES && cells.plantAt(x, y) == 0; tries++) {
            x = random.nextInt(cells.columns());
            y = random.nextInt(cells.rows());
        }
        bacterium.setX(x);
        bacterium.setY(y);
    }

    /**
     * Wraps a row or a column of the closed world: the one past the last is the first, and the one
     * before the first is the last.
     */
    private static int wrap(int cell, int size) {
        int wrapped = cell % size;
        return wrapped < 0 ? wrapped + size : wrapped;
    }

    /**
     * Sign of the step from one row or column of the closed world to another, taken the shorter
     * way round: -1, 0 or 1. A target past the right edge is reached by going right and not by
     * going all the way round, so that a bacterium never turns away from what it is looking for.
     */
    private static int sign(int from, int to, int size) {
        int step = wrap(to - from, size);
        if (step == 0) {
            return 0;
        }
        return step * 2 <= size ? 1 : -1;
    }
}
