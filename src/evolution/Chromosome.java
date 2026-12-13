package evolution;

import java.util.Arrays;
import java.util.Random;

/**
 * One chromosome: the stimulus it watches and the run of actions it queues when that stimulus
 * holds at the start of a turn. Its genes are drawn from the alphabet of a chromosome of its
 * stimulus, the actions that make sense for what it watches — a chromosome for a plant cannot
 * split and one for another bacterium cannot eat — and never from the symbols of a chain of plants
 * or of carnivore genes.
 */
final class Chromosome {
    /** Shortest run of actions a chromosome is born with. */
    private static final int MIN_GENES = 4;
    /** Longest run of actions a chromosome is born with. */
    private static final int MAX_GENES = 8;
    /** An empty run, for a chromosome the other parent does not have. */
    private static final Action[] EMPTY = new Action[0];
    /** Chance, in percent, that one gene of a child becomes another action at random. */
    private static final int MUTATION_PERCENT = 1;

    private final Stimulus stimulus;
    private final Action[] genes;

    Chromosome(Stimulus stimulus, Action[] genes) {
        this.stimulus = stimulus;
        this.genes = genes;
    }

    /** One chromosome of a genome born at random: a random run of random actions of its stimulus. */
    static Chromosome random(Stimulus stimulus, Random random) {
        Action[] all = Alphabet.actions(stimulus);
        Action[] genes = new Action[MIN_GENES + random.nextInt(MAX_GENES - MIN_GENES + 1)];
        for (int i = 0; i < genes.length; i++) {
            genes[i] = all[random.nextInt(all.length)];
        }
        return new Chromosome(stimulus, genes);
    }

    /**
     * One chromosome of a child. The two parents are walked in parallel and one die is thrown on
     * every gene: the dominant one is taken by default, one gene in five comes from the other
     * parent, one in twenty comes from both and one in twenty disappears. A parent that has no gene
     * there gives nothing, so the dice also decide the genes the two runs do not share, which is
     * what keeps the runs from growing without end. A chromosome a parent does not have counts as
     * an empty run, so all its genes go through the same dice. Once the run is built, every gene has
     * {@link #MUTATION_PERCENT} in a hundred of becoming another action at random, whatever it was
     * before, drawn from the alphabet of the actions of the stimulus it watches.
     */
    static Chromosome mix(Chromosome one, Chromosome other, Random random) {
        if (one == null && other == null) {
            return null;
        }
        Stimulus stimulus = one != null ? one.stimulus : other.stimulus;
        Action[] dominant = one == null ? EMPTY : one.genes;
        Action[] far = other == null ? EMPTY : other.genes;
        if (random.nextBoolean()) {
            Action[] swap = dominant;
            dominant = far;
            far = swap;
        }
        Action[] mix = new Action[(dominant.length + far.length) * 2];
        int genes = 0;
        for (int i = 0; i < Math.max(dominant.length, far.length); i++) {
            int die = random.nextInt(100);
            if (die < 70) {
                if (i < dominant.length) {
                    mix[genes++] = dominant[i];
                }
            } else if (die < 90) {
                if (i < far.length) {
                    mix[genes++] = far[i];
                }
            } else if (die < 95) {
                if (i < dominant.length) {
                    mix[genes++] = dominant[i];
                }
                if (i < far.length) {
                    mix[genes++] = far[i];
                }
            }
        }
        if (genes == 0) {
            return null;
        }
        Action[] all = Alphabet.actions(stimulus);
        for (int i = 0; i < genes; i++) {
            if (random.nextInt(100) < MUTATION_PERCENT) {
                mix[i] = all[random.nextInt(all.length)];
            }
        }
        return new Chromosome(stimulus, Arrays.copyOf(mix, genes));
    }

    Stimulus getStimulus() {
        return stimulus;
    }

    int size() {
        return genes.length;
    }

    Action get(int gene) {
        return genes[gene];
    }
}
