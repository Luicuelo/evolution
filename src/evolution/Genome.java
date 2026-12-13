package evolution;

import java.util.Random;

/**
 * What a bacterium is born with: a chromosome for some of the stimuli, one of them always for no
 * stimulus at all, and how well it uses each plant. One chromosome per stimulus at most, and the
 * three affinities always add up to one.
 */
final class Genome {
    /** Stimuli a genome is born able to see: a chromosome for a few of them is sorted out. */
    private static final Stimulus[] SENSES = {
            Stimulus.PLANT, Stimulus.YELLOW, Stimulus.GREEN, Stimulus.BLUE, Stimulus.BACTERIUM};
    /** Chromosomes of the senses a genome is born with, out of {@link #SENSES}. */
    private static final int CHROMOSOMES = 4;
    /** Chance, in percent, that one affinity of a child moves a step away from the one it copies. */
    private static final int MUTATION_PERCENT = 5;
    /** Size of that step, before the three affinities are made to add up to one again. */
    private static final float MUTATION_STEP = 0.05f;
    /**
     * Share of the three affinities that never goes away, so that no plant at all is useless to a
     * genome and no affinity can reach zero.
     */
    private static final float MIN_AFFINITY = 0.05f;

    /** Fit of the bacterium to a yellow plant, from 0 to 1. */
    private final float yellow;
    /** Fit of the bacterium to a green plant, from 0 to 1. */
    private final float green;
    /** Fit of the bacterium to a blue plant, from 0 to 1. */
    private final float blue;
    /** Chromosome of each stimulus, by its ordinal; null where there is none. */
    private final Chromosome[] chromosomes = new Chromosome[Stimulus.values().length];

    private Genome(float yellow, float green, float blue, Chromosome[] chromosomes) {
        this.yellow = yellow;
        this.green = green;
        this.blue = blue;
        System.arraycopy(chromosomes, 0, this.chromosomes, 0, chromosomes.length);
    }

    /**
     * A genome born at random: a few of the senses, each with a random run of actions, the run for
     * no stimulus at all, which every genome has, and three affinities sorted so that they add up
     * to one.
     */
    static Genome random(Random random) {
        Chromosome[] chromosomes = new Chromosome[Stimulus.values().length];
        Stimulus[] senses = SENSES.clone();
        for (int i = senses.length - 1; i > 0; i--) {
            int draw = random.nextInt(i + 1);
            Stimulus swap = senses[i];
            senses[i] = senses[draw];
            senses[draw] = swap;
        }
        for (int i = 0; i < CHROMOSOMES; i++) {
            chromosomes[senses[i].ordinal()] = Chromosome.random(senses[i], random);
        }
        // The default run is never missing: it is what a bacterium does when nothing is around.
        chromosomes[Stimulus.NONE.ordinal()] = Chromosome.random(Stimulus.NONE, random);
        float[] affinities = kept(randomAffinities(random));
        return new Genome(affinities[0], affinities[1], affinities[2], chromosomes);
    }

    /** Three affinities drawn at random that add up to one. */
    private static float[] randomAffinities(Random random) {
        float yellow = random.nextFloat();
        float green = random.nextFloat();
        if (yellow + green > 1) {
            yellow = 1 - yellow;
            green = 1 - green;
        }
        return new float[] {yellow, green, Math.max(0, 1 - yellow - green)};
    }

    /**
     * Genome of a child: one chromosome per stimulus, merged with the one the other parent has,
     * and the affinities of one of the two parents, taken whole, so that a lineage that fits a
     * patch of plants keeps its fit. One child in twenty moves one of the three a small step up
     * or down and scales the three back to one, which is what lets a lineage drift towards the
     * plants that feed it. A share of every affinity is kept, so no plant is worthless.
     */
    Genome child(Genome mother, Random random) {
        Chromosome[] children = new Chromosome[chromosomes.length];
        for (int i = 0; i < children.length; i++) {
            children[i] = Chromosome.mix(chromosomes[i], mother.chromosomes[i], random);
        }
        int none = Stimulus.NONE.ordinal();
        if (children[none] == null) {
            children[none] = chromosomes[none];    // the default run is never lost
        }
        Genome parent = random.nextBoolean() ? this : mother;
        float[] affinities = kept(
                mutated(new float[] {parent.yellow, parent.green, parent.blue}, random));
        return new Genome(affinities[0], affinities[1], affinities[2], children);
    }

    /**
     * The three affinities with a share kept for every plant: none below {@link #MIN_AFFINITY}
     * and the three still adding up to one.
     */
    private static float[] kept(float[] affinities) {
        float rest = 0;
        for (float affinity : affinities) {
            rest += Math.max(0, affinity - MIN_AFFINITY);
        }
        float spare = 1 - 3 * MIN_AFFINITY;
        for (int i = 0; i < affinities.length; i++) {
            affinities[i] = rest == 0
                    ? 1 / 3f
                    : MIN_AFFINITY + spare * Math.max(0, affinities[i] - MIN_AFFINITY) / rest;
        }
        return affinities;
    }

    /**
     * Three affinities taken from a parent, sometimes with one of them moved {@link #MUTATION_STEP}
     * up or down and the rest scaled so that the three add up to one again.
     */
    private static float[] mutated(float[] affinities, Random random) {
        if (random.nextInt(100) >= MUTATION_PERCENT) {
            return affinities;
        }
        int moved = random.nextInt(3);
        float step = random.nextBoolean() ? MUTATION_STEP : -MUTATION_STEP;
        affinities[moved] = Math.max(0, affinities[moved] + step);
        float total = affinities[0] + affinities[1] + affinities[2];
        for (int i = 0; i < affinities.length; i++) {
            affinities[i] /= total;
        }
        return affinities;
    }

    /** Chromosomes it has, one slot per stimulus, null where there is none. */
    Chromosome[] chromosomes() {
        return chromosomes;
    }

    /** How well it uses one plant, named by the palette index the grid keeps for its species. */
    float affinity(int plant) {
        return plant == CellGrid.YELLOW ? yellow : plant == CellGrid.GREEN ? green : blue;
    }

    float getYellow() {
        return yellow;
    }

    float getGreen() {
        return green;
    }

    float getBlue() {
        return blue;
    }
}
