package evolution;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import evolution.Genome.Action;
import evolution.Genome.Stimulus;

/**
 * The bacteria. Every {@link #TICKS_PER_TURN} ticks each of them reads its chromosomes, queues the
 * actions of those whose stimulus holds, and then runs one action per tick. When no chromosome of
 * the turn has anything to do, it runs its default chromosome instead. Energy is the fade of the
 * picture: it falls with time and with every action, rises with every plant or piece of meat eaten,
 * and pays every split attempt and the 175 of the division, which with the 5 of the attempt is
 * what the child is born with, so a birth neither makes nor destroys energy. A bacterium that
 * splits with little to spare comes out of it with a single point and dies on the next turn
 * charge, which is the price of the child and not a bug. With a neighbour it splits sexually; on
 * its own it can still split by fission, rarely, being its own two parents. A bacterium that dies
 * leaves meat where it was anchored.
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
    /**
     * Energy the child of a split is born with: the 175 of the division plus the 5 of the attempt,
     * so what the parent paid to try is not lost but handed to the child and a birth neither makes
     * nor destroys energy.
     */
    private static final int CHILD_ENERGY = 180;
    /** Units of life that make one unit of energy, so a plant is worth a few meals. */
    private static final int LIFE_PER_ENERGY = 1;
    /**
     * Energy a cell of plant gives for every unit of the life the genome can use, over the unit of
     * {@link #LIFE_PER_ENERGY}: five per cent more, so that a world has a little more to eat
     * before the first corpse and the bacteria take less to get going.
     */
    private static final float PLANT_WORTH = 1.05f;
    /**
     * Share of the life of meat that turns into energy when a bacterium eats it. A mouthful of one
     * cell of 127 life gives 152, over the 133 a grown plant gives to a genome fit for it, so a
     * herbivore that comes across a corpse eats well and a carnivore eats better on meat than on
     * the plants it gives up. What a dead one leaves is not fixed: the cells carry half the life of
     * a plant less the share of carnivore of the dead bacterium, so a corpse of four cells of a
     * herbivore is worth 580 and the single cell of a carnivore at half is worth 77, and the corpse
     * of a pure carnivore is worth nothing at all. That is what stops a world of carnivores: the
     * more of them there are, the less there is to eat on their own dead. It was 1.4 and it is 1.2
     * since 2026-12-16.
     */
    private static final float MEAT_WORTH = 1.2f;
    /** Energy an attack takes away from each bacterium it hurts. */
    private static final int ATTACK_DAMAGE = 120;
    /**
     * Cells around the anchor where the plants and the meat are looked for, as food and as
     * stimuli, and where an attack reaches: five by five cells.
     */
    private static final int FOOD_INFLUENCE = 2;
    /**
     * Cells around the anchor where a stimulus that watches bacteria is looked for, being alone
     * included: nine by nine cells. It was two and it is four since 2026-12-19.
     */
    private static final int BACTERIUM_INFLUENCE = 4;
    /**
     * Share of carnivore from which a bacterium counts as a carnivore and not a herbivore, which
     * also decides whose corpse is the small one and whom an attack leaves alone. It is four and a
     * half tenths since 2026-12-19, where it was half for a pass the same day and four tenths
     * before that: the bar decides how wide the carnivore side of the divide is, so the ones
     * between the two bars pair with them and are no longer hurt by an attack, at the price of
     * leaving the small corpse of one cell instead of the four of a herbivore.
     */
    static final float CARNIVORE_SHARE = 0.45f;
    /**
     * Chance, in percent, that a bacterium with no partner splits on its own: fission is rare, so
     * a lonely lineage grows slowly instead of exploding. It was one and it is two since
     * 2026-12-14, because the one was not enough to bring the carnivores back: a lone lineage of
     * fifteen tries a turn comes off about one turn in seven at one and about one in four at two.
     */
    private static final int FISSION_PERCENT = 2;
    /**
     * Energy a split attempt takes away, whatever comes of it: a third of a mouthful. A split is
     * tried once per gene that queues it, so without this the extra attempts of a long run of
     * splits cost nothing and every one of them is another free die of fission; with it, a genome
     * pays for the attempts it makes and not only for the child it gets. It was eight and before
     * that fifteen, and it is five because a lone carnivore has no partner and only splits by
     * fission, so it pays many attempts that come to nothing: at five a full bacterium fits
     * fifteen tries in a turn.
     */
    private static final int ATTEMPT_COST = 5;
    /** Share of the cost of an advance that a flagellated bacterium pays: a fifth less. */
    private static final float FLAGELLUM_MOVE_SHARE = 0.8f;
    /** Share of the energy of a meal that a flagellated bacterium gets: a fifth less. */
    private static final float FLAGELLUM_EAT_SHARE = 0.8f;
    /** Share of the living cost that a flagellated bacterium pays: a fifth less. */
    private static final float FLAGELLUM_LIVING_SHARE = 0.8f;
    /** Bacteria the world starts with. */
    private static final int BACTERIA = 200;
    /** Cells tried to find a plant for a bacterium to be born on before taking any cell. */
    private static final int PLANT_TRIES = 5000;
    /** Direction to face for a target, by row and column of the sign of its offsets. */
    private static final Organism.Direction[][] TOWARDS = {
            {Organism.Direction.NW, Organism.Direction.N, Organism.Direction.NE},
            {Organism.Direction.W, null, Organism.Direction.E},
            {Organism.Direction.SW, Organism.Direction.S, Organism.Direction.SE}};
    /**
     * Order the chromosomes are read at the start of a turn: the specific plants — yellow, green
     * and blue — first, then any plant, and the rest in the order of their ordinals. So when a
     * genome carries both the chromosome of a colour and the one of any plant, the actions of the
     * colour are queued first and reach the food before the ones of any plant.
     */
    private static final Stimulus[] READING = {
            Stimulus.YELLOW, Stimulus.GREEN, Stimulus.BLUE, Stimulus.PLANT,
            Stimulus.MEAT, Stimulus.BACTERIUM, Stimulus.HERBIVORE, Stimulus.PREDATOR,
            Stimulus.ALONE, Stimulus.NONE};

    private final Random random;
    private final SpriteFactory sprites = new SpriteFactory();
    private final List<Organism> bacteria = new ArrayList<>();
    /** Children born since the world started: over the population, the turns the world has taken. */
    private long births;
    /** Number the next bacterium will get: every creature of the world has one of its own. */
    private long nextId = 1;
    /** Sums of the share of blue plant and of carnivore of the living bacteria, kept up to date. */
    private double sumBlue;
    private double sumCarnivore;
    /**
     * Sums of genes of every action of every stimulus of the living bacteria, kept apart by kind:
     * added when a bacterium is born and taken away when it dies, so that the mean genome of a kind
     * is read by dividing what the sums hold and the living ones are never walked for it.
     */
    private final int[][][] geneSums =
            new int[Kind.values().length][Stimulus.values().length][Action.values().length];
    /** Sums of the share of blue plant and of carnivore of every child ever born. */
    private double bornBlue;
    private double bornCarnivore;
    /** Cell of the nearest target found by {@link #find}, kept here so that a search does not allocate. */
    private int targetX;
    private int targetY;

    /**
     * @param random the one source of chance of the simulation, injected so that a run can be
     *               seeded and repeated
     */
    Simulation(Random random) {
        this.random = random;
    }

    void initialize(CellGrid cells) {
        for (int generation = 0; generation < PLANT_WARM_UP; generation++) {
            cells.grow(random);
        }
        Sprite sprite = sprites.getBacteria();
        Organism.Direction[] directions = Organism.Direction.values();
        for (int i = 0; i < BACTERIA; i++) {
            Organism bacterium = new Organism(sprite, sprites.getFlagellum(),
                    Genome.random(random), nextId++, 0, 0);
            bacterium.setDirection(directions[random.nextInt(directions.length)]);
            place(cells, bacterium);
            cells.addOrganism(bacterium);
            bacteria.add(bacterium);
            count(bacterium);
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
                uncount(bacterium);
                dropMeat(cells, bacterium);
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
            float living = ENERGY_PER_TURN;
            if (bacterium.isFlagellated()) {
                living *= FLAGELLUM_LIVING_SHARE;
            }
            bacterium.setEnergy(bacterium.getEnergy() - living);
            if (bacterium.getEnergy() <= 0) {
                bacteria.remove(i--);
                cells.removeOrganism(bacterium);
                uncount(bacterium);
                dropMeat(cells, bacterium);
                continue;
            }
            bacterium.startTurn();
            boolean queued = false;
            Chromosome[] chromosomes = bacterium.getGenome().chromosomes();
            for (Stimulus stimulus : READING) {
                Chromosome chromosome = chromosomes[stimulus.ordinal()];
                // An empty chromosome queues nothing, so it is not a turn either: the default run,
                // and not a bacterium standing still, is what a genome with no gene for what it
                // sees falls back on.
                if (chromosome.size() > 0
                        && senses(cells, bacterium, stimulus)) {
                    bacterium.queue(chromosome);
                    queued = true;
                }
            }
            if (!queued) {
                bacterium.queue(bacterium.getGenome().chromosomes()[Stimulus.NONE.ordinal()]);
            }
            bacterium.shareTurn(TICKS_PER_TURN);
        }
    }

    /**
     * Leaves the meat of a bacterium that just died: four cells for a herbivore and one for a
     * carnivore, every cell with half the life of a plant less the share of carnivore of the dead
     * one, so that a world of carnivores runs out of food on its own corpses. A cell that already
     * holds meat keeps the greater of the two lives, so a corpse never lowers the meat that was
     * there.
     */
    private static void dropMeat(CellGrid cells, Organism bacterium) {
        float carnivore = bacterium.getGenome().getCarnivore();
        int side = carnivore >= CARNIVORE_SHARE ? 1 : 2;
        int life = Math.round(CellGrid.MAX_INTENSITY / 2 * (1 - carnivore));
        cells.dropMeat(bacterium.getX(), bacterium.getY(), side, life);
    }

    /**
     * Runs the actions of the tick and answers whether the bacterium is still alive. A bacterium
     * whose genome queues more actions than a turn has ticks runs several of them per tick, so
     * that the whole queue of the turn is run before the turn ends.
     */
    private boolean act(CellGrid cells, Organism bacterium) {
        int actions = bacterium.getActionsPerTick();
        for (int done = 0; done < actions; done++) {
            if (!run(cells, bacterium)) {
                return false;
            }
        }
        return true;
    }

    /** Runs one action of the turn and answers whether the bacterium is still alive. */
    private boolean run(CellGrid cells, Organism bacterium) {
        if (bacterium.getEnergy() <= 0) {
            return false;               // an attack may have left it with nothing to act with
        }
        Organism.Step step = bacterium.nextStep();
        if (step == null) {
            return true;                // the queue of the turn is over: nothing left to do
        }
        switch (step.getAction()) {
            case TURN_TO -> turn(cells, bacterium, step.getStimulus(), false);
            case TURN_AWAY -> turn(cells, bacterium, step.getStimulus(), true);
            case ADVANCE -> move(cells, bacterium);
            case TURN_RIGHT -> bacterium.setDirection(bacterium.getDirection().rotate());
            case TURN_LEFT -> bacterium.setDirection(bacterium.getDirection().antiRotate());
            case EAT -> eat(cells, bacterium);
            case ATTACK -> {
                if (!attack(cells, bacterium)) {
                    return true;        // an attack with nothing to hurt costs nothing
                }
            }
            case SPLIT -> {
                if (!split(cells, bacterium)) {
                    return true;        // an attempt that comes to nothing is paid inside split
                }
            }
        }
        float cost = step.getAction().getCost();
        if (step.getAction() == Action.ADVANCE && bacterium.isFlagellated()) {
            cost *= FLAGELLUM_MOVE_SHARE;
        }
        bacterium.setEnergy(bacterium.getEnergy() - cost);
        return bacterium.getEnergy() > 0;
    }

    /** Faces the target of one stimulus, or the other way round when the action asks for it. */
    private void turn(CellGrid cells, Organism bacterium, Stimulus stimulus, boolean away) {
        if (stimulus == Stimulus.ALONE) {
            return;                 // there is no target to face: it only holds when nobody is around
        }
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
     * Eats the plants and the meat around the anchor, one roll each: the affinity of the genome is
     * the chance that a plant goes down, and the share of carnivore the chance that a piece of meat
     * does, so a genome fit for a plant eats most of them and a genome unfit for it leaves them
     * standing. Whatever goes down gives the share of its life the affinity can use, plants
     * {@link #PLANT_WORTH} times over and meat {@link #MEAT_WORTH}, and the cell it leaves empty is
     * the mark the bacterium makes on the world.
     */
    private void eat(CellGrid cells, Organism bacterium) {
        int gain = 0;
        for (int offsetY = -FOOD_INFLUENCE; offsetY <= FOOD_INFLUENCE; offsetY++) {
            int y = wrap(bacterium.getY() + offsetY, cells.rows());
            for (int offsetX = -FOOD_INFLUENCE; offsetX <= FOOD_INFLUENCE; offsetX++) {
                int x = wrap(bacterium.getX() + offsetX, cells.columns());
                int plant = cells.plantAt(x, y);
                if (plant != 0) {
                    float affinity = bacterium.getGenome().affinity(plant);
                    if (random.nextFloat() < affinity) {
                        gain += Math.round(affinity * cells.eat(x, y) * PLANT_WORTH);
                    }
                }
                if (cells.meatAt(x, y) != 0) {
                    float carnivore = bacterium.getGenome().getCarnivore();
                    if (random.nextFloat() < carnivore) {
                        gain += Math.round(carnivore * cells.eatMeat(x, y) * MEAT_WORTH
                                / LIFE_PER_ENERGY);
                    }
                }
            }
        }
        if (bacterium.isFlagellated()) {
            gain = Math.round(gain * FLAGELLUM_EAT_SHARE);
        }
        bacterium.setEnergy(bacterium.getEnergy() + gain);
    }

    /**
     * Hurts the bacteria around the anchor, one roll each: the share of carnivore of the genome is
     * the chance of hurting each one, and what is won is life taken away from it. A bacterium left
     * with no life dies on its next tick and leaves its meat on the ground, where the attacker can
     * eat it. A herbivore skips the attack: it does nothing and costs nothing, so an attack gene in
     * its genome does not tax it. Carnivores are left alone, so they never kill each other.
     *
     * @return whether there was a bacterium to hurt, in which case the attack is paid for
     */
    private boolean attack(CellGrid cells, Organism bacterium) {
        if (herbivore(bacterium)) {
            return false;               // a herbivore skips the attack and pays nothing for it
        }
        float carnivore = bacterium.getGenome().getCarnivore();
        boolean aimed = false;
        for (int offsetY = -FOOD_INFLUENCE; offsetY <= FOOD_INFLUENCE; offsetY++) {
            int y = wrap(bacterium.getY() + offsetY, cells.rows());
            for (int offsetX = -FOOD_INFLUENCE; offsetX <= FOOD_INFLUENCE; offsetX++) {
                List<Organism> near = cells.organismsAt(
                        wrap(bacterium.getX() + offsetX, cells.columns()), y);
                if (near == null) {
                    continue;
                }
                for (int i = 0; i < near.size(); i++) {
                    Organism other = near.get(i);
                    if (other == bacterium || !herbivore(other)) {
                        continue;       // a carnivore is never a victim
                    }
                    aimed = true;
                    if (random.nextFloat() < carnivore) {
                        other.setEnergy(other.getEnergy() - ATTACK_DAMAGE);
                    }
                }
            }
        }
        return aimed;
    }

    /**
     * Splits in two: the child is born next to it. With a bacterium around, the genome is the one
     * both parents make together; on its own, the bacterium is its own two parents and fission
     * happens only {@link #FISSION_PERCENT} in a hundred of the attempts. Either way the child is
     * numbered and carries the numbers of its two parents, so a lineage can be walked back.
     *
     * @return whether the child was born, in which case the 175 of the division are paid on top of
     *         the attempt; the attempt itself is paid whether a child comes of it or not, but only
     *         when the price of the two is covered, so a split the bacterium cannot afford is not
     *         tried nor paid. There is no reserve on top: a bacterium that tries with the gate and
     *         little else pays the two and is left with a single point of energy, so it dies on the
     *         next turn charge and the birth is paid with the parent
     */
    private boolean split(CellGrid cells, Organism bacterium) {
        if (bacterium.getEnergy() <= Action.SPLIT.getCost() + ATTEMPT_COST) {
            return false;
        }
        bacterium.setEnergy(bacterium.getEnergy() - ATTEMPT_COST);
        Organism partner = findBacterium(cells, bacterium, Stimulus.BACTERIUM);
        if (partner == null && random.nextInt(100) >= FISSION_PERCENT) {
            return false;
        }
        int[] room = neighbourCell(cells, bacterium);
        Genome genome = bacterium.getGenome().child(
                partner == null ? bacterium.getGenome() : partner.getGenome(), random);
        long parent = bacterium.getId();
        Organism child = new Organism(bacterium.getSprite(), sprites.getFlagellum(), genome,
                nextId++, parent, partner == null ? parent : partner.getId());
        child.setDirection(bacterium.getDirection());
        child.setX(room[0]);
        child.setY(room[1]);
        child.setEnergy(CHILD_ENERGY);
        bacteria.add(child);
        cells.addOrganism(child);
        count(child);
        births++;
        bornBlue += genome.share(CellGrid.BLUE);
        bornCarnivore += genome.getCarnivore();
        return true;
    }

    /** Adds a living bacterium to the sums of its genotype: the shares of its chains and its genes. */
    private void count(Organism bacterium) {
        Genome genome = bacterium.getGenome();
        sumBlue += genome.share(CellGrid.BLUE);
        sumCarnivore += genome.getCarnivore();
        sumGenes(bacterium, 1);
    }

    /** Takes a bacterium that just died out of the sums of the genotype. */
    private void uncount(Organism bacterium) {
        Genome genome = bacterium.getGenome();
        sumBlue -= genome.share(CellGrid.BLUE);
        sumCarnivore -= genome.getCarnivore();
        sumGenes(bacterium, -1);
    }

    /** Adds the genes of one bacterium to the sums of its kind, or takes them away when sign is -1. */
    private void sumGenes(Organism bacterium, int sign) {
        int[][] sums = geneSums[kind(bacterium).ordinal()];
        for (Chromosome chromosome : bacterium.getGenome().chromosomes()) {
            int stimulus = chromosome.getStimulus().ordinal();
            for (int gene = 0; gene < chromosome.size(); gene++) {
                sums[stimulus][chromosome.get(gene).ordinal()] += sign;
            }
        }
    }

    /**
     * Sums of genes of every action of every stimulus over the living bacteria of one kind: one
     * row per stimulus and one column per action, in the order of their ordinals.
     */
    int[][] genes(Kind kind) {
        int[][] sums = geneSums[kind.ordinal()];
        int[][] table = new int[sums.length][];
        for (int stimulus = 0; stimulus < sums.length; stimulus++) {
            table[stimulus] = sums[stimulus].clone();
        }
        return table;
    }

    /** Children born since the world started, seed included. */
    long getBirths() {
        return births;
    }

    /** Mean share of blue plant of the living bacteria, before the carnivore cut. */
    double getMeanBlue() {
        return bacteria.isEmpty() ? 0 : sumBlue / bacteria.size();
    }

    /** Mean share of carnivore of the living bacteria. */
    double getMeanCarnivore() {
        return bacteria.isEmpty() ? 0 : sumCarnivore / bacteria.size();
    }

    /** Sum of the share of blue plant of every child ever born, for the difference between reads. */
    double getBornBlue() {
        return bornBlue;
    }

    /** Sum of the share of carnivore of every child ever born, likewise. */
    double getBornCarnivore() {
        return bornCarnivore;
    }

    /**
     * Whether one stimulus holds around the anchor, inside its influence: only whether something
     * the stimulus watches is there, not where or which, so the search stops at the first thing it
     * finds. {@link Stimulus#ALONE} is the other way round: it holds when nothing else is around.
     */
    private boolean senses(CellGrid cells, Organism bacterium, Stimulus stimulus) {
        if (stimulus == Stimulus.ALONE) {
            return alone(cells, bacterium);
        }
        boolean watchesBacterium = watchesBacterium(stimulus);
        int influence = watchesBacterium ? BACTERIUM_INFLUENCE : FOOD_INFLUENCE;
        for (int offsetY = -influence; offsetY <= influence; offsetY++) {
            int y = wrap(bacterium.getY() + offsetY, cells.rows());
            for (int offsetX = -influence; offsetX <= influence; offsetX++) {
                int x = wrap(bacterium.getX() + offsetX, cells.columns());
                if (watchesBacterium) {
                    List<Organism> near = cells.organismsAt(x, y);
                    if (near == null) {
                        continue;
                    }
                    for (int i = 0; i < near.size(); i++) {
                        Organism other = near.get(i);
                        if (other != bacterium && watches(stimulus, bacterium, other)) {
                            return true;
                        }
                    }
                } else if (holds(cells, stimulus, x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether no other bacterium stands around the anchor: what {@link Stimulus#ALONE} watches. */
    private static boolean alone(CellGrid cells, Organism bacterium) {
        for (int offsetY = -BACTERIUM_INFLUENCE; offsetY <= BACTERIUM_INFLUENCE; offsetY++) {
            int y = wrap(bacterium.getY() + offsetY, cells.rows());
            for (int offsetX = -BACTERIUM_INFLUENCE; offsetX <= BACTERIUM_INFLUENCE; offsetX++) {
                List<Organism> near = cells.organismsAt(
                        wrap(bacterium.getX() + offsetX, cells.columns()), y);
                if (near == null) {
                    continue;
                }
                for (int i = 0; i < near.size(); i++) {
                    if (near.get(i) != bacterium) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /**
     * Looks for the nearest thing one stimulus watches, inside the influence of the anchor and
     * round the edges of the world as well, and keeps its cell in {@link #targetX} and
     * {@link #targetY}, which the next search overwrites. {@link Stimulus#ALONE} has no target to
     * face and is never looked for here.
     */
    private boolean find(CellGrid cells, Organism bacterium, Stimulus stimulus) {
        if (watchesBacterium(stimulus)) {
            Organism other = findBacterium(cells, bacterium, stimulus);
            if (other == null) {
                return false;
            }
            targetX = other.getX();
            targetY = other.getY();
            return true;
        }
        int closest = Integer.MAX_VALUE;
        for (int offsetY = -FOOD_INFLUENCE; offsetY <= FOOD_INFLUENCE; offsetY++) {
            int y = wrap(bacterium.getY() + offsetY, cells.rows());
            for (int offsetX = -FOOD_INFLUENCE; offsetX <= FOOD_INFLUENCE; offsetX++) {
                int x = wrap(bacterium.getX() + offsetX, cells.columns());
                if (!holds(cells, stimulus, x, y)) {
                    continue;
                }
                int distance = Math.max(Math.abs(offsetX), Math.abs(offsetY));
                if (distance < closest) {
                    closest = distance;
                    targetX = x;
                    targetY = y;
                }
            }
        }
        return closest != Integer.MAX_VALUE;
    }

    /**
     * Whether one cell holds what a stimulus watches: the meat of a dead bacterium, a plant of the
     * species it names, or any plant at all.
     */
    private static boolean holds(CellGrid cells, Stimulus stimulus, int cellX, int cellY) {
        if (stimulus == Stimulus.MEAT) {
            return cells.meatAt(cellX, cellY) != 0;
        }
        int plant = cells.plantAt(cellX, cellY);
        return plant != 0 && (stimulus == Stimulus.PLANT || plant == stimulus.getPlant());
    }

    /**
     * Looks for the nearest bacterium one stimulus watches, inside the influence, and answers it,
     * or null when there is none. Only the cells of the neighbourhood are read, because the grid
     * keeps the organisms grouped by the cell their anchor falls on: the search never walks the
     * bacteria of the whole world. {@link Stimulus#BACTERIUM} is the search for a mate, so it only
     * ever answers a bacterium of the same kind: a herbivore does not see carnivores, nor the other
     * way round, and is never drawn towards another kind as if it were a partner.
     */
    private Organism findBacterium(CellGrid cells, Organism bacterium, Stimulus stimulus) {
        int closest = Integer.MAX_VALUE;
        Organism found = null;
        for (int offsetY = -BACTERIUM_INFLUENCE; offsetY <= BACTERIUM_INFLUENCE; offsetY++) {
            int y = wrap(bacterium.getY() + offsetY, cells.rows());
            for (int offsetX = -BACTERIUM_INFLUENCE; offsetX <= BACTERIUM_INFLUENCE; offsetX++) {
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
                    if (other == bacterium || !watches(stimulus, bacterium, other)) {
                        continue;
                    }
                    closest = distance;
                    found = other;
                }
            }
        }
        return found;
    }

    /** Whether a stimulus watches the bacteria around and not the plant or meat of the cells. */
    private static boolean watchesBacterium(Stimulus stimulus) {
        return stimulus == Stimulus.BACTERIUM || stimulus == Stimulus.HERBIVORE
                || stimulus == Stimulus.PREDATOR;
    }

    /**
     * Whether one bacterium is what a stimulus watches among the bacteria around: a mate is one of
     * the same kind as the one that looks, the herbivore stimulus watches herbivores, and the
     * predator stimulus watches the carnivores that carry enough genes of attack to come out pure
     * red.
     */
    private static boolean watches(Stimulus stimulus, Organism self, Organism other) {
        if (stimulus == Stimulus.BACTERIUM) {
            return herbivore(other) == herbivore(self);
        }
        return stimulus == Stimulus.HERBIVORE ? herbivore(other) : other.isPredator();
    }

    /** Whether a bacterium counts as a herbivore and not a carnivore, by its share of carnivore. */
    private static boolean herbivore(Organism bacterium) {
        return bacterium.getGenome().getCarnivore() < CARNIVORE_SHARE;
    }

    /**
     * The kind of one bacterium: a herbivore below the bar of carnivore and, over it, a scavenger
     * unless the genes of attack make it a predator.
     */
    private static Kind kind(Organism bacterium) {
        if (herbivore(bacterium)) {
            return Kind.HERBIVORE;
        }
        return bacterium.isPredator() ? Kind.PREDATOR : Kind.SCAVENGER;
    }

    /**
     * Counts the living bacteria by the plant they are fittest for, with the carnivores apart and
     * the predators apart among them: yellow, green, blue, carnivores, the total and the predators,
     * in that order.
     */
    int[] census() {
        int[] counts = new int[6];
        for (Organism bacterium : bacteria) {
            counts[4]++;
            Genome genome = bacterium.getGenome();
            if (genome.getCarnivore() >= CARNIVORE_SHARE) {
                counts[3]++;
                if (bacterium.isPredator()) {
                    counts[5]++;
                }
            } else {
                counts[fittest(genome)]++;
            }
        }
        return counts;
    }

    /** The plant a genome is fittest for, as a slot of the census: 0 yellow, 1 green, 2 blue. */
    private static int fittest(Genome genome) {
        float yellow = genome.affinity(CellGrid.YELLOW);
        float green = genome.affinity(CellGrid.GREEN);
        float blue = genome.affinity(CellGrid.BLUE);
        if (yellow >= green && yellow >= blue) {
            return 0;
        }
        return green >= blue ? 1 : 2;
    }

    /** Moves a bacterium one cell the way it faces, over the edges of the closed world. */
    private static void move(CellGrid cells, Organism bacterium) {
        Organism.Direction direction = bacterium.getDirection();
        cells.moveOrganism(bacterium, wrap(bacterium.getX() + direction.dx(), cells.columns()),
                wrap(bacterium.getY() + direction.dy(), cells.rows()));
    }

    /**
     * One of the eight cells around the bacterium, picked at random, where the child is anchored:
     * it does not look for a free cell and does not check whether the cell is already taken.
     */
    private int[] neighbourCell(CellGrid cells, Organism bacterium) {
        Organism.Direction[] directions = Organism.Direction.values();
        Organism.Direction direction = directions[random.nextInt(directions.length)];
        return new int[] {
                wrap(bacterium.getX() + direction.dx(), cells.columns()),
                wrap(bacterium.getY() + direction.dy(), cells.rows())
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

    /**
     * Kinds of bacterium the genes of the living ones are summed apart for: a herbivore below the
     * bar of carnivore, a predator that is a carnivore with enough genes of attack to come out pure
     * red, and a scavenger that is any other carnivore; the label is the name the panel of the mean
     * genome gives the kind.
     */
    enum Kind {
        HERBIVORE("Herbivores"),
        SCAVENGER("Scavengers"),
        PREDATOR("Predators");

        /** Name the panel of the mean genome gives the kind. */
        private final String label;

        Kind(String label) {
            this.label = label;
        }

        /** Name the panel of the mean genome gives the kind. */
        String getLabel() {
            return label;
        }
    }
}
