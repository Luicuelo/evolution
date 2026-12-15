package evolution;

/**
 * Builds every sprite the world draws. Each method returns the frames of a creature, so one
 * instance serves every organism that looks the same and the caller only has to stamp it.
 */
final class SpriteFactory {
    /** Intensity written where an outline covers a cell with everything it has. */
    private static final int SOLID = 255;
    /** Intensity written where an outline leaves the cell alone. */
    private static final int EMPTY = 0;

    /**
     * Bacterium, one string per row and one character per cell: five cells wide and twelve
     * tall, rounded at both ends.
     */
    private static final String[] BACTERIA = {
            // Rounded top.
            " ### ",
            // Straight body.
            "#***#",
            "#***#",
            "#***#",
            "#***#",
            "#***#",
            "#***#",
            "#***#",
            "#***#",
            "#***#",
            "#***#",
            // Rounded bottom.
            " ### "
    };

    /**
     * The same bacterium turned forty-five degrees, drawn by hand because the turn of the
     * upright one leaves holes in its contour. Twelve cells each way, the two ends rounded.
     */
    private static final String[] BACTERIA_DIAGONAL = {
            "            ",
            "       ###  ",
            "      #***# ",
            "     #****# ",
            "    #*****# ",
            "   #*****#  ",
            "  #*****#   ",
            " #*****#    ",
            " #****#     ",
            " #***#      ",
            "  ###       ",
            "            "
    };

    /**
     * Flagellum, ten cells tall and five wide, in its four frames of the wave: the first one
     * hangs straight down behind a bacterium facing north, the others ripple it.
     */
    private static final String[][] FLAGELLUM = {
            {
                    "  ***",
                    "  ** ",
                    "  *  ",
                    " *   ",
                    "**   ",
                    " *   ",
                    "  *  ",
                    "   * ",
                    "  *  ",
                    " *   "
            },
            {
                    "  ***",
                    "  ** ",
                    "  *  ",
                    " *   ",
                    " **  ",
                    " *   ",
                    "  *  ",
                    "   * ",
                    "  *  ",
                    "   * "
            },
            {
                    "  ***",
                    "  ** ",
                    "  *  ",
                    "  ** ",
                    "  *  ",
                    " **  ",
                    "  *  ",
                    "   * ",
                    "  *  ",
                    " *   "
            },
            {
                    "  ***",
                    "  ** ",
                    "  *  ",
                    "  *  ",
                    " **  ",
                    " **  ",
                    "  *  ",
                    "   * ",
                    "  *  ",
                    "  *  "
            }
    };

    /**
     * The four frames of the flagellum for each of the eight directions, in the order of
     * {@link Organism.Direction}: direction by direction, its four frames one after another.
     */
    private static final int[][][] FLAGELLUM_FRAMES = flagellumFrames();

    /**
     * A bacterium: upright, leaning right, lying flat and leaning left, in that order, each one
     * assigned to the directions it paints. The picture is the same for every bacterium, so it
     * is built once.
     */
    Sprite getBacteria() {
        int[][] outline = mask(BACTERIA);
        int[][] diagonal = mask(BACTERIA_DIAGONAL);
        int[][][] frames = {
                rotate(outline, 0),
                diagonal,
                rotate(outline, 90),
                rotate(diagonal, 90)
        };
        Sprite bacterium = new Sprite(frames);
        bacterium.setFrameForDirection(Organism.Direction.N, 0);
        bacterium.setFrameForDirection(Organism.Direction.S, 0);
        bacterium.setFrameForDirection(Organism.Direction.NE, 1);
        bacterium.setFrameForDirection(Organism.Direction.SW, 1);
        bacterium.setFrameForDirection(Organism.Direction.E, 2);
        bacterium.setFrameForDirection(Organism.Direction.W, 2);
        bacterium.setFrameForDirection(Organism.Direction.SE, 3);
        bacterium.setFrameForDirection(Organism.Direction.NW, 3);
        return bacterium;
    }

    /**
     * A flagellum: the four frames of the wave turned for all eight directions. Every organism
     * gets its own copy because the frame of the animation is state of the sprite.
     */
    Sprite getFlagellum() {
        Organism.Direction[] directions = Organism.Direction.values();
        int framesPerDirection = FLAGELLUM.length;
        Sprite flagellum = new Sprite(FLAGELLUM_FRAMES);
        for (int i = 0; i < directions.length; i++) {
            flagellum.setFrameForDirection(directions[i], i * framesPerDirection);
        }
        return flagellum;
    }

    /** The flagellum frames: each of the four phases turned for each of the eight directions. */
    private static int[][][] flagellumFrames() {
        int directions = Organism.Direction.values().length;
        int framesPerDirection = FLAGELLUM.length;
        int[][][] frames = new int[directions * framesPerDirection][][];
        for (int direction = 0; direction < directions; direction++) {
            for (int phase = 0; phase < framesPerDirection; phase++) {
                int[][] frame = mask(FLAGELLUM[phase]);
                frames[direction * framesPerDirection + phase] =
                        turnCurve(frame, direction * 360 / directions);
            }
        }
        return frames;
    }

    /** Turns an outline into a frame of intensities, indexed x then y. */
    private static int[][] mask(String[] rows) {
        int height = rows.length;
        int width = rows[0].length();
        int[][] frame = new int[width][height];
        for (int y = 0; y < height; y++) {
            if (rows[y].length() != width) {
                throw new IllegalArgumentException(
                        "Every row of an outline must be " + width + " cells long");
            }
            for (int x = 0; x < width; x++) {
                frame[x][y] = intensityOf(rows[y].charAt(x));
            }
        }
        return frame;
    }

    /**
     * Intensity each character of an outline stands for: {@code #} is the whole colour,
     * {@code *} three quarters of it, {@code X} a half, {@code x} a quarter and {@code .} a
     * fifteen per cent, which is enough to draw a faint contour around a solid body. Any other
     * character, a space above all, leaves the cell alone.
     */
    private static int intensityOf(char mark) {
        int percent = switch (mark) {
            case '#' -> 100;
            case '*' -> 75;
            case 'X' -> 50;
            case 'x' -> 25;
            case '.' -> 15;
            default -> 0;             // any other character leaves the cell alone (EMPTY)
        };
        return (int) Math.round(SOLID * percent / 100.0);
    }

    /**
     * Turns a frame clockwise by the given degrees and centres it in a square as big as its
     * longest side, so every frame of a sprite comes out with the same size.
     *
     * <p>Two passes over the frame. The first one walks it row by row and, every time a row
     * ends a run of solid cells, turns the two ends of that run and draws the segment between
     * them on the result. The second one fills every row of the result between the leftmost
     * and the rightmost cell the first pass painted: the segments alone leave thin gaps,
     * because consecutive rows of the frame land further apart than the diagonals of the grid.
     *
     * <p>The turn goes about the centre of the frame and lands centred in the square, so a
     * multiple of ninety degrees maps every cell onto one cell and comes out exact. See
     * {@link #turn} for why the cells count by their centre and not by their index.
     *
     * @param frame   outline to turn, indexed x then y
     * @param degrees turn in degrees, clockwise on screen
     * @return a square frame as big as the longest side of the one given
     */
    static int[][] rotate(int[][] frame, int degrees) {
        int width = frame.length;
        int height = frame[0].length;
        int size = Math.max(width, height);
        double radians = Math.toRadians(degrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        int[][] rotated = new int[size][size];

        // First pass: one turned segment for every run of cells of a row that share a value.
        for (int y = 0; y < height; y++) {
            int x = 0;
            while (x < width) {
                int intensity = frame[x][y];
                if (intensity == EMPTY) {
                    x++;
                    continue;
                }
                int start = x;
                while (x < width && frame[x][y] == intensity) {
                    x++;
                }
                int[] from = turn(start, y, cos, sin, width, height, size);
                int[] to = turn(x - 1, y, cos, sin, width, height, size);
                drawLine(rotated, from[0], from[1], to[0], to[1], intensity);
            }
        }

        // Second pass: join, row by row, the ends the first pass left on the result. The gap
        // between them is the inside of the shape, so it takes the faintest value of the row.
        for (int y = 0; y < size; y++) {
            int first = -1;
            int last = -1;
            int faintest = SOLID;
            for (int x = 0; x < size; x++) {
                if (rotated[x][y] != EMPTY) {
                    if (first < 0) {
                        first = x;
                    }
                    last = x;
                    faintest = Math.min(faintest, rotated[x][y]);
                }
            }
            for (int x = first + 1; x < last; x++) {
                if (rotated[x][y] == EMPTY) {
                    rotated[x][y] = faintest;
                }
            }
        }
        return rotated;
    }

    /**
     * Turns a thin curve clockwise by the given degrees and centres it in a square big enough to
     * hold it in every direction. Only the runs of each row and the steps between one row and the
     * next are drawn: unlike {@link #rotate}, it fills nothing between the ends of a row, because
     * the inside of a curve is not a solid body.
     *
     * @param frame   curve to turn, indexed x then y
     * @param degrees turn in degrees, clockwise on screen
     * @return a square frame big enough for the turned curve
     */
    private static int[][] turnCurve(int[][] frame, int degrees) {
        int width = frame.length;
        int height = frame[0].length;
        int size = (int) Math.ceil((width + height) / Math.sqrt(2));
        double radians = Math.toRadians(degrees);
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        int[][] turned = new int[size][size];
        int[] previous = null;
        for (int y = 0; y < height; y++) {
            int first = -1;
            int last = -1;
            int intensity = EMPTY;
            for (int x = 0; x < width; x++) {
                if (frame[x][y] != EMPTY) {
                    if (first < 0) {
                        first = x;
                    }
                    last = x;
                    intensity = frame[x][y];
                }
            }
            if (first < 0) {
                continue;
            }
            int[] from = turn(first, y, cos, sin, width, height, size);
            int[] to = turn(last, y, cos, sin, width, height, size);
            drawLine(turned, from[0], from[1], to[0], to[1], intensity);
            int[] middle = turn((first + last) / 2.0, y, cos, sin, width, height, size);
            if (previous != null) {
                drawLine(turned, previous[0], previous[1], middle[0], middle[1], intensity);
            }
            previous = middle;
        }
        return turned;
    }

    /**
     * Turns the centre of a cell of the frame about the centre of the frame and answers the
     * cell of the square it lands on.
     *
     * <p>The matrix {@code x·cos - y·sin}, {@code x·sin + y·cos} is applied to the vector that
     * goes from the centre of the frame, {@code (width/2, height/2)}, to the cell, and the
     * result is measured again from the centre of the square, {@code (size/2, size/2)}.
     * Turning about the centre of a frame that is not square would push it out of a square of
     * its longest side; measuring from the centre of the square puts it back in the middle.
     *
     * <p>A cell counts by its centre, not by its index: cell {@code i} fills the span
     * {@code [i, i+1)}, so its centre is {@code i + 0.5}, and the middle of a frame twelve
     * cells tall is 6, where no index falls. Turning the index against {@code height/2} mixes
     * an index with a geometric centre, and then the row {@code y = 0} of a 5x12 frame lands on
     * 12: one past the end of a matrix that goes from 0 to 11, so the whole row is lost. That
     * is the reason for the half cell added here, and for {@link #cell} taking it back: the
     * turn goes from point to point, and the point that comes out is rounded down to the cell
     * that contains it.
     */
    private static int[] turn(double cellX, double cellY, double cos, double sin,
            int width, int height, int size) {
        double dx = cellX + 0.5 - width / 2.0;
        double dy = cellY + 0.5 - height / 2.0;
        return new int[] {
                cell(dx * cos - dy * sin + size / 2.0),
                cell(dx * sin + dy * cos + size / 2.0)
        };
    }

    /**
     * The cell that holds a point, rounded down.
     *
     * <p>A quarter turn does not give a cosine of zero but of some 6e-17, and a point that
     * should land on the border between two cells, on 4, comes out as 3.9999999999999996: cut
     * down it falls into the cell below, and a frame whose width leaves the turn on whole
     * cells loses a row. The tolerance takes it back where it belongs.
     */
    private static int cell(double point) {
        return (int) Math.floor(point + 1e-9);
    }

    /** Draws a straight run of cells from one cell of the frame to another. */
    private static void drawLine(int[][] frame, int fromX, int fromY, int toX, int toY,
            int intensity) {
        int dx = Math.abs(toX - fromX);
        int dy = Math.abs(toY - fromY);
        int stepX = fromX < toX ? 1 : -1;
        int stepY = fromY < toY ? 1 : -1;
        int error = dx - dy;
        int x = fromX;
        int y = fromY;
        while (true) {
            if (x >= 0 && x < frame.length && y >= 0 && y < frame[0].length) {
                frame[x][y] = intensity;
            }
            if (x == toX && y == toY) {
                return;
            }
            int twiceError = 2 * error;
            if (twiceError > -dy) {
                error -= dy;
                x += stepX;
            }
            if (twiceError < dx) {
                error += dx;
                y += stepY;
            }
        }
    }
}
