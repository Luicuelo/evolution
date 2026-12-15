package evolution;

import java.util.Arrays;
import java.util.Random;

import evolution.Genome.Action;
import evolution.Genome.Stimulus;

/**
 * One chromosome: the stimulus it watches and the run of actions it queues when that stimulus
 * holds at the start of a turn. Its genes are drawn from the alphabet of a chromosome of its
 * stimulus, the actions that make sense for what it watches — a chromosome for a plant cannot
 * split and one for another bacterium cannot eat — and never from the symbols of a chain of plants
 * or of carnivore genes. A chromosome with no genes at all is still a chromosome: it queues
 * nothing, and it can fill again by mutation.
 */
final class Chromosome {
    /** Shortest run of actions a chromosome is born with. */
    private static final int MIN_GENES = 4;
    /** Longest run of actions a chromosome is born with. */
    private static final int MAX_GENES = 8;
    /** An empty run: a chromosome nobody has given a gene to yet, which queues nothing. */
    private static final Action[] EMPTY = new Action[0];
    /** Chance, in percent, that one gene of a child becomes another action at random. */
    private static final int MUTATION_PERCENT = 1;
    /**
     * Chance, in percent, that a chromosome the dice leave empty is born with one random action of
     * its alphabet. Without it an emptied chromosome is a dead end — the genes it can have are the
     * ones its parents gave it —, so a trait a lineage had lost could never come back.
     */
    private static final int BIRTH_PERCENT = 1;

    private final Stimulus stimulus;
    private final Action[] genes;

    Chromosome(Stimulus stimulus, Action[] genes) {
        this.stimulus = stimulus;
        this.genes = genes;
    }

    /** One chromosome of a genome born at random: a random run of random actions of its stimulus. */
    static Chromosome random(Stimulus stimulus, Random random) {
        Action[] all = stimulus.getActions();
        Action[] genes = new Action[MIN_GENES + random.nextInt(MAX_GENES - MIN_GENES + 1)];
        for (int i = 0; i < genes.length; i++) {
            genes[i] = all[random.nextInt(all.length)];
        }
        return new Chromosome(stimulus, genes);
    }

    /** A chromosome with no genes yet: the stimulus it watches and nothing to queue. */
    static Chromosome empty(Stimulus stimulus) {
        return new Chromosome(stimulus, EMPTY);
    }

    /**
     * One chromosome of a child. The two parents are walked in parallel and one die is thrown on
     * every gene: the dominant one is taken by default, one gene in five comes from the other
     * parent, one in twenty comes from both and one in twenty disappears. A run only one parent has
     * goes through the same dice, which is what keeps the runs from growing without end.
     *
     * <p>The chromosome itself is never lost, not even when the dice take every gene: it is handed
     * on empty, and an empty run is born with one random gene of its alphabet {@link #BIRTH_PERCENT}
     * times in a hundred, so a chromosome a lineage had emptied can fill again. Once the run is
     * built, every gene has {@link #MUTATION_PERCENT} in a hundred of becoming another action at
     * random, whatever it was before, drawn from the alphabet of the actions of the stimulus it
     * watches.
     */
    static Chromosome mix(Chromosome one, Chromosome other, Random random) {
        Action[] dominant = one.genes;
        Action[] far = other.genes;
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
            return new Chromosome(one.stimulus, born(one.stimulus, random));
        }
        Action[] all = one.stimulus.getActions();
        for (int i = 0; i < genes; i++) {
            if (random.nextInt(100) < MUTATION_PERCENT) {
                mix[i] = all[random.nextInt(all.length)];
            }
        }
        return new Chromosome(one.stimulus, Arrays.copyOf(mix, genes));
    }

    /**
     * The genes a chromosome the dice left empty is born with: usually none, but one action of its
     * alphabet at random {@link #BIRTH_PERCENT} times in a hundred, so that a chromosome that has
     * lost every gene is not a dead end and a trait a lineage lost can still turn up in it.
     */
    private static Action[] born(Stimulus stimulus, Random random) {
        if (random.nextInt(100) >= BIRTH_PERCENT) {
            return EMPTY;
        }
        Action[] all = stimulus.getActions();
        return new Action[] {all[random.nextInt(all.length)]};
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
