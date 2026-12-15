package evolution;

import java.util.EnumMap;
import java.util.Map;

/**
 * A picture the world can draw: one or more frames, each frame a grid of intensities that says
 * which cells the picture covers and how strongly.
 *
 * <p>Its only state is which frame of the animation is current: where it is, which way it faces
 * and how faded it is belong to the {@link Organism} that uses it. A still picture is shared by
 * every organism that looks the same; an animation gets one instance per organism so that each
 * one advances its own frame.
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

    /** Frames each direction has: one for a still picture, four for the flagellum. */
    private final int framesPerDirection;

    /** Frame of the animation painted among the ones of its direction, moving circularly. */
    private int currentFrame;

    /** @param frames intensities of the picture, indexed frame, x, y */
    Sprite(int[][][] frames) {
        this.frames = frames;
        this.framesPerDirection = Math.max(1,
                frames.length / Organism.Direction.values().length);
        for (Organism.Direction direction : Organism.Direction.values()) {
            framesForDirection.put(direction, 0);
        }
    }

    /** Moves the animation to its next frame, going back to the first after the last one. */
    void nextFrame() {
        currentFrame = (currentFrame + 1) % framesPerDirection;
    }

    /** Associates the first frame of a direction; {@link #frameOf} answers it from then on. */
    void setFrameForDirection(Organism.Direction direction, int frame) {
        framesForDirection.put(direction, frame);
    }

    /** Frame that paints the given direction, with the current frame of the animation. */
    int frameOf(Organism.Direction direction) {
        return framesForDirection.get(direction) + currentFrame;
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
