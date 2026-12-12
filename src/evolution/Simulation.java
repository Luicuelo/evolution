package evolution;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Replaceable example: twenty bacteria wander over a background of random colours, one per
 * named colour of the palette, turning and moving at random and never leaving the grid.
 */
final class Simulation {
    /** Ticks the bacteria wait between one decision and the next. */
    private static final int TICKS_PER_MOVE = 5;
    /** How many bacteria the demo creates: one per named colour, the background left out. */
    private static final int BACTERIA = WorldRenderer.Palette.values().length - 1;
    /** One turn in this many decisions. */
    private static final int TURN_CHANCE = 3;
    /** One move in this many decisions. */
    private static final int MOVE_CHANCE = 2;
    /** One dimming step in this many decisions. */
    private static final int FADE_CHANCE = 2;

    private final Random random = new Random();
    private final List<Sprite> bacteria = new ArrayList<>();

    void initialize(CellGrid cells, WorldRenderer renderer) {
        //fillRandom(cells);
        SpriteFactory factory = new SpriteFactory();
        WorldRenderer.Palette[] colors = WorldRenderer.Palette.values();
        Sprite.Direction[] directions = Sprite.Direction.values();
        for (int i = 0; i < BACTERIA; i++) {
            Sprite bacterium = factory.getBacteria(colors[1 + i].getIndex());
            bacterium.setDirection(directions[random.nextInt(directions.length)]);
            place(cells, bacterium);
            cells.addSprite(bacterium);
            bacteria.add(bacterium);
        }
    }

    /** Every few ticks every bacterium may turn and may move one cell. */
    void step(CellGrid cells, long iterations) {
        if (iterations % TICKS_PER_MOVE != 0) {
            return;
        }
        for (Sprite bacterium : bacteria) {
            if (random.nextInt(TURN_CHANCE) == 0) {
                Sprite.Direction direction = bacterium.getDirection();
                bacterium.setDirection(random.nextBoolean()
                        ? direction.rotate()
                        : direction.antiRotate());
            }
            if (random.nextInt(MOVE_CHANCE) == 0) {
                move(cells, bacterium);
            }
            if (random.nextInt(FADE_CHANCE) == 0) {
                bacterium.setFade(bacterium.getFade() - 1.0 / CellGrid.MAX_INTENSITY);
            }
        }
    }

    /** Moves a bacterium one cell the way it faces, if the grid has room for it there. */
    private static void move(CellGrid cells, Sprite bacterium) {
        int[] step = bacterium.getDirection().move();
        int x = bacterium.getX() + step[0];
        int y = bacterium.getY() + step[1];
        if (fits(cells, bacterium, x, y)) {
            bacterium.setX(x);
            bacterium.setY(y);
        }
    }

    /** Whether the square of the sprite falls entirely inside the grid when centred there. */
    private static boolean fits(CellGrid cells, Sprite sprite, int x, int y) {
        int left = x - sprite.getWidth() / 2;
        int top = y - sprite.getHeight() / 2;
        return left >= 0 && left + sprite.getWidth() <= cells.columns()
                && top >= 0 && top + sprite.getHeight() <= cells.rows();
    }

    /** Puts a bacterium somewhere inside the grid, chosen at random. */
    private void place(CellGrid cells, Sprite bacterium) {
        int halfWidth = bacterium.getWidth() / 2;
        int halfHeight = bacterium.getHeight() / 2;
        int lastX = cells.columns() - halfWidth;
        int lastY = cells.rows() - halfHeight;
        bacterium.setX(halfWidth + random.nextInt(lastX - halfWidth + 1));
        bacterium.setY(halfHeight + random.nextInt(lastY - halfHeight + 1));
    }

    /** Paints the whole grid with the colours of the palette, picked at random. */
    private void fillRandom(CellGrid cells) {
        int colors = WorldRenderer.Palette.values().length;
        for (int row = 0; row < cells.rows(); row++) {
            for (int column = 0; column < cells.columns(); column++) {
                cells.set(column, row, random.nextInt(colors));
            }
        }
    }
}
