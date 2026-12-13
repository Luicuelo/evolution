package evolution;

import java.nio.ByteBuffer;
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
    private Simulation simulation = new Simulation(new Random());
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

        initialize();
    }

    private void initialize() {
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

    /** Throws the world away and starts it over from the beginning. */
    void reset() {
        cells = new CellGrid(width, height, cellSize);
        simulation = new Simulation(new Random());
        initialize();
    }

    /** Counts of the living bacteria for the counters: see {@link Simulation#census()}. */
    int[] census() {
        return simulation.census();
    }

    /** Cells of the world holding one plant: see {@link CellGrid#plants(int)}. */
    int plants(int species) {
        return cells.plants(species);
    }

    /** Cells of the world holding meat: see {@link CellGrid#meatCells()}. */
    int meatCells() {
        return cells.meatCells();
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
