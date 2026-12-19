package evolution;

import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

/**
 * The quantities of the world over time, as a row of dots: one column of the plot per sample and
 * a dot of the series in it, so that every dot is glued to the one of the sample before it. Under
 * the plot, a box per series switches it on and off, so that the column can be given to the two
 * curves being compared; the colour of each series is the one of its line of the legend.
 *
 * <p>Every series has a fixed top of its own, which is the height the whole plot stands for, and
 * that top is never moved while the world runs: a value paints at the fraction of the height its
 * top says, so a dot already painted stays where it is when the next samples arrive. The series
 * of one family share their top — the six counts of bacteria and the four of plant and meat —
 * because they are measured in the same unit and only together they say which one wins ground:
 * one goes up as another goes down. A value over its top is painted on the top edge.
 *
 * <p>The history is a ring of the last {@link #SAMPLES} samples, one per column: while the run is
 * shorter the row grows from the left, and once it is longer the oldest column slides out.
 */
final class Chart extends VBox {
    /** Width of the plot in pixels. */
    private static final int WIDTH = 340;
    /**
     * Height of the whole tool in pixels, boxes included: as tall as the inspector that replaces
     * it, so that the column of tools does not change size when one gives way to the other.
     */
    private static final int HEIGHT = 400;
    /** Height of the boxes that switch the series on and off, in pixels: three rows of them. */
    private static final int CHECKS = 68;
    /** Height of the canvas: the plot and the legend over it. */
    private static final int PLOT_HEIGHT = HEIGHT - CHECKS;
    /** Pixels above the plot where the legend of the series is written, one line each. */
    private static final int LEGEND = 138;
    /** Pixels between two lines of the legend. */
    private static final int LINE = 13;
    /** Pixels between the plot and the border of the canvas. */
    private static final int MARGIN = 6;
    /**
     * Samples kept: one per column of the plot, the oldest making room for the newest, so that no
     * two consecutive dots are further apart than a pixel.
     */
    private static final int SAMPLES = WIDTH - 2 * MARGIN;
    /** Series drawn, in the order of every sample, and the colour each one paints. */
    private static final String[] NAMES = {"yellow", "green", "blue", "scavengers", "herbivores",
            "predators", "plant yellow", "plant green", "plant blue", "meat"};
    private static final Palette[] COLORS = {
            Palette.YELLOW, Palette.LIME, Palette.LIGHTSKYBLUE, Palette.SADDLEBROWN, Palette.WHITE,
            Palette.RED, Palette.DARKGOLDENROD, Palette.LIGHTGREEN, Palette.PURPLE, Palette.PINK};
    /**
     * Series of the scavengers, the herbivores and the meat: the ones switched on when the chart is
     * built.
     */
    private static final int SCAVENGERS = 3;
    private static final int HERBIVORES = 4;
    private static final int MEAT = 9;
    /**
     * Value each series paints on the top edge of the plot, and the one the legend writes after
     * the slash. Fixed for the whole run and never moved, which is what keeps painted dots still.
     * The series of a family share it, because they are counts of the same unit: 2 000 bacteria —
     * the world reaches some 1 600 in long runs — and 80 000 cells of plant or meat, where plant
     * reaches 65 000 and meat 38 000 in thirty thousand ticks.
     */
    private static final int[] TOPS = {
            2000, 2000, 2000, 2000, 2000, 2000, 80000, 80000, 80000, 80000};

    private final Canvas canvas = new Canvas(WIDTH, PLOT_HEIGHT);
    /** Box of each series, in the order of {@link #NAMES}. */
    private final CheckBox[] boxes = new CheckBox[NAMES.length];
    /** Value of each series of each sample of the ring. */
    private final int[][] values = new int[NAMES.length][SAMPLES];
    /** Place of the ring where the next sample is written. */
    private int next;
    /** Samples the ring holds, from zero to {@link #SAMPLES}. */
    private int count;

    Chart() {
        setPrefSize(WIDTH, HEIGHT);
        setMinSize(WIDTH, HEIGHT);
        setMaxSize(WIDTH, HEIGHT);
        FlowPane checks = new FlowPane(6, 2);
        checks.setPrefWrapLength(WIDTH - 2 * MARGIN);
        checks.setPadding(new Insets(2, 0, 0, MARGIN));
        for (int series = 0; series < NAMES.length; series++) {
            boxes[series] = new CheckBox(NAMES[series]);
            boxes[series].setSelected(series == SCAVENGERS || series == HERBIVORES
                    || series == MEAT);
            boxes[series].setStyle("-fx-font-size: 11px;");
            boxes[series].selectedProperty().addListener((property, before, after) -> paint());
            checks.getChildren().add(boxes[series]);
        }
        getChildren().addAll(canvas, checks);
    }

    /**
     * Adds one sample of the world to the ring: the living bacteria of each plant species, the
     * scavengers, the herbivores and the predators, and the cells of plant of each species and of
     * meat.
     */
    void record(int yellow, int green, int blue, int scavengers, int herbivores, int predators,
            int plantYellow, int plantGreen, int plantBlue, int meat) {
        values[0][next] = yellow;
        values[1][next] = green;
        values[2][next] = blue;
        values[3][next] = scavengers;
        values[4][next] = herbivores;
        values[5][next] = predators;
        values[6][next] = plantYellow;
        values[7][next] = plantGreen;
        values[8][next] = plantBlue;
        values[9][next] = meat;
        next = (next + 1) % SAMPLES;
        count = Math.min(count + 1, SAMPLES);
    }

    /** Forgets every sample, so that a world started over does not keep the history of the old one. */
    void reset() {
        next = 0;
        count = 0;
    }

    /**
     * Paints the legend and the series that are switched on, one column per sample from the oldest,
     * each one at the fraction of the height its fixed top says: a dot of one pixel on every column
     * and a segment from the column to the one before it, so that a jump between two samples is a
     * line and not a hole. Every height is rounded to a whole pixel and every segment runs between
     * the centres of two pixels, which is what keeps a line one pixel wide instead of a soft smear:
     * a fractional coordinate makes the canvas paint an antialiased ghost of the line either side.
     */
    void paint() {
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.setFill(Color.BLACK);
        graphics.fillRect(0, 0, WIDTH, PLOT_HEIGHT);
        graphics.setFont(Font.font("Monospaced", 11));
        paintLegend(graphics);
        if (count == 0) {
            return;
        }
        double left = MARGIN;
        double right = WIDTH - MARGIN;
        double top = LEGEND;
        double bottom = PLOT_HEIGHT - MARGIN;
        graphics.setStroke(Color.web("#404040"));
        graphics.setLineWidth(1);
        graphics.strokeRect(left + 0.5, top + 0.5, right - left - 1, bottom - top - 1);
        for (int series = 0; series < NAMES.length; series++) {
            if (!boxes[series].isSelected()) {
                continue;
            }
            Color color = color(COLORS[series]);
            graphics.setFill(color);
            graphics.setStroke(color);
            graphics.setLineWidth(1);
            double previousY = bottom - 1;
            for (int i = 0; i < count; i++) {
                int at = place(i);
                double share = (double) values[series][at] / TOPS[series];
                double y = bottom - Math.min(share, 1) * (bottom - top);
                y = Math.min(Math.max(Math.rint(y), top), bottom - 1);
                if (i > 0) {
                    graphics.strokeLine(left + i - 0.5, previousY + 0.5, left + i + 0.5, y + 0.5);
                }
                graphics.fillRect(left + i, y, 1, 1);
                previousY = y;
            }
        }
    }

    /**
     * One line per series: its colour, its name, its current value, the top its height stands for
     * — the number a dot on the top edge is worth — and the share of its value in the total of its
     * family: the living bacteria for the six series of bacteria and the cells of plant and meat
     * for the four of food. The line of a series that is switched off is written in grey, so that
     * the legend still says what it is without pretending to be painted.
     */
    private void paintLegend(GraphicsContext graphics) {
        int bacteria = last(0) + last(1) + last(2) + last(3) + last(5);
        int food = last(6) + last(7) + last(8) + last(9);
        for (int series = 0; series < NAMES.length; series++) {
            double line = 4 + series * LINE;
            graphics.setFill(boxes[series].isSelected()
                    ? color(COLORS[series]) : Color.web("#606060"));
            graphics.fillRect(MARGIN + 2, line + 1, 8, 8);
            int total = series < 6 ? bacteria : food;
            int value = last(series);
            int share = total == 0 ? 0 : (int) Math.round(100.0 * value / total);
            graphics.fillText(NAMES[series] + " " + value + " / " + TOPS[series] + " / "
                    + share + "%", MARGIN + 16, line + 10);
        }
    }

    /** Current value of a series: the one of the newest sample of the window. */
    private int last(int series) {
        return count == 0 ? 0 : values[series][newest()];
    }

    /** Place in the ring of the newest sample of the window. */
    private int newest() {
        return place(count - 1);
    }

    /** Place in the ring of the sample that comes after {@code sample} of the window's order. */
    private int place(int sample) {
        return (next - count + sample + SAMPLES) % SAMPLES;
    }

    /**
     * The colour of one palette entry as the canvas wants it. Only the bytes are read: the palette
     * is shared with the framebuffer of the world and is never written to from here.
     */
    private static Color color(Palette palette) {
        byte[] bytes = palette.getBytes();
        return Color.rgb(bytes[2] & 0xFF, bytes[1] & 0xFF, bytes[0] & 0xFF);
    }
}
