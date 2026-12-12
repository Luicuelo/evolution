package evolution;

import java.util.EnumMap;
import java.util.Map;

/**
 * A picture the grid can draw: one colour plus one or more frames, each frame a grid of
 * intensities that says which cells the picture covers. It also remembers which way it faces
 * and which frame paints each way.
 */
final class Sprite {

    /** The eight ways a sprite can face, listed clockwise from north. */
    enum Direction {
        N, NE, E, SE, S, SW, W, NW;

        /** The direction that points the other way. */
        Direction opposite() {
            Direction[] all = values();
            return all[(ordinal() + all.length / 2) % all.length];
        }

        /** The direction one turn clockwise from this one. */
        Direction rotate() {
            Direction[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        /** The direction one turn anticlockwise from this one. */
        Direction antiRotate() {
            Direction[] all = values();
            return all[(ordinal() + all.length - 1) % all.length];
        }

        /** Cells one step along this direction moves, the horizontal one first. */
        int[] move() {
            int dx = 0;
            int dy = 0;
            switch (this) {
                case N:
                    dy = -1;
                    break;
                case NE:
                    dx = 1;
                    dy = -1;
                    break;
                case E:
                    dx = 1;
                    break;
                case SE:
                    dx = 1;
                    dy = 1;
                    break;
                case S:
                    dy = 1;
                    break;
                case SW:
                    dx = -1;
                    dy = 1;
                    break;
                case W:
                    dx = -1;
                    break;
                case NW:
                    dx = -1;
                    dy = -1;
                    break;
                default:
                    break;
            }
            return new int[] {dx, dy};
        }
    }

    private int x;
    private int y;

    /** Frame {@link #intensityAt} reads, from 0 to the last one of the sprite. */
    private int currentFrame;

    /** Direction the sprite faces. */
    private Direction direction = Direction.N;

    /** Frame painted for each direction: all of them the first frame until told otherwise. */
    private final Map<Direction, Integer> framesForDirection = new EnumMap<>(Direction.class);

    /**
     * Frames as {@code frames[frame][x][y]}. Every value is the intensity of one cell from
     * 0 (the sprite leaves it alone) to 255 (the cell is painted with the sprite colour).
     */
    private final int[][][] frames;

    /** Colour of the cells the sprite paints, as an index of the palette. */
    private final int color;

    /**
     * Share of the frame intensities that gets read: 1 reads them as they are, 0.5 halves them
     * and 0 leaves the sprite painting nothing. The frames are never rewritten for it.
     */
    private double fade = 1;

    Sprite(int[][][] frames, int color) {
        this.frames = frames;
        this.color = color;
        for (Direction facing : Direction.values()) {
            framesForDirection.put(facing, 0);
        }
    }

    int getX() {
        return this.x;
    }

    int getY() {
        return this.y;
    }

    void setX(int x) {
        this.x = x;
    }

    void setY(int y) {
        this.y = y;
    }

    /**
     * Whether a cell of the grid falls inside the square the sprite occupies: as wide and as
     * tall as its frames and centred on {@link #x} and {@link #y}. With an even side the first
     * half lies before the centre, so a frame twenty-four cells wide covers x - 12 to x + 11.
     */
    boolean isInside(int cellX, int cellY) {
        return cellX >= left() && cellX < left() + getWidth()
                && cellY >= top() && cellY < top() + getHeight();
    }

    /**
     * Intensity the sprite paints on one cell of the grid, the one that would be seen if the
     * sprite were painted centred on {@link #x} and {@link #y}: 0 when the cell falls outside
     * its square or inside it but empty, so the cell underneath shows through.
     *
     * <p>The arithmetic is one subtraction. Grid column {@code left()} is frame column 0, so a
     * grid column {@code cellX} is frame column {@code cellX - left()}, and the same for rows.
     * With a frame twenty-four cells wide on x = 15, the frame covers grid columns 3 to 26 and
     * grid column 15 shows frame column 12.
     *
     * <p>This is the same read as {@link #getIntensity}, which takes the frame column already
     * local: {@code intensityAt(cellX, cellY)} is
     * {@code getIntensity(currentFrame, cellX - left(), cellY - top())}, and nothing else.
     */
    int intensityAt(int cellX, int cellY) {
        if (!isInside(cellX, cellY)) {
            return 0;
        }
        return getIntensity(currentFrame, cellX - left(), cellY - top());
    }

    /** Grid column where column 0 of the frame falls. */
    int left() {
        return x - getWidth() / 2;
    }

    /** Grid row where row 0 of the frame falls. */
    int top() {
        return y - getHeight() / 2;
    }

    int getCurrentFrame() {
        return currentFrame;
    }

    /** Sets the frame painted, wrapping around so that it always exists. */
    void setCurrentFrame(int currentFrame) {
        this.currentFrame = Math.floorMod(currentFrame, frames.length);
    }

    /** Moves on to the next frame, back to the first one after the last. */
    void nextFrame() {
        setCurrentFrame(currentFrame + 1);
    }

    /** Moves back to the previous frame, round to the last one before the first. */
    void previousFrame() {
        setCurrentFrame(currentFrame - 1);
    }

    /** Associates a frame to a direction; {@link #setDirection} paints it from then on. */
    void setFrameForDirection(Direction direction, int frame) {
        framesForDirection.put(direction, frame);
    }

    /** Faces the sprite that way and paints the frame that direction has assigned. */
    void setDirection(Direction direction) {
        this.direction = direction;
        setCurrentFrame(framesForDirection.get(direction));
    }

    Direction getDirection() {
        return direction;
    }

    int getNumberOfFrames() {
        return frames.length;
    }

    int getWidth() {
        return frames[0].length;
    }

    int getHeight() {
        return frames[0][0].length;
    }

    /** Intensity of one cell of one frame, between 0 and 255, read through {@link #fade}. */
    int getIntensity(int frame, int cellX, int cellY) {
        return (int) (frames[frame][cellX][cellY] * fade);
    }

    /** Colour of the sprite as an index of the palette. */
    int getColor() {
        return color;
    }

    /** Share of the intensities that gets read, from 0 to 1. */
    double getFade() {
        return fade;
    }

    /** Sets that share, kept between 0 and 1: 0.5 dims the sprite by half. */
    void setFade(double fade) {
        this.fade = Math.max(0, Math.min(1, fade));
    }
}
