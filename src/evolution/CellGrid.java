package evolution;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The picture of the world: a framebuffer of BGRA pixels, one block of {@code cellSize} by
 * {@code cellSize} pixels per cell, plus the two layers of the background that are painted under
 * the organisms: the plant that fills each cell and the life that plant still has.
 *
 * <p>{@link #paint} writes the colour of every cell — the colour of the empty grid mixed towards
 * the colour of its plant by the life left — and then stamps each organism on top, with the colour
 * the organism answers and the intensity of its frame faded by its own fade. The colour of a cell
 * is worked out once, from the layers to the pixels, which is what the canvas shows.
 *
 * <p>The world is closed: right joins left and bottom joins top, so the plants of a patch grow
 * across an edge as if the grid had no border, and the frame of a bacterium that lies over an edge
 * is painted on both sides.
 *
 * <p>The organisms are kept twice: in the order they were added, which is the order they are
 * painted in, and grouped by the cell their anchor falls on, which is how a search reads the
 * neighbourhood of one cell instead of walking every bacterium in the world.
 */
final class CellGrid {
    /** Highest intensity a cell is painted with: full life of a plant, full fade of an organism. */
    static final int MAX_INTENSITY = 255;
    /** Bytes per pixel of the framebuffer: one BGRA entry, as the canvas wants them. */
    static final int BYTES_PER_PIXEL = 4;
    /**
     * The three plants of the background, as palette indices: the dull version of each colour, so
     * that no plant ever looks like the bright mix of lime, yellow and blue the bacteria paint.
     */
    static final int GREEN = Palette.DARKGREEN.getIndex();
    static final int YELLOW = Palette.DARKGOLDENROD.getIndex();
    static final int BLUE = Palette.DARKBLUE.getIndex();
    /** The three plants, in the order a new island picks one of them. */
    private static final int[] PLANTS = {GREEN, YELLOW, BLUE};
    /** Life a plant cell loses every generation before the neighbours take their share. */
    private static final int LIFE_PER_GENERATION = 4;
    /** Extra life lost for each plant around a cell: the plants of a patch eat from the same patch. */
    private static final int LIFE_PER_NEIGHBOUR = 3;
    /**
     * Life the meat loses every generation, well under the life a plant loses: a corpse stays on the
     * ground long after the plant that fed it is gone, so the world fills with meat as the plants
     * run out.
     */
    private static final int MEAT_DECAY = 1;
    /**
     * Birth chance of one cell of the growth front, in percent, scaled by the life of the plant
     * that reproduces: the chance falls as the plant ages and loses life, so an old plant barely
     * gives birth. The fullest chance goes to a plant just under {@link #MATURE_LIFE}.
     */
    private static final int BIRTH_PERCENT = 75;
    /**
     * Life under which a plant reproduces: a plant with more life than this is still a child and
     * does not spread yet.
     */
    private static final int MATURE_LIFE = 200;
    /**
     * Life under which a plant is too old to reproduce: as in the real world, neither the very
     * young nor the very old give birth, only the adults between the two bounds.
     */
    private static final int OLD_LIFE = 50;
    /** A new island is dropped every this many generations. */
    private static final int GENERATIONS_PER_ISLAND = 7;
    /** Cells a new island starts with, dropped inside a square of three by three. */
    private static final int ISLAND_CELLS = 3;
    /**
     * Share of that life that is painted, in percent: a plant keeps its whole life but shows half of
     * it, so that it stays behind the bacteria instead of competing with them.
     */
    private static final int PAINT_PERCENT = 50;
    /**
     * Energy under which the cells painted at full intensity fade too. Over it a bacterium shows
     * its outline and its rounded ends with everything they have, whatever energy is left, so it
     * stands out of the background; under it even those cells fade, from all their intensity at
     * {@link #SOLID_FADE} down to nothing at no energy at all, so a bacterium dims out instead of
     * vanishing in one tick.
     */
    private static final int SOLID_FADE = 50;

    private final int width;
    private final int height;
    private final int cellSize;
    /** Pixels of the picture, one BGRA entry each, as the canvas wants them. */
    private final byte[] frameBuffer;
    /** Plant that fills each cell, as a palette index; 0 where the cell is empty. */
    private final byte[][] background;
    /** Life of the plant of each cell, from 0 (empty) to {@link #MAX_INTENSITY}; painted as fade. */
    private final byte[][] state;
    /** Life the plants have one generation later, copied over {@link #state} at the end. */
    private final byte[][] nextState;
    /**
     * Life of the meat of each cell, from 0 (no meat) to {@link #MAX_INTENSITY}. Meat never grows:
     * it is only what a bacterium that died left behind, and it fades away generation after
     * generation.
     */
    private final byte[][] meat;
    /**
     * Cells holding each plant, by the palette index of the plant. Kept up to date on every change
     * of {@link #state} —sown, born, eaten, faded— so that counting the plants never walks the
     * grid.
     */
    private final int[] plantCells = new int[256];
    /** Cells holding meat, kept up to date on every change of {@link #meat} the same way. */
    private int meatCellCount;
    /** Generations grown so far: says every generation whether a new island is dropped. */
    private int generations;
    /** Organisms in the order they were added: the first one added is painted on top. */
    private final List<Organism> organisms = new ArrayList<>();
    /**
     * The organisms of {@link #organisms} again, grouped by the cell their anchor falls on, so that
     * a neighbourhood is read without walking the whole list. A cell nobody ever stood on holds
     * no list at all.
     */
    private final List<Organism>[][] organismsOfCell;
    /** Colour of the cell being written, kept to paint cells without allocating. */
    private final byte[] colorBuffer = new byte[BYTES_PER_PIXEL];

    /**
     * @param width    width of the picture in pixels
     * @param height   height of the picture in pixels
     * @param cellSize side of one cell in pixels
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    // The matrix of lists has to be built raw and cast: a type argument is not a class.
    CellGrid(int width, int height, int cellSize) {
        if (width <= 0 || height <= 0 || cellSize <= 0
                || (long) width * height > Integer.MAX_VALUE / BYTES_PER_PIXEL) {
            throw new IllegalArgumentException("The picture needs a positive size and cell size");
        }
        this.width = width;
        this.height = height;
        this.cellSize = cellSize;
        // Rounding up includes the partial cells at the edges.
        int columns = 1 + (width - 1) / cellSize;
        int rows = 1 + (height - 1) / cellSize;
        background = new byte[rows][columns];
        state = new byte[rows][columns];
        nextState = new byte[rows][columns];
        meat = new byte[rows][columns];
        organismsOfCell = (List<Organism>[][]) new List[rows][columns];
        frameBuffer = new byte[width * height * BYTES_PER_PIXEL];
    }

    int rows() {
        return background.length;
    }

    int columns() {
        return background[0].length;
    }

    /** The pixels to show, already painted by the last call to {@link #paint}. */
    byte[] frameBuffer() {
        return frameBuffer;
    }

    /**
     * Adds an organism; it stays under the ones added before it. The cell its anchor falls on must
     * already be its own: the organism is indexed by it.
     */
    void addOrganism(Organism organism) {
        organisms.add(organism);
        cell(organism.getX(), organism.getY()).add(organism);
    }

    /** Forgets an organism, so that it is no longer painted nor found by a search. */
    void removeOrganism(Organism organism) {
        organisms.remove(organism);
        organismsOfCell[organism.getY()][organism.getX()].remove(organism);
    }

    /**
     * Moves the anchor of an organism to another cell, which is where a search finds it from then
     * on. The organism keeps its place in the painting order.
     */
    void moveOrganism(Organism organism, int cellX, int cellY) {
        organismsOfCell[organism.getY()][organism.getX()].remove(organism);
        organism.setX(cellX);
        organism.setY(cellY);
        cell(cellX, cellY).add(organism);
    }

    /** Organisms whose anchor lies on one cell, or null when nobody stands there. */
    List<Organism> organismsAt(int cellX, int cellY) {
        return organismsOfCell[cellY][cellX];
    }

    /** The list of one cell, created the first time an organism stands on it. */
    private List<Organism> cell(int cellX, int cellY) {
        List<Organism> found = organismsOfCell[cellY][cellX];
        if (found == null) {
            found = new ArrayList<>();
            organismsOfCell[cellY][cellX] = found;
        }
        return found;
    }

    /** Plant that fills one cell, as a palette index, or 0 when the cell is empty. */
    int plantAt(int cellX, int cellY) {
        return state[cellY][cellX] == 0 ? 0 : background[cellY][cellX];
    }

    /** Takes the plant of one cell away, as a bacterium eating it does, and answers the life it had. */
    int eat(int cellX, int cellY) {
        int life = state[cellY][cellX] & 0xFF;
        if (life != 0) {
            plantCells[background[cellY][cellX] & 0xFF]--;
        }
        state[cellY][cellX] = 0;
        background[cellY][cellX] = 0;
        return life;
    }

    /** Life of the meat of one cell, or 0 when there is none. */
    int meatAt(int cellX, int cellY) {
        return meat[cellY][cellX] & 0xFF;
    }

    /** Takes the meat of one cell away, as a bacterium eating it does, and answers the life it had. */
    int eatMeat(int cellX, int cellY) {
        int life = meat[cellY][cellX] & 0xFF;
        if (life != 0) {
            meatCellCount--;
        }
        meat[cellY][cellX] = 0;
        return life;
    }

    /** Cells of the grid that hold one plant, by the palette index of the plant. */
    int plants(int species) {
        return plantCells[species];
    }

    /** Cells of the grid that hold meat. */
    int meatCells() {
        return meatCellCount;
    }

    /**
     * Leaves the meat of a bacterium that died on a square of {@code side} by {@code side} cells,
     * the anchor on its first one, each one with the given life and over the edges of the closed
     * world as well. Where a cell already holds meat it keeps the greater of the two lives, so a
     * corpse never lowers the meat that was there. A corpse with no life at all leaves nothing
     * behind.
     */
    void dropMeat(int cellX, int cellY, int side, int life) {
        if (life <= 0) {
            return;
        }
        for (int row = 0; row < side; row++) {
            for (int column = 0; column < side; column++) {
                int y = wrap(cellY + row, rows());
                int x = wrap(cellX + column, columns());
                int had = meat[y][x] & 0xFF;
                if (had == 0) {
                    meatCellCount++;
                }
                meat[y][x] = (byte) Math.max(had, life);
            }
        }
    }

    /**
     * One generation of the background plants. Every cell is counted against the generation that
     * ends, and the life of the generation that starts is left in {@link #nextState} until the
     * whole grid has been worked out: what is written in one cell never counts for the next one.
     *
     * <p>An empty cell with one or two plants around it gives birth with {@link #BIRTH_PERCENT}
     * scaled by the life of the plant that reproduces, so the chance falls with age, and a cell
     * with three or more around it never does, which is what keeps an island from filling up:
     * only its ragged front grows. A living cell loses {@link #LIFE_PER_GENERATION} plus
     * {@link #LIFE_PER_NEIGHBOUR} for each plant around it, because the neighbours eat from the
     * same patch, and it is empty again at zero. Meat loses {@link #MEAT_DECAY} as well, so a corpse
     * outlives the plants around it but does not stay on the ground for ever.
     */
    void grow(Random random) {
        if (generations % GENERATIONS_PER_ISLAND == 0) {
            seed(random);
        }
        generations++;
        nextGeneration(random);
    }

    /** Works out the whole grid one generation later and keeps it. */
    private void nextGeneration(Random random) {
        for (int cellY = 0; cellY < rows(); cellY++) {
            for (int cellX = 0; cellX < columns(); cellX++) {
                int neighbours = plantsAround(cellY, cellX);
                int life = state[cellY][cellX] & 0xFF;
                if (life != 0) {
                    int left = life - LIFE_PER_GENERATION - neighbours * LIFE_PER_NEIGHBOUR;
                    nextState[cellY][cellX] = (byte) Math.max(left, 0);
                    if (left <= 0) {
                        plantCells[background[cellY][cellX] & 0xFF]--;
                    }
                } else if (neighbours >= 1 && neighbours <= 2) {
                    // The plant that reproduces is the most alive one around: old plants lose the race.
                    int parent = parentAround(cellY, cellX);
                    int chance = BIRTH_PERCENT * (parent >> 8) / MAX_INTENSITY;
                    if (random.nextInt(100) < chance) {
                        nextState[cellY][cellX] = (byte) MAX_INTENSITY;
                        background[cellY][cellX] = (byte) parent;   // low byte: the species
                        plantCells[parent & 0xFF]++;
                    } else {
                        nextState[cellY][cellX] = 0;
                    }
                } else {
                    nextState[cellY][cellX] = 0;
                }
            }
        }
        for (int cellY = 0; cellY < rows(); cellY++) {
            byte[] lifeRow = state[cellY];
            byte[] nextRow = nextState[cellY];
            byte[] plantRow = background[cellY];
            byte[] meatRow = meat[cellY];
            for (int cellX = 0; cellX < columns(); cellX++) {
                if (nextRow[cellX] == 0) {
                    plantRow[cellX] = 0;    // no life left: the plant leaves the cell as well
                }
                lifeRow[cellX] = nextRow[cellX];
                if (meatRow[cellX] != 0) {
                    int left = Math.max((meatRow[cellX] & 0xFF) - MEAT_DECAY, 0);
                    meatRow[cellX] = (byte) left;
                    if (left == 0) {
                        meatCellCount--;
                    }
                }
            }
        }
    }

    /** Plants around one cell: its eight neighbours, over the edges of the world as well. */
    private int plantsAround(int cellY, int cellX) {
        int above = cellY == 0 ? rows() - 1 : cellY - 1;
        int below = cellY + 1 == rows() ? 0 : cellY + 1;
        int left = cellX == 0 ? columns() - 1 : cellX - 1;
        int right = cellX + 1 == columns() ? 0 : cellX + 1;
        byte[] lifeAbove = state[above];
        byte[] lifeRow = state[cellY];
        byte[] lifeBelow = state[below];
        return (lifeAbove[left] != 0 ? 1 : 0) + (lifeAbove[cellX] != 0 ? 1 : 0)
                + (lifeAbove[right] != 0 ? 1 : 0) + (lifeRow[left] != 0 ? 1 : 0)
                + (lifeRow[right] != 0 ? 1 : 0) + (lifeBelow[left] != 0 ? 1 : 0)
                + (lifeBelow[cellX] != 0 ? 1 : 0) + (lifeBelow[right] != 0 ? 1 : 0);
    }

    /**
     * Plant that reproduces into an empty cell: the adult plant around it with the most life,
     * packed as {@code life << 8 | species}. Children and old plants pack as zero and lose to an
     * adult, so a cell beside a fresh ring of newborns does not give birth. Answers zero as well
     * when every plant around is a child or too old, and then the cell does not give birth either.
     */
    private int parentAround(int cellY, int cellX) {
        int above = cellY == 0 ? rows() - 1 : cellY - 1;
        int below = cellY + 1 == rows() ? 0 : cellY + 1;
        int left = cellX == 0 ? columns() - 1 : cellX - 1;
        int right = cellX + 1 == columns() ? 0 : cellX + 1;
        byte[] lifeAbove = state[above];
        byte[] lifeRow = state[cellY];
        byte[] lifeBelow = state[below];
        byte[] plantAbove = background[above];
        byte[] plantRow = background[cellY];
        byte[] plantBelow = background[below];
        return Math.max(Math.max(alive(lifeAbove, plantAbove, left), alive(lifeAbove, plantAbove, cellX)),
                Math.max(Math.max(alive(lifeAbove, plantAbove, right), alive(lifeRow, plantRow, left)),
                        Math.max(Math.max(alive(lifeRow, plantRow, right), alive(lifeBelow, plantBelow, left)),
                                Math.max(alive(lifeBelow, plantBelow, cellX),
                                        alive(lifeBelow, plantBelow, right)))));
    }

    /**
     * One neighbour packed as {@code life << 8 | species}, so that the biggest packed value is the
     * neighbour with the most life. A child, a plant too old and an empty cell all pack as zero:
     * only an adult between {@link #OLD_LIFE} and {@link #MATURE_LIFE} reproduces.
     */
    private static int alive(byte[] life, byte[] plants, int cellX) {
        int neighbour = life[cellX] & 0xFF;
        return neighbour >= OLD_LIFE && neighbour < MATURE_LIFE
                ? neighbour << 8 | (plants[cellX] & 0xFF) : 0;
    }

    /** Drops a new island: a few cells of one plant, inside a square of three by three. */
    private void seed(Random random) {
        int species = PLANTS[random.nextInt(PLANTS.length)];
        int centreX = random.nextInt(columns());
        int centreY = random.nextInt(rows());
        plant(centreX, centreY, species);
        for (int cell = 1; cell < ISLAND_CELLS; cell++) {
            int cellX = (centreX + random.nextInt(3) - 1 + columns()) % columns();
            int cellY = (centreY + random.nextInt(3) - 1 + rows()) % rows();
            plant(cellX, cellY, species);
        }
    }

    /** Puts one cell of a plant on a cell of the grid, unless a plant is already there. */
    private void plant(int cellX, int cellY, int species) {
        if (state[cellY][cellX] == 0) {
            background[cellY][cellX] = (byte) species;
            state[cellY][cellX] = (byte) MAX_INTENSITY;
            plantCells[species]++;
        }
    }

    /**
     * Paints the whole picture: the background first and every organism on top of it. Painting
     * does not ask the model anything, so the picture is always the state of the last paint.
     */
    void paint() {
        paintBackground();
        // Backwards, so that the organism added first is stamped last and stays on top.
        for (int i = organisms.size() - 1; i >= 0; i--) {
            stamp(organisms.get(i));
        }
    }

    /**
     * Writes the colour of every cell of the background, one cell at a time: the colour of the
     * cell is worked out once and written into every pixel row of its block. An empty cell takes
     * the colour of the empty grid; a cell with a plant takes that colour mixed towards the
     * colour of the plant by the life the plant still has.
     */
    private void paintBackground() {
        byte[] empty = Palette.MATRIX[Palette.BACKGROUND.getIndex()];
        for (int cellY = 0; cellY < rows(); cellY++) {
            int startY = cellY * cellSize;
            int cellHeight = Math.min(cellSize, height - startY);
            for (int cellX = 0; cellX < columns(); cellX++) {
                byte[] color = groundColor(cellY, cellX, empty);
                // The last column of cells is short when the width is not a multiple.
                int blockPixels = Math.min(cellSize, width - cellX * cellSize)
                        * BYTES_PER_PIXEL;
                int startX = cellX * cellSize;
                for (int y = 0; y < cellHeight; y++) {
                    int position = ((startY + y) * width + startX) * BYTES_PER_PIXEL;
                    int end = position + blockPixels;
                    while (position < end) {
                        frameBuffer[position++] = color[0];
                        frameBuffer[position++] = color[1];
                        frameBuffer[position++] = color[2];
                        frameBuffer[position++] = color[3];
                    }
                }
            }
        }
    }

    /**
     * Writes one organism: its animated picture first, trailing behind the way it faces and
     * moved on to its next frame, and its body on top of it.
     */
    private void stamp(Organism organism) {
        stampAnimation(organism);
        Sprite sprite = organism.getSprite();
        stamp(sprite, sprite.frameOf(organism.getDirection()), organism.left(), organism.top(),
                organism.getColor(), organism.getEnergy());
    }

    /**
     * Stamps the animated sprite behind the body: its frame is centred one body and one frame
     * along the opposite of the direction, so the flagellum starts at the rear edge of the
     * body, and then the frame of the animation moves on. An organism with no flagellum has no
     * animation and nothing is stamped.
     */
    private void stampAnimation(Organism organism) {
        Sprite animation = organism.getAnimation();
        if (animation == null) {
            return;
        }
        Organism.Direction behind = organism.getDirection().opposite();
        int reach = organism.getSprite().getWidth() / 2 + animation.getWidth() / 2 - 1;
        double length = Math.hypot(behind.dx(), behind.dy());
        int x = (int) Math.round(organism.getX() + behind.dx() * reach / length);
        int y = (int) Math.round(organism.getY() + behind.dy() * reach / length);
        stamp(animation, animation.frameOf(organism.getDirection()),
                x - animation.getWidth() / 2, y - animation.getHeight() / 2,
                organism.getColor(), organism.getEnergy());
        animation.nextFrame();
    }

    /**
     * Writes the colour and the intensity of one frame of a sprite over the cells its square
     * covers, over the edges of the closed world as well: the part of a frame that falls past the
     * right edge is painted on the left one, and the part past the bottom edge on the top one, so
     * a bacterium ends up whole however close to an edge it lies. The cells under the outline fade
     * with the energy; the outline itself keeps all its intensity while there is
     * {@link #SOLID_FADE} energy or more, and fades as well under that, down to nothing at none, so
     * a bacterium that starves dims out instead of vanishing in one tick.
     */
    private void stamp(Sprite sprite, int frame, int left, int top, byte[] color, float energy) {
        double fade = energy / MAX_INTENSITY;
        double solid = Math.min(1, energy / (double) SOLID_FADE);
        for (int row = 0; row < sprite.getHeight(); row++) {
            int cellY = wrap(top + row, rows());
            for (int column = 0; column < sprite.getWidth(); column++) {
                int intensity = sprite.getIntensity(frame, column, row);
                if (intensity == 0) {
                    continue;
                }
                intensity = (int) (intensity * (intensity == MAX_INTENSITY ? solid : fade));
                if (intensity == 0) {
                    continue;
                }
                int cellX = wrap(left + column, columns());
                writeBlock(cellX, cellY, fadeTowards(cellX, cellY, color, intensity));
            }
        }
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
     * Colour of one cell of the background: the colour of the empty grid plus the share of the
     * distance to the colour of its meat, or of its plant when there is no meat, that the life
     * still covers, painted at {@link #PAINT_PERCENT}.
     *
     * @param cellY row of the cell in the grid
     * @param cellX column of the cell in the grid
     * @param empty colour of the empty grid, in BGRA
     */
    private byte[] groundColor(int cellY, int cellX, byte[] empty) {
        int meatLife = meat[cellY][cellX] & 0xFF;
        if (meatLife != 0) {
            return mix(empty, 0, Palette.MATRIX[Palette.PINK.getIndex()],
                    meatLife * PAINT_PERCENT / 100);
        }
        int life = state[cellY][cellX] & 0xFF;
        if (life == 0) {
            return empty;               // nothing on the cell: it keeps the colour of the empty grid
        }
        return mix(empty, 0, Palette.MATRIX[background[cellY][cellX]],
                life * PAINT_PERCENT / 100);
    }

    /**
     * Colour of one cell of an organism: the colour already painted for the cell plus the share
     * of the distance to the colour of the organism that the intensity still covers.
     *
     * @param cellX     column of the cell in the grid
     * @param cellY     row of the cell in the grid
     * @param color     colour the organism paints, in BGRA
     * @param intensity intensity left on the cell, between 0 and {@link #MAX_INTENSITY}
     */
    private byte[] fadeTowards(int cellX, int cellY, byte[] color, int intensity) {
        int position = (cellY * width + cellX) * cellSize * BYTES_PER_PIXEL;
        return mix(frameBuffer, position, color, intensity);
    }

    /**
     * {@code start + (color - start) * intensity / MAX_INTENSITY}: how far the cell travels from
     * the colour it has to the colour being painted over it. The array returned is reused by the
     * next call, so neither the palette nor the picture is ever written to.
     *
     * @param start     bytes to mix from, in BGRA: the empty colour, or the pixel already painted
     * @param offset    first byte of {@code start} to read
     * @param color     colour being painted, in BGRA
     * @param intensity part of the distance covered, between 0 and {@link #MAX_INTENSITY}
     */
    private byte[] mix(byte[] start, int offset, byte[] color, int intensity) {
        for (int channel = 0; channel < 3; channel++) {
            int from = start[offset + channel] & 0xFF;
            int distance = (color[channel] & 0xFF) - from;
            colorBuffer[channel] = (byte) (from + distance * intensity / MAX_INTENSITY);
        }
        colorBuffer[3] = (byte) 0xFF;    // the alpha is always opaque, nothing is transparent
        return colorBuffer;
    }

    /**
     * Expands one cell into the framebuffer as a solid block of its colour, clipping the block
     * at the edges of the picture. The alpha travels with the colour, so the picture remains
     * opaque.
     */
    private void writeBlock(int cellX, int cellY, byte[] color) {
        int startY = cellY * cellSize;
        int cellHeight = Math.min(cellSize, height - startY);
        int startX = cellX * cellSize;
        int blockPixels = Math.min(cellSize, width - startX) * BYTES_PER_PIXEL;
        for (int y = 0; y < cellHeight; y++) {
            int position = ((startY + y) * width + startX) * BYTES_PER_PIXEL;
            int end = position + blockPixels;
            while (position < end) {
                frameBuffer[position++] = color[0];
                frameBuffer[position++] = color[1];
                frameBuffer[position++] = color[2];
                frameBuffer[position++] = color[3];
            }
        }
    }
}
