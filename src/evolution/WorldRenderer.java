package evolution;

import java.nio.ByteBuffer;
import java.util.Objects;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.image.WritablePixelFormat;
import javafx.scene.paint.Color;

/**
 * Takes the picture the {@link CellGrid} paints and flushes it to the canvas in a single pass,
 * so every picture shows the whole current state. It draws nothing itself: the colours, the
 * organisms and the framebuffer belong to the grid.
 */
final class WorldRenderer {
    public static final int BYTES_PER_PIXEL = 4;
    private static final WritablePixelFormat<ByteBuffer> PIXEL_FORMAT = PixelFormat.getByteBgraInstance();

    private final GraphicsContext graphics;
    private final int width;
    private final int height;
    private final CellGrid cells;
    private final Simulation simulation = new Simulation();
    private final WritableImage frameImage;
    private final PixelWriter pixelWriter;

    WorldRenderer(GraphicsContext graphics, int width, int height, int cellSize) {
        this.graphics = Objects.requireNonNull(graphics, "graphics");
        if (width <= 0 || height <= 0 || cellSize <= 0
                || (long) width * height > Integer.MAX_VALUE / BYTES_PER_PIXEL) {
            throw new IllegalArgumentException("Invalid dimensions or cell size");
        }
        this.width = width;
        this.height = height;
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

    /** One picture of the current state of the world. */
    void paint() {
        renderFrame();
    }

    private void renderFrame() {
        cells.paint();
        pixelWriter.setPixels(0, 0, width, height, PIXEL_FORMAT, cells.frameBuffer(), 0,
                width * BYTES_PER_PIXEL);
        present();
    }

    /** Shows the image on the canvas exactly as it is now. */
    private void present() {
        graphics.clearRect(0, 0, width, height);
        graphics.drawImage(frameImage, 0, 0);
    }

    /**
     * Named colours of the palette, each one bound to a fixed index of the matrix. All of
     * them are JavaFX colours with a name.
     */
    enum Palette {
        /** Index 0: what an empty grid shows, the colour the plants fade towards. */
        BACKGROUND(0, Color.BLACK),
        RED(1, Color.RED),
        BLUE(2, Color.BLUE),
        LIME(3, Color.LIME),
        YELLOW(4, Color.YELLOW),
        WHITE(5, Color.WHITE),
        BLACK(6, Color.BLACK),
        ORANGE(7, Color.ORANGE),
        SADDLEBROWN(8, Color.SADDLEBROWN),
        DARKRED(9, Color.DARKRED),
        LIGHTCORAL(10, Color.LIGHTCORAL),
        DARKGREEN(11, Color.DARKGREEN),
        LIGHTGREEN(12, Color.LIGHTGREEN),
        DARKBLUE(13, Color.DARKBLUE),
        LIGHTSKYBLUE(14, Color.LIGHTSKYBLUE),
        DARKORANGE(15, Color.DARKORANGE),
        DARKGOLDENROD(16, Color.DARKGOLDENROD),
        LIGHTYELLOW(17, Color.LIGHTYELLOW),
        TAN(18, Color.TAN),
        PURPLE(19, Color.PURPLE),
        PLUM(20, Color.PLUM);

        /** The matrix the cells index: {@code BYTES_PER_PIXEL} bytes per entry. */
        static final byte[][] MATRIX = new byte[256][BYTES_PER_PIXEL];

        static {
            for (Palette color : values()) {
                MATRIX[color.index] = color.bytes;
            }
        }

        /** Index of the colour in the matrix. */
        private final int index;
        /** The colour as BGRA bytes. */
        private final byte[] bytes;

        Palette(int index, Color color) {
            this.index = index;
            this.bytes = new byte[BYTES_PER_PIXEL];
            bytes[0] = (byte) Math.round(color.getBlue() * 255);
            bytes[1] = (byte) Math.round(color.getGreen() * 255);
            bytes[2] = (byte) Math.round(color.getRed() * 255);
            bytes[3] = (byte) Math.round(color.getOpacity() * 255);
        }

        /** Index of the colour in the matrix: 0, 1, 2... */
        int getIndex() {
            return index;
        }

        /** The four BGRA bytes of the colour, as long as {@link WorldRenderer#BYTES_PER_PIXEL}. */
        byte[] getBytes() {
            return bytes;
        }
    }
}
