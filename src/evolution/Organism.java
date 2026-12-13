package evolution;

import java.util.ArrayList;
import java.util.List;

/**
 * One bacterium: where it is, which way it faces, how much energy it has left, the genome it acts
 * with and the picture that draws it. The picture is shared with every bacterium that looks the
 * same, so all the state that changes lives here and none of it is copied per organism.
 */
final class Organism {

    /** The eight ways an organism can face, listed clockwise from north. */
    enum Direction {
        N(0, -1), NE(1, -1), E(1, 0), SE(1, 1), S(0, 1), SW(-1, 1), W(-1, 0), NW(-1, -1);

        /** The eight directions once, so that a turn never copies the array. */
        private static final Direction[] ALL = values();

        /** Cells one step along this direction moves, the horizontal one first. */
        private final int dx;
        private final int dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        /** The direction that points the other way. */
        Direction opposite() {
            return ALL[(ordinal() + ALL.length / 2) % ALL.length];
        }

        /** The direction one turn clockwise from this one. */
        Direction rotate() {
            return ALL[(ordinal() + 1) % ALL.length];
        }

        /** The direction one turn anticlockwise from this one. */
        Direction antiRotate() {
            return ALL[(ordinal() + ALL.length - 1) % ALL.length];
        }

        /** Cells one step along this direction moves, the horizontal one. */
        int dx() {
            return dx;
        }

        /** Cells one step along this direction moves, the vertical one. */
        int dy() {
            return dy;
        }
    }

    /** One action of the turn and the stimulus of the chromosome that queued it. */
    static final class Step {
        private final Action action;
        private final Stimulus stimulus;

        Step(Action action, Stimulus stimulus) {
            this.action = action;
            this.stimulus = stimulus;
        }

        Action getAction() {
            return action;
        }

        Stimulus getStimulus() {
            return stimulus;
        }
    }

    /** Picture that draws it, the same instance for every bacterium of its kind. */
    private final Sprite sprite;

    /** Number the world gave it when it was born: every bacterium has its own, from one up. */
    private final long id;

    /**
     * Numbers of the two parents its genome was mixed from: the bacterium that split and the
     * partner it split with. A bacterium born by fission is its own two parents; one the world was
     * seeded with has none and carries zero in both.
     */
    private final long father;
    private final long mother;

    /** What it is born with: the chromosomes it reads and the plants it can use. */
    private final Genome genome;

    /** Colour it paints itself with, mixed from the affinities of its genome, in BGRA. */
    private final byte[] color;

    /** Cell it is anchored to: the centre of the picture, not the cells the picture covers. */
    private int x;
    private int y;

    /** Direction it faces, which picks the frame painted. */
    private Direction direction = Direction.N;

    /**
     * Energy left, from 0 to {@link CellGrid#MAX_INTENSITY}. It is the fade of the picture: the
     * frames are never rewritten for it, only the share of their intensities that gets painted.
     */
    private int energy = CellGrid.MAX_INTENSITY;

    /** Actions the turn still has to run, in the order their chromosomes were read. */
    private final List<Step> steps = new ArrayList<>();
    /** First action of the turn that has not run yet. */
    private int next;
    /**
     * Actions of the queue that run in every tick. A genome that queues more actions than a tick
     * has room for runs several per tick, so the whole queue is run before the turn ends.
     */
    private int actionsPerTick = 1;

    Organism(Sprite sprite, Genome genome, long id, long father, long mother) {
        this.sprite = sprite;
        this.genome = genome;
        this.id = id;
        this.father = father;
        this.mother = mother;
        this.color = color(genome);
    }

    /**
     * Colour of the bacterium, channel by channel from the plants it can use: the yellow plant
     * paints the red channel and the green one as well, because that is what yellow is made of,
     * the green plant paints green and the blue plant blue. The meat shares the red channel of the
     * yellow plant, so a bacterium that lives on meat comes out red and one fit for nothing dark.
     */
    private static byte[] color(Genome genome) {
        byte[] color = new byte[CellGrid.BYTES_PER_PIXEL];
        float yellow = genome.affinity(CellGrid.YELLOW);
        color[0] = (byte) Math.round(CellGrid.MAX_INTENSITY * genome.affinity(CellGrid.BLUE));
        color[1] = (byte) Math.round(CellGrid.MAX_INTENSITY
                * (yellow + genome.affinity(CellGrid.GREEN)));
        color[2] = (byte) Math.round(CellGrid.MAX_INTENSITY * (yellow + genome.getCarnivore()));
        color[3] = (byte) 0xFF;
        return color;
    }

    Sprite getSprite() {
        return sprite;
    }

    /** Number the world gave it when it was born: the one the inspector shows and follows. */
    long getId() {
        return id;
    }

    /** Number of the bacterium that split to make it, or zero if the world was seeded with it. */
    long getFather() {
        return father;
    }

    /** Number of the partner its other half came from, or zero if it had no parents. */
    long getMother() {
        return mother;
    }

    Genome getGenome() {
        return genome;
    }

    /** Colour of the bacterium in BGRA, ready to be stamped into the framebuffer. */
    byte[] getColor() {
        return color;
    }

    int getX() {
        return x;
    }

    int getY() {
        return y;
    }

    void setX(int x) {
        this.x = x;
    }

    void setY(int y) {
        this.y = y;
    }

    Direction getDirection() {
        return direction;
    }

    void setDirection(Direction direction) {
        this.direction = direction;
    }

    /** Grid column where column 0 of the frame falls. */
    int left() {
        return x - sprite.getWidth() / 2;
    }

    /** Grid row where row 0 of the frame falls. */
    int top() {
        return y - sprite.getHeight() / 2;
    }

    /** Energy left, from 0 to {@link CellGrid#MAX_INTENSITY}. */
    int getEnergy() {
        return energy;
    }

    /** Sets the energy, kept between nothing and {@link CellGrid#MAX_INTENSITY}. */
    void setEnergy(int energy) {
        this.energy = Math.max(0, Math.min(CellGrid.MAX_INTENSITY, energy));
    }

    /** Forgets the actions of the turn: the chromosomes are read again at its start. */
    void startTurn() {
        steps.clear();
        next = 0;
        actionsPerTick = 1;
    }

    /**
     * Shares the queue of the turn among its ticks: as many actions per tick as needed for the
     * whole queue to run before the turn ends.
     *
     * @param ticks ticks one turn has
     */
    void shareTurn(int ticks) {
        actionsPerTick = Math.max(1, (steps.size() + ticks - 1) / ticks);
    }

    /** Actions of the queue that run in every tick of the turn. */
    int getActionsPerTick() {
        return actionsPerTick;
    }

    /** Queues every action of one chromosome whose stimulus holds. */
    void queue(Chromosome chromosome) {
        for (int gene = 0; gene < chromosome.size(); gene++) {
            steps.add(new Step(chromosome.get(gene), chromosome.getStimulus()));
        }
    }

    /** Next action of the turn, or null when the turn has none left. */
    Step nextStep() {
        return next < steps.size() ? steps.get(next++) : null;
    }
}
