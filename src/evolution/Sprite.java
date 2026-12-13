package evolution;

import java.util.EnumMap;
import java.util.Map;

/**
 * A picture the world can draw: one or more frames, each frame a grid of intensities that says
 * which cells the picture covers and how strongly.
 *
 * <p>It carries no state of its own beyond which frame paints each heading: where it is, which
 * way it faces and how faded it is belong to the {@link Organism} that uses it. One instance
 * therefore serves every organism that looks the same, and thousands of them cost nothing.
 */
final class Sprite {

    /**
     * Frames as {@code frames[frame][x][y]}. Every value is the intensity of one cell from
     * 0 (the picture leaves it alone) to 255 (the cell is painted with the whole colour).
     */
    private final int[][][] frames;

    /** Frame painted for each direction: all of them the first frame until told otherwise. */
    private final Map<Organism.Direction, Integer> framesForDirection =
            new EnumMap<>(Organism.Direction.class);

    /** @param frames intensities of the picture, indexed frame, x, y */
    Sprite(int[][][] frames) {
        this.frames = frames;
        for (Organism.Direction direction : Organism.Direction.values()) {
            framesForDirection.put(direction, 0);
        }
    }

    /** Associates a frame to a direction; {@link #frameOf} answers it from then on. */
    void setFrameForDirection(Organism.Direction direction, int frame) {
        framesForDirection.put(direction, frame);
    }

    /** Frame that paints the given direction. */
    int frameOf(Organism.Direction direction) {
        return framesForDirection.get(direction);
    }

    int getWidth() {
        return frames[0].length;
    }

    int getHeight() {
        return frames[0][0].length;
    }

    /** Intensity of one cell of one frame, between 0 and 255, as the picture was drawn. */
    int getIntensity(int frame, int cellX, int cellY) {
        return frames[frame][cellX][cellY];
    }
}
