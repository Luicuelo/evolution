package evolution;

import java.util.Locale;

import evolution.Genome.Action;
import evolution.Genome.Stimulus;
import evolution.Simulation.Kind;

import javafx.geometry.Insets;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

/**
 * The mean genome of one kind of bacterium — herbivores, scavengers or predators —, under the
 * tools: a switch button each picks the kind, the living bacteria of it are counted and, for every
 * stimulus, the panel writes the share of every action in the chromosomes of that stimulus of that
 * kind, every action of its alphabet with its whole per cent in two positions — a zero as 00 % —
 * and an empty stimulus as a dash, so the panel reads as the detail of the inspector summed over
 * every living bacterium of the kind and a line keeps its width from one sample to the next. Each
 * action is painted in the colour of its share: red under the even share, green over it and ochre
 * at the even share itself, so the ones the kind bets on stand out at a glance. Over the buttons
 * sits the legend of the action codes, the same one the detail of the inspector reads, always
 * visible because it serves both panels.
 *
 * <p>The lines are painted on a canvas and not written in a list: the longest one — a stimulus
 * with six actions — fits in the column without wrapping, so a line is always one line.
 *
 * <p>The sums the panel divides are kept by the simulation, which adds the genes of a bacterium
 * when it is born and takes them away when it dies, so reading the panel never walks the world.
 */
final class Averages extends VBox {
    /** Width of the panel in pixels, the same as the column it sits in. */
    private static final int WIDTH = 340;
    /** Padding of the panel on each side in pixels, which the canvas leaves out. */
    private static final int SIDE = 8;
    /** Width of the canvas: the column less the two sides. */
    private static final int CANVAS_WIDTH = WIDTH - 2 * SIDE;
    /** Pixels between the border of the canvas and the text. */
    private static final int MARGIN = 4;
    /** Pixels between two lines of the mean genome. */
    private static final int LINE = 13;
    /** Pixels from the top of a line to its baseline. */
    private static final int ASCENT = 10;
    /** Stimuli the panel writes a line for, in the order of their ordinals. */
    private static final Stimulus[] STIMULI = Stimulus.values();
    /** Height of the canvas: one line per stimulus and the margin above and below. */
    private static final int CANVAS_HEIGHT = 2 * MARGIN + STIMULI.length * LINE;
    /** Columns the name of a stimulus is padded to, so that its line of actions lines up. */
    private static final int STIMULUS_WIDTH = 10;
    /**
     * Order the actions are written in, in the legend and in every line: first what the bacterium
     * does with its food and its neighbours — eat, attack, split —, then the four turns together
     * and walking last.
     */
    private static final Action[] ORDER = {
            Action.EAT, Action.ATTACK, Action.SPLIT,
            Action.TURN_TO, Action.TURN_AWAY, Action.TURN_LEFT, Action.TURN_RIGHT,
            Action.ADVANCE};
    /**
     * Size of the letters of the panel in pixels: ten, so that a line of six actions fits in the
     * canvas without touching its border.
     */
    private static final int FONT_SIZE = 10;
    /** Font the lines are painted with. */
    private static final Font FONT = Font.font("Monospaced", FONT_SIZE);
    /**
     * Width one letter of the font takes in pixels, measured on a long run: the canvas has no text
     * metrics of its own and one letter rounded would pile up along the line.
     */
    private static final double LETTER = measure(FONT);
    /** Colours of an action of a line: red at nothing, green at the whole and ochre in between. */
    private static final Color BELOW = color(Palette.RED);
    private static final Color EVEN = color(Palette.DARKGOLDENROD);
    private static final Color ABOVE = color(Palette.DARKGREEN);

    private final ToggleGroup kinds = new ToggleGroup();
    private final Label glossaryLabel = new Label(glossary());
    private final Label count = new Label();
    private final Canvas canvas = new Canvas(CANVAS_WIDTH, CANVAS_HEIGHT);
    /** Told when another kind is picked, so that the panel is rewritten before the next tick. */
    private Runnable onKind;

    Averages() {
        setSpacing(4);
        setPadding(new Insets(4, SIDE, 4, SIDE));
        setPrefWidth(WIDTH);
        setMinWidth(WIDTH);
        HBox buttons = new HBox(6);
        for (Kind kind : Kind.values()) {
            ToggleButton button = new ToggleButton(kind.getLabel());
            button.setUserData(kind);
            button.setToggleGroup(kinds);
            button.setSelected(kind == Kind.HERBIVORE);
            buttons.getChildren().add(button);
        }
        kinds.selectedToggleProperty().addListener((property, previous, chosen) -> {
            if (chosen == null) {
                if (previous != null) {
                    previous.setSelected(true);     // a kind is always picked
                }
                return;
            }
            if (onKind != null) {
                onKind.run();
            }
        });
        glossaryLabel.setStyle("-fx-font-family: monospace; -fx-font-size: 10px;");
        getChildren().addAll(glossaryLabel, buttons, count, canvas);
    }

    /** The kind whose mean genome the panel shows: the one of the switch button that is on. */
    Kind kind() {
        return kinds.getSelectedToggle() == null ? Kind.HERBIVORE
                : (Kind) kinds.getSelectedToggle().getUserData();
    }

    /** Called when another kind is picked, so that the panel can be written before the next tick. */
    void setOnKind(Runnable onKind) {
        this.onKind = onKind;
    }

    /**
     * Writes the mean genome of the chosen kind and counts its living bacteria.
     *
     * @param sums sums of genes of every action of every stimulus of the kind, by their ordinals
     * @param bacteria living bacteria of the kind
     */
    void show(int[][] sums, int bacteria) {
        count.setText(kind().getLabel() + ": " + bacteria);
        paint(sums);
    }

    /**
     * Paints the mean genome: one line per stimulus, the whole canvas cleared on every sample so
     * that no line can wrap nor keep the letters of the sample before.
     */
    private void paint(int[][] sums) {
        GraphicsContext graphics = canvas.getGraphicsContext2D();
        graphics.setFill(Color.WHITE);
        graphics.fillRect(0, 0, CANVAS_WIDTH, CANVAS_HEIGHT);
        graphics.setStroke(Color.web("#c8c8c8"));
        graphics.setLineWidth(1);
        graphics.strokeRect(0.5, 0.5, CANVAS_WIDTH - 1, CANVAS_HEIGHT - 1);
        graphics.setFont(FONT);
        for (Stimulus stimulus : STIMULI) {
            paintLine(graphics, stimulus, sums[stimulus.ordinal()],
                    MARGIN + ASCENT + stimulus.ordinal() * LINE);
        }
    }

    /**
     * Paints one line of the mean genome: the name of the stimulus in black, then every action of
     * its alphabet with its whole per cent written in two positions, so a line keeps its width from
     * one sample to the next and only the digits change, or a dash when the stimulus has no gene at
     * all. The action and its number are painted in the colour of the share of it in the genes of
     * the stimulus: red under the even share, green over it and ochre at the even share itself.
     */
    private static void paintLine(GraphicsContext graphics, Stimulus stimulus, int[] genes,
            double baseline) {
        graphics.setFill(Color.BLACK);
        graphics.fillText(pad(stimulus.name(), STIMULUS_WIDTH), MARGIN, baseline);
        double x = MARGIN + STIMULUS_WIDTH * LETTER;
        int total = 0;
        for (int action = 0; action < genes.length; action++) {
            total += genes[action];
        }
        if (total == 0) {
            graphics.fillText(" -", x, baseline);
            return;
        }
        Action[] actions = ordered(stimulus);
        double even = 1d / actions.length;
        for (Action action : actions) {
            double share = genes[action.ordinal()] / (double) total;
            String text = " " + action.getCode() + " "
                    + twoDigits((int) Math.round(100 * share)) + "%";
            graphics.setFill(shareColor(share, even));
            graphics.fillText(text, x, baseline);
            x += text.length() * LETTER;
        }
    }

    /**
     * Colour of one action by its share in the genes of the stimulus: red at nothing, ochre at the
     * even share and green at all of them, in a straight run from one end to the other.
     */
    private static Color shareColor(double share, double even) {
        if (share >= even) {
            return blend(EVEN, ABOVE, even >= 1 ? 0 : (share - even) / (1 - even));
        }
        return blend(BELOW, EVEN, share / even);
    }

    /** A colour of the run between two colours, one being the whole of it and nothing the other. */
    private static Color blend(Color from, Color to, double run) {
        double share = Math.max(0, Math.min(1, run));
        return Color.color(
                from.getRed() + (to.getRed() - from.getRed()) * share,
                from.getGreen() + (to.getGreen() - from.getGreen()) * share,
                from.getBlue() + (to.getBlue() - from.getBlue()) * share);
    }

    /** A whole per cent in two positions, a zero as 00. */
    private static String twoDigits(int perCent) {
        return perCent < 10 ? "0" + perCent : Integer.toString(perCent);
    }

    /** Width one letter of the font takes in pixels, measured on a long run. */
    private static double measure(Font font) {
        Text sample = new Text("0".repeat(64));
        sample.setFont(font);
        return sample.getLayoutBounds().getWidth() / 64;
    }

    /** One palette entry as the canvas wants it. */
    private static Color color(Palette palette) {
        byte[] bytes = palette.getBytes();
        return Color.rgb(bytes[2] & 0xFF, bytes[1] & 0xFF, bytes[0] & 0xFF);
    }

    /** The actions of a stimulus in the order of the legend. */
    private static Action[] ordered(Stimulus stimulus) {
        Action[] allowed = stimulus.getActions();
        Action[] actions = new Action[allowed.length];
        int written = 0;
        for (Action action : ORDER) {
            for (Action of : allowed) {
                if (action == of) {
                    actions[written++] = action;
                    break;
                }
            }
        }
        return actions;
    }

    /** The actions and the two letters each one is written with, one per line in the order. */
    private static String glossary() {
        StringBuilder text = new StringBuilder();
        for (Action action : ORDER) {
            text.append(action.getCode()).append(' ').append(spoken(action)).append('\n');
        }
        text.setLength(text.length() - 1);
        return text.toString();
    }

    /** The name of an action as the legend reads it. */
    private static String spoken(Action action) {
        return action.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    /** A name padded with spaces up to a width, so that what follows it lines up in the column. */
    private static String pad(String name, int width) {
        StringBuilder padded = new StringBuilder(name);
        while (padded.length() < width) {
            padded.append(' ');
        }
        return padded.toString();
    }
}
