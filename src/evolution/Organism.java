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
        N, NE, E, SE, S, SW, W, NW;

        /** The direction that points the other way. */
        Direction opposite() {
            Direction[] all = values();
            return all[(ordinal() + all.length / 2) % all.length];
        }

        /** The direction one turn clockwise from this one. */
        Direction rotate() {
            Direction[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        /** The direction one turn anticlockwise from this one. */
        Direction antiRotate() {
            Direction[] all = values();
            return all[(ordinal() + all.length - 1) % all.length];
        }

        /** Cells one step along this direction moves, the horizontal one first. */
        int[] move() {
            int dx = 0;
            int dy = 0;
            switch (this) {
                case N:
                    dy = -1;
                    break;
                case NE:
                    dx = 1;
                    dy = -1;
                    break;
                case E:
                    dx = 1;
                    break;
                case SE:
                    dx = 1;
                    dy = 1;
                    break;
                case S:
                    dy = 1;
                    break;
                case SW:
                    dx = -1;
                    dy = 1;
                    break;
                case W:
                    dx = -1;
                    break;
                case NW:
                    dx = -1;
                    dy = -1;
                    break;
                default:
                    break;
            }
            return new int[] {dx, dy};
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

    Organism(Sprite sprite, Genome genome) {
        this.sprite = sprite;
        this.genome = genome;
        this.color = color(genome);
    }

    /** Colour of the bacterium: the three plants mixed in the share its genome can use each one. */
    private static byte[] color(Genome genome) {
        byte[] yellow = WorldRenderer.Palette.MATRIX[WorldRenderer.Palette.YELLOW.getIndex()];
        byte[] green = WorldRenderer.Palette.MATRIX[WorldRenderer.Palette.LIME.getIndex()];
        byte[] blue = WorldRenderer.Palette.MATRIX[WorldRenderer.Palette.BLUE.getIndex()];
        byte[] color = new byte[WorldRenderer.BYTES_PER_PIXEL];
        for (int channel = 0; channel < 3; channel++) {
            color[channel] = (byte) Math.round((yellow[channel] & 0xFF) * genome.getYellow()
                    + (green[channel] & 0xFF) * genome.getGreen()
                    + (blue[channel] & 0xFF) * genome.getBlue());
        }
        color[3] = (byte) 0xFF;
        return color;
    }

    Sprite getSprite() {
        return sprite;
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
