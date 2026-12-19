package evolution;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.image.WritablePixelFormat;

/**
 * Takes the picture the {@link CellGrid} paints and flushes it to the canvas in a single pass,
 * so every picture shows the whole current state. It draws nothing itself: the colours, the
 * organisms and the framebuffer belong to the grid.
 */
final class WorldRenderer {
    private static final WritablePixelFormat<ByteBuffer> PIXEL_FORMAT = PixelFormat.getByteBgraInstance();

    private final GraphicsContext graphics;
    private final int width;
    private final int height;
    private final int cellSize;
    private CellGrid cells;
    private Simulation simulation;
    /** Seed the world was started with: the same seed starts the same world again. */
    private long seed;
    private final WritableImage frameImage;
    private final PixelWriter pixelWriter;

    WorldRenderer(GraphicsContext graphics, int width, int height, int cellSize) {
        this.graphics = Objects.requireNonNull(graphics, "graphics");
        if (width <= 0 || height <= 0 || cellSize <= 0
                || (long) width * height > Integer.MAX_VALUE / CellGrid.BYTES_PER_PIXEL) {
            throw new IllegalArgumentException("Invalid dimensions or cell size");
        }
        this.width = width;
        this.height = height;
        this.cellSize = cellSize;
        cells = new CellGrid(width, height, cellSize);
        frameImage = new WritableImage(width, height);
        pixelWriter = frameImage.getPixelWriter();

        seed = new Random().nextLong();
        initialize();
    }

    private void initialize() {
        simulation = new Simulation(new Random(seed));
        simulation.initialize(cells);
        renderFrame();
    }

    /**
     * One simulation iteration, without touching the screen.
     *
     * @param iterations ticks taken so far, passed to the model to time its behaviour
     */
    void step(long iterations) {
        simulation.step(cells, iterations);
    }

    /** Throws the world away and starts it over from the beginning with a new seed. */
    void reset() {
        reset(new Random().nextLong());
    }

    /** Throws the world away and starts it over from the beginning with the given seed. */
    void reset(long seed) {
        this.seed = seed;
        cells = new CellGrid(width, height, cellSize);
        initialize();
    }

    /** Seed the world was started with: the same seed starts the same world again. */
    long getSeed() {
        return seed;
    }

    /** Counts of the living bacteria for the counters: see {@link Simulation#census()}. */
    int[] census() {
        return simulation.census();
    }

    /**
     * Sums of genes of every action of every stimulus over the living bacteria of one kind: see
     * {@link Simulation#genes(Simulation.Kind)}.
     */
    int[][] genes(Simulation.Kind kind) {
        return simulation.genes(kind);
    }

    /** Cells of the world holding one plant: see {@link CellGrid#plants(int)}. */
    int plants(int species) {
        return cells.plants(species);
    }

    /** Cells of the world holding meat: see {@link CellGrid#meatCells()}. */
    int meatCells() {
        return cells.meatCells();
    }

    /** Columns of cells of the world. */
    int columns() {
        return cells.columns();
    }

    /** Rows of cells of the world. */
    int rows() {
        return cells.rows();
    }

    /**
     * The bacteria anchored inside a square of {@code side} by {@code side} cells, the given cell
     * its top left one, in the order the grid keeps them. The inspector reads the world through
     * this instead of walking every bacterium.
     */
    List<Organism> organismsIn(int cellX, int cellY, int side) {
        List<Organism> found = new ArrayList<>();
        int lastY = Math.min(cellY + side, cells.rows());
        int lastX = Math.min(cellX + side, cells.columns());
        for (int y = cellY; y < lastY; y++) {
            for (int x = cellX; x < lastX; x++) {
                List<Organism> near = cells.organismsAt(x, y);
                if (near != null) {
                    found.addAll(near);
                }
            }
        }
        return found;
    }

    /** One picture of the current state of the world. */
    void paint() {
        renderFrame();
    }

    private void renderFrame() {
        cells.paint();
        pixelWriter.setPixels(0, 0, width, height, PIXEL_FORMAT, cells.frameBuffer(), 0,
                width * CellGrid.BYTES_PER_PIXEL);
        present();
    }

    /** Shows the image on the canvas: it is opaque and covers it whole, so nothing needs clearing. */
    private void present() {
        graphics.drawImage(frameImage, 0, 0);
    }
}
