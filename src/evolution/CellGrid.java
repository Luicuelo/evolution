package evolution;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The world in three layers. {@code background} keeps the palette index written into each cell,
 * and is the only layer {@link #set} and {@link #fill} write. {@code cells} is the layer that
 * gets painted: the background with every sprite stamped on top, and {@code intensities} keeps
 * how strongly each of those sprites paints its cells, all of it rebuilt by {@link #compose}.
 */
final class CellGrid {
    /** Highest intensity a sprite paints a cell with. */
    static final int MAX_INTENSITY = 255;

    private final int[][] background;
    /** Layer painted by the renderer: the background with the sprites on top. */
    private final int[][] cells;
    /** How much the colour of {@code cells} is dimmed, from 0 (not at all) to 255 (all). */
    private final int[][] intensities;
    /** Sprites in the order they were added: the first one that paints a cell wins. */
    private final Map<Integer, Sprite> sprites = new LinkedHashMap<>();
    private int nextId = 1;
    /** Colour built by {@link #color}, kept to paint cells without allocating. */
    private final byte[] colorBuffer = new byte[WorldRenderer.BYTES_PER_PIXEL];

    CellGrid(int rows, int columns) {
        if (rows <= 0 || columns <= 0) {
            throw new IllegalArgumentException("The grid needs at least one cell");
        }
        background = new int[rows][columns];
        cells = new int[rows][columns];
        intensities = new int[rows][columns];
    }

    int rows() {
        return cells.length;
    }

    int columns() {
        return cells[0].length;
    }

    /**
     * Rebuilds the layer that gets painted: the background is copied over, the intensities are
     * cleared, and then every sprite is stamped on its square. Painting the cells afterwards
     * does not ask the sprites anything.
     */
    void compose() {
        for (int row = 0; row < background.length; row++) {
            System.arraycopy(background[row], 0, cells[row], 0, background[row].length);
            Arrays.fill(intensities[row], 0);
        }
        // Backwards, so that the sprite added first is stamped last and stays on top.
        List<Sprite> ordered = new ArrayList<>(sprites.values());
        for (int i = ordered.size() - 1; i >= 0; i--) {
            stamp(ordered.get(i));
        }
    }

    /** Writes the colour and the intensity of one sprite over the cells its square covers. */
    private void stamp(Sprite sprite) {
        int frame = sprite.getCurrentFrame();
        int left = sprite.left();
        int top = sprite.top();
        int firstColumn = Math.max(0, left);
        int lastColumn = Math.min(columns() - 1, left + sprite.getWidth() - 1);
        int firstRow = Math.max(0, top);
        int lastRow = Math.min(rows() - 1, top + sprite.getHeight() - 1);
        for (int cellY = firstRow; cellY <= lastRow; cellY++) {
            for (int cellX = firstColumn; cellX <= lastColumn; cellX++) {
                int intensity = sprite.getIntensity(frame, cellX - left, cellY - top);
                if (intensity != 0) {
                    cells[cellY][cellX] = sprite.getColor();
                    intensities[cellY][cellX] = intensity;
                }
            }
        }
    }

    /** Index of one cell of the layer painted: the sprite on top of it, or the background. */
    int index(int cellX, int cellY) {
        return cells[cellY][cellX];
    }

    /**
     * Colour of one cell in BGRA. Without intensity it is the entry of the palette that
     * {@link #index} gives; with one, the way from the background colour of the cell to that
     * one that the intensity still covers. The array returned is the one reused by the next
     * call when the colour is faded.
     */
    byte[] color(int cellX, int cellY) {
        byte[] color = WorldRenderer.Palette.MATRIX[cells[cellY][cellX]];
        int intensity = intensities[cellY][cellX];
        if (intensity == 0) {
            return color;
        }
        byte[] background = WorldRenderer.Palette.MATRIX[this.background[cellY][cellX]];
        for (int channel = 0; channel < 3; channel++) {
            colorBuffer[channel] = (byte) fadeTowards(background[channel], color[channel], intensity);
        }
        colorBuffer[3] = (byte) 0xFF;    // the alpha is always opaque, nothing is transparent
        return colorBuffer;
    }

    /**
     * One channel of a cell: the background value plus the share of the distance to the
     * palette value that the intensity still covers, that is,
     * {@code background + (color - background) * intensity / MAX_INTENSITY}.
     *
     * @param background channel of the background colour, signed as the palette holds it
     * @param color      channel of the palette colour of the cell, also signed
     * @param intensity  intensity left on the cell, between 0 and {@link #MAX_INTENSITY}
     * @return the channel to paint, between 0 and 255
     */
    private static int fadeTowards(byte background, byte color, int intensity) {
        int backgroundValue = background & 0xFF;
        int distance = (color & 0xFF) - backgroundValue;
        return backgroundValue + distance * intensity / MAX_INTENSITY;
    }

    /** Adds a sprite and answers the identifier it takes to remove or change it later. */
    int addSprite(Sprite sprite) {
        int id = nextId++;
        sprites.put(id, sprite);
        return id;
    }

    /** Removes the sprite with that identifier, if it is there. */
    void delSprite(int id) {
        sprites.remove(id);
    }

    /** Writes a background index, ignoring positions outside the grid. */
    void set(int cellX, int cellY, int value) {
        if (cellY >= 0 && cellY < background.length
                && cellX >= 0 && cellX < background[cellY].length) {
            background[cellY][cellX] = value;
        }
    }

    /** Refills the whole background with one index. */
    void fill(int value) {
        for (int row = 0; row < background.length; row++) {
            Arrays.fill(background[row], value);
        }
    }
}
