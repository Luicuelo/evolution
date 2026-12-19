package evolution;

import java.util.Arrays;
import java.util.Random;

/**
 * What a bacterium is born with: one chromosome per stimulus — empty where the genome has not been
 * given a gene for it yet —, the chain of plant genes it can use and the chain of carnivore genes.
 * No chromosome is ever missing: an empty one queues nothing, but it is there to fill again.
 *
 * <p>Every trait is a chain of genes, and the trait is the share of each symbol in it: the affinity
 * of a plant is the share of that plant in the plant chain, so the three affinities always add up
 * to one, and the share of carnivore is the share of carnivore genes in the carnivore chain, which
 * cuts every plant: half a carnivore uses every plant at half. The chains are inherited with the
 * same dice as the chromosomes, so a chain can lose a symbol: a plant a genome has no gene for is
 * worth nothing to it and a genome with no carnivore gene, or with nothing else, is a pure
 * herbivore or a pure carnivore. The die of the mutation draws the new symbol among every symbol of
 * the alphabet, with four fifths of the weight following the share the chain already has and the rest
 * even, so it is a mix of the even die and the die of the share: no gene is protected, so a symbol
 * the chain has can be lost by this die too, and one it has lost can come back.
 */
final class Genome {
    /** Stimuli a genome is born able to see: a chromosome for a few of them is sorted out. */
    private static final Stimulus[] SENSES = {
            Stimulus.PLANT, Stimulus.YELLOW, Stimulus.GREEN, Stimulus.BLUE, Stimulus.MEAT,
            Stimulus.BACTERIUM, Stimulus.HERBIVORE, Stimulus.PREDATOR, Stimulus.ALONE};
    /** Chromosomes of the senses a genome is born with, out of {@link #SENSES}. */
    private static final int CHROMOSOMES = 5;
    /** Chance, in percent, that one gene of a child goes through the die of the mutation. */
    private static final int MUTATION_PERCENT = 1;
    /**
     * Per cent of the die of the mutation that follows the share the chain already has; the rest of
     * the die is even over the alphabet, so every symbol of the chain can always be drawn.
     */
    private static final int AFFINITY_PERCENT = 80;
    /** Plant genes a genome the world is seeded with is born with, one of them the blue plant. */
    private static final int SEED_PLANTS = 20;
    /** Carnivore genes a genome the world is seeded with is born with, one of them a carnivore. */
    private static final int SEED_CARNIVORES = 11;

    /** One gene per unit of plant, in any order: the affinity of a plant is its share of them. */
    private final byte[] plants;
    /** One gene per unit of carnivore, in any order: the share of carnivore is their share. */
    private final byte[] carnivores;
    /** Fit of the bacterium to a yellow plant, from 0 to 1. */
    private final float yellow;
    /** Fit of the bacterium to a green plant, from 0 to 1. */
    private final float green;
    /** Fit of the bacterium to a blue plant, from 0 to 1. */
    private final float blue;
    /** Share of carnivore, from 0 to 1: a full one uses no plant at all and lives on meat. */
    private final float carnivore;
    /** Chromosome of each stimulus, by its ordinal: empty where it has no gene yet. */
    private final Chromosome[] chromosomes = new Chromosome[Stimulus.values().length];

    private Genome(byte[] plants, byte[] carnivores, Chromosome[] chromosomes) {
        this.plants = plants;
        this.carnivores = carnivores;
        int yellowGenes = 0;
        int greenGenes = 0;
        for (byte gene : plants) {
            if (gene == Alphabet.YELLOW) {
                yellowGenes++;
            } else if (gene == Alphabet.GREEN) {
                greenGenes++;
            }
        }
        this.yellow = yellowGenes / (float) plants.length;
        this.green = greenGenes / (float) plants.length;
        this.blue = (plants.length - yellowGenes - greenGenes) / (float) plants.length;
        int carnivoreGenes = 0;
        for (byte gene : carnivores) {
            carnivoreGenes += gene == Alphabet.CARNIVORE ? 1 : 0;
        }
        this.carnivore = carnivoreGenes / (float) carnivores.length;
        System.arraycopy(chromosomes, 0, this.chromosomes, 0, chromosomes.length);
    }

    /**
     * A genome the world is seeded with, born at random: five of the senses, drawn at random, each
     * with a run of random actions, the run for no stimulus at all, which every genome has, and
     * every other chromosome of the genome empty, so that the traits the seed does not carry can
     * still turn up in it later. A chain of plant genes with a single blue one in twenty, so that a
     * world starts with no lineage fit for the blue plant, and a chain of carnivore genes with a
     * single carnivore one in eleven. Any blue lineage or any carnivore that shows up later has
     * come out of its own mutation and of the selection of the world. Both chains are shuffled
     * afterwards, because their genes are bags of symbols with no place of their own: the order
     * the dice take them in when two chains are mixed must not tie a symbol to one slot.
     */
    static Genome random(Random random) {
        Chromosome[] chromosomes = new Chromosome[Stimulus.values().length];
        for (Stimulus stimulus : Stimulus.values()) {
            chromosomes[stimulus.ordinal()] = Chromosome.empty(stimulus);
        }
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
        byte[] plants = new byte[SEED_PLANTS];
        for (int i = 0; i < SEED_PLANTS - 1; i++) {
            plants[i] = random.nextBoolean() ? Alphabet.YELLOW : Alphabet.GREEN;
        }
        plants[SEED_PLANTS - 1] = Alphabet.BLUE;
        byte[] carnivores = new byte[SEED_CARNIVORES];
        carnivores[SEED_CARNIVORES - 1] = Alphabet.CARNIVORE;
        shuffle(plants, random);
        shuffle(carnivores, random);
        return new Genome(plants, carnivores, chromosomes);
    }

    /** Puts the genes of one chain in a random order, so that no symbol has a slot of its own. */
    private static void shuffle(byte[] genes, Random random) {
        for (int i = genes.length - 1; i > 0; i--) {
            int draw = random.nextInt(i + 1);
            byte swap = genes[i];
            genes[i] = genes[draw];
            genes[draw] = swap;
        }
    }

    /**
     * Genome of a child: one chromosome per stimulus, merged with the one the other parent has, and
     * the two chains of genes merged the same way and with the same dice, so a lineage keeps the
     * share of plant it fits and can move it, a gene at a time, towards the plants that feed it. No
     * chromosome is lost: the one the dice empty is handed on empty, and the default run, which
     * every genome has, is taken from the parent when the mix leaves it with nothing.
     */
    Genome child(Genome mother, Random random) {
        Chromosome[] children = new Chromosome[chromosomes.length];
        for (int i = 0; i < children.length; i++) {
            children[i] = Chromosome.mix(chromosomes[i], mother.chromosomes[i], random);
        }
        int none = Stimulus.NONE.ordinal();
        if (children[none].size() == 0) {
            children[none] = chromosomes[none];    // the default run is never lost
        }
        byte[] plantGenes = mixed(plants, mother.plants, Alphabet.PLANTS, random);
        byte[] carnivoreGenes = mixed(carnivores, mother.carnivores, Alphabet.CARNIVORES, random);
        return new Genome(plantGenes, carnivoreGenes, children);
    }

    /**
     * Merges two chains of genes with the dice of the chromosomes: one of the two parents is drawn
     * once for the whole chain as the dominant one, giving seven genes in ten while the other gives
     * two in ten, one in twenty comes from both and one in twenty disappears, so a chain keeps its
     * length on average and the genes the two runs do not share go through the same dice. Once the
     * chain is built it goes through the die of the mutation, which draws from the alphabet the
     * chain itself uses.
     */
    private static byte[] mixed(byte[] one, byte[] other, byte[] symbols, Random random) {
        byte[] dominant = random.nextBoolean() ? one : other;
        byte[] far = dominant == one ? other : one;
        byte[] mix = new byte[(dominant.length + far.length) * 2];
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
            return dominant.clone();
        }
        mutate(mix, genes, symbols, random);
        return Arrays.copyOf(mix, genes);
    }

    /**
     * Rolls the die of the mutation over a chain already built: {@link #MUTATION_PERCENT} genes in a
     * hundred take a new symbol, and the symbol is drawn among every one of the alphabet with a
     * weight of {@link #AFFINITY_PERCENT} that follows the share the chain already has and the rest
     * even: the even die pulls the chain towards an even share of every symbol, the die of the share
     * leaves it where it is, and this one is the mix of the two. No gene is protected: the last gene
     * of a symbol goes through the die like any other, so a symbol can be lost to it, and the even
     * part can bring back a symbol the chain no longer has.
     */
    private static void mutate(byte[] genes, int length, byte[] symbols, Random random) {
        int[] counts = new int[symbols.length];
        for (int i = 0; i < length; i++) {
            counts[placeOf(genes[i], symbols)]++;
        }
        int even = (100 - AFFINITY_PERCENT) * length;
        int affinity = AFFINITY_PERCENT * symbols.length;
        for (int i = 0; i < length; i++) {
            if (random.nextInt(100) >= MUTATION_PERCENT) {
                continue;
            }
            int taken = placeOf(genes[i], symbols);
            int draw = random.nextInt(100 * symbols.length * length);
            int place = 0;
            while (draw >= even + affinity * counts[place]) {
                draw -= even + affinity * counts[place];
                place++;
            }
            counts[taken]--;
            counts[place]++;
            genes[i] = symbols[place];
        }
    }

    /** Place of a symbol in the alphabet of its chain, which is where its count is kept. */
    private static int placeOf(byte gene, byte[] symbols) {
        for (int i = 0; i < symbols.length; i++) {
            if (symbols[i] == gene) {
                return i;
            }
        }
        throw new IllegalArgumentException("gene out of its alphabet: " + gene);
    }

    /** One slot per stimulus, empty where the genome has no gene for it yet. */
    Chromosome[] chromosomes() {
        return chromosomes;
    }

    /** The plant genes, in the order they were inherited, one per unit of plant. */
    byte[] plants() {
        return plants;
    }

    /** The genes of the carnivore chain, in the order they were inherited, one per unit. */
    byte[] carnivores() {
        return carnivores;
    }

    /**
     * Share of one plant in the chain, from 0 to 1, named by the palette index the grid keeps for
     * its species, before the carnivore cut.
     */
    float share(int plant) {
        return plant == CellGrid.YELLOW ? yellow : plant == CellGrid.GREEN ? green : blue;
    }

    /**
     * How well it uses one plant, named by the palette index the grid keeps for its species, cut by
     * the share of carnivore: half a carnivore uses every plant at half, and a plant it has no gene
     * for it does not use at all.
     */
    float affinity(int plant) {
        return share(plant) * (1 - carnivore);
    }

    /** Share of carnivore, from 0 to 1: the chance of eating meat and of hurting a bacterium. */
    float getCarnivore() {
        return carnivore;
    }

    /** What one gene makes a bacterium do, the energy it costs to run it and the two letters it is written with. */
    enum Action {
        /** Turn towards the target of the stimulus. */
        TURN_TO("TT", 1),
        /** Turn away from it. */
        TURN_AWAY("TA", 1),
        /** Run one cell forward. */
        ADVANCE("AD", 2),
        /** Turn right. */
        TURN_RIGHT("TR", 1),
        /** Turn left. */
        TURN_LEFT("TL", 1),
        /** Eat every plant around. */
        EAT("EA", 15),
        /** Attack every bacterium around: the share of carnivore is the chance of hurting each one. */
        ATTACK("AT", 10),
        /**
         * Split into a child: the young leaves with this plus the attempt, so the two together are
         * what a birth takes from the parent and nothing is made or destroyed.
         */
        SPLIT("SP", 175);

        /** Two letters the action is written with in the detail of the inspector. */
        private final String code;
        /** Energy the action takes away from the bacterium that runs it. */
        private final int cost;

        Action(String code, int cost) {
            this.code = code;
            this.cost = cost;
        }

        /** Two letters the action is written with in the detail of the inspector. */
        String getCode() {
            return code;
        }

        /** Energy the action takes away from the bacterium that runs it. */
        int getCost() {
            return cost;
        }
    }

    /**
     * What a chromosome watches for: a plant, one colour of plant, meat, another bacterium, a
     * herbivore, a predator, or nothing at all. Every one of them is looked for inside the
     * influence of the anchor of the organism that carries it, and each carries the actions a
     * chromosome of it can queue.
     */
    enum Stimulus {
        /** Any plant: eating it, walking to it or away from it. */
        PLANT(0, new Action[] {
                Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
                Action.TURN_RIGHT}),
        /** A yellow plant. */
        YELLOW(CellGrid.YELLOW, new Action[] {
                Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
                Action.TURN_RIGHT}),
        /** A green plant. */
        GREEN(CellGrid.GREEN, new Action[] {
                Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
                Action.TURN_RIGHT}),
        /** A blue plant. */
        BLUE(CellGrid.BLUE, new Action[] {
                Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
                Action.TURN_RIGHT}),
        /** Meat left by a bacterium that died. */
        MEAT(0, new Action[] {
                Action.EAT, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
                Action.TURN_RIGHT}),
        /** Another bacterium: splitting and walking to it. */
        BACTERIUM(0, new Action[] {
                Action.SPLIT, Action.TURN_TO, Action.ADVANCE, Action.TURN_LEFT, Action.TURN_RIGHT}),
        /** Another bacterium that feeds on plants: attacking it, walking to it or away. */
        HERBIVORE(0, new Action[] {
                Action.ATTACK, Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT,
                Action.TURN_RIGHT}),
        /**
         * Another bacterium that hunts: a carnivore that carries enough genes of attack to come out
         * pure red. There is nothing to attack, because an attack leaves carnivores alone, so what
         * is left is walking to it or away from it.
         */
        PREDATOR(0, new Action[] {
                Action.TURN_TO, Action.TURN_AWAY, Action.ADVANCE, Action.TURN_LEFT, Action.TURN_RIGHT}),
        /**
         * No other bacterium within the influence: the stimulus of a bacterium on its own. It watches
         * for an absence, so it has no target cell of its own and a turn towards it does nothing.
         */
        ALONE(0, new Action[] {
                Action.SPLIT, Action.ADVANCE, Action.TURN_LEFT, Action.TURN_RIGHT}),
        /**
         * Nothing at all: the chromosome of the default run. It never has a target, so the only way it
         * runs is when no other chromosome of the turn has anything to do, which keeps a bacterium
         * surrounded by the wrong food from standing still until it starves.
         */
        NONE(0, new Action[] {
                Action.TURN_LEFT, Action.TURN_RIGHT, Action.ADVANCE});

        /** Species of plant it watches, as the palette index the grid uses, or 0 for none. */
        private final int plant;
        /** Actions a chromosome of this stimulus can queue. */
        private final Action[] actions;

        Stimulus(int plant, Action[] actions) {
            this.plant = plant;
            this.actions = actions;
        }

        /** Species of plant it watches, or 0 when it watches none. */
        int getPlant() {
            return plant;
        }

        /** Actions a chromosome of this stimulus can queue. */
        Action[] getActions() {
            return actions;
        }
    }

    /**
     * The symbols a gene can take, one alphabet for each chain: the plants of the plant chain and
     * the genes of the carnivore chain, while the actions of a chromosome are carried by each
     * stimulus. A gene is born and mutates only within the alphabet of its own place, so a plant
     * gene can never turn into an action, a carnivore gene into a plant nor an action of one
     * stimulus into an action that stimulus cannot use: what a lost symbol loses is nothing,
     * because the mutation of the genes around it goes on drawing from the same alphabet.
     */
    static final class Alphabet {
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

        private Alphabet() {
        }
    }
}
