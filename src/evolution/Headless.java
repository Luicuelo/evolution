package evolution;

import java.util.Random;

/**
 * Pure-engine run, with no window and no dependency on the graphics toolkit: it builds the world,
 * seeds the simulation with the given random seed and steps it for the given ticks, writing a CSV
 * of the counters to standard output every thousand ticks. The same seed gives the same run.
 *
 * <p>Besides the counters of the census it writes the sum of the births, the mean genotype of the
 * living bacteria — the share of blue plant and the share of carnivore — and the mean genotype of
 * the children born since the previous row: if the children are bluer or more carnivorous than the
 * bacteria they were born among, the world is choosing them.
 *
 * <p>Usage: {@code java evolution.Headless <seed> <ticks>}.
 */
public final class Headless {
    /** Ticks between two CSV rows. */
    private static final int TICKS_PER_ROW = 1000;
    private static final int WIDTH = 800;
    private static final int HEIGHT = 800;
    private static final int CELL_SIZE = 2;
    /** Births and born sums of the previous row, so a row holds the children of its own window. */
    private static long lastBirths;
    private static double lastBornBlue;
    private static double lastBornCarnivore;

    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: java evolution.Headless <seed> <ticks>");
            return;
        }
        long seed = Long.parseLong(args[0]);
        long ticks = Long.parseLong(args[1]);
        CellGrid cells = new CellGrid(WIDTH, HEIGHT, CELL_SIZE);
        Simulation simulation = new Simulation(new Random(seed));
        simulation.initialize(cells);
        System.out.println("tick,bacteria,yellow,green,blue,carnivores,plants,meat,births,"
                + "meanBlue,meanCarnivore,bornBlue,bornCarnivore");
        for (long tick = 0; tick < ticks; tick++) {
            simulation.step(cells, tick);
            if (tick % TICKS_PER_ROW == 0) {
                row(simulation, cells, tick);
            }
        }
        row(simulation, cells, ticks);
    }

    /**
     * One CSV row of the counters: see {@link Simulation#census()} and the grid counts, then the
     * births, the mean genotype of the living bacteria and the mean genotype of the children born
     * since the previous row.
     */
    private static void row(Simulation simulation, CellGrid cells, long tick) {
        int[] census = simulation.census();
        int plants = cells.plants(CellGrid.YELLOW) + cells.plants(CellGrid.GREEN)
                + cells.plants(CellGrid.BLUE);
        long births = simulation.getBirths();
        long born = births - lastBirths;
        double bornBlue = simulation.getBornBlue() - lastBornBlue;
        double bornCarnivore = simulation.getBornCarnivore() - lastBornCarnivore;
        lastBirths = births;
        lastBornBlue = simulation.getBornBlue();
        lastBornCarnivore = simulation.getBornCarnivore();
        System.out.println(tick + "," + census[4] + "," + census[0] + "," + census[1] + ","
                + census[2] + "," + census[3] + "," + plants + "," + cells.meatCells() + ","
                + births + "," + round(simulation.getMeanBlue()) + ","
                + round(simulation.getMeanCarnivore()) + ","
                + round(born == 0 ? 0 : bornBlue / born) + ","
                + round(born == 0 ? 0 : bornCarnivore / born));
    }

    /** A share rounded to four decimals with a dot, whatever the locale of the machine. */
    private static double round(double share) {
        return Math.round(share * 10000) / 10000.0;
    }
}