package evolution;

import java.util.Map;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/** Window, controls and application lifecycle. */
public class Evolution extends Application {
    private static final int DEFAULT_WIDTH = 800;
    private static final int DEFAULT_HEIGHT = 800;
    private static final int DEFAULT_CELL_SIZE = 1;
    private static final long MAX_FRAME_BYTES = 128L * 1024 * 1024;
    /** Simulation ticks that must elapse before the screen is painted again. */
    private static final int TICKS_PER_PAINT = 1;
    /**
     * Ticks between two samples of the chart: one second of the world at sixty ticks a second.
     * The sample is taken by ticks and not by the clock, so that a seeded run repeats its chart.
     */
    private static final int TICKS_PER_SAMPLE = 60;
    /** Cells of the side of the square the inspector reads: ten by ten. */
    private static final int SQUARE_CELLS = 10;

    private final FrameTimer frameTimer = new FrameTimer();
    private WorldRenderer renderer;
    private GraphicsContext worldGraphics;
    private Chart chart;
    private Inspector inspector;
    private Averages averages;
    private AnimationTimer animationTimer;
    private int ticksSincePaint;
    private int cellSize;
    /** Top left cell of the marked square, or -1 in both when no square is marked. */
    private int squareX = -1;
    private int squareY = -1;
    private Button startButton;
    private Button pauseButton;
    private Button iterationButton;
    private Button restartButton;
    private Button copyButton;
    private Button pasteButton;
    private Label seedLabel;
    private Label iterationLabel;
    private long iterations;
    private boolean running;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        Map<String, String> parameters = getParameters().getNamed();
        int width = positiveParameter(parameters, "width", DEFAULT_WIDTH);
        int height = positiveParameter(parameters, "height", DEFAULT_HEIGHT);
        int cellSize = positiveParameter(parameters, "cell-size", DEFAULT_CELL_SIZE);
        if ((long) width * height > MAX_FRAME_BYTES / 4) {
            System.err.println("Dimensions are too large; using the defaults.");
            width = DEFAULT_WIDTH;
            height = DEFAULT_HEIGHT;
        }

        Canvas canvas = new Canvas(width, height);
        worldGraphics = canvas.getGraphicsContext2D();
        this.cellSize = cellSize;
        renderer = new WorldRenderer(worldGraphics, width, height, cellSize);
        chart = new Chart();
        inspector = new Inspector();
        inspector.setVisible(false);
        StackPane tools = new StackPane(chart, inspector);
        canvas.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.SECONDARY) {
                clearSquare();
            } else {
                markSquare(event.getX(), event.getY());
            }
        });
        canvas.setOnMouseDragged(event -> markSquare(event.getX(), event.getY()));

        startButton = new Button("Start");
        pauseButton = new Button("Pause");
        iterationButton = new Button("Iteration");
        restartButton = new Button("Restart");
        copyButton = new Button("Copy");
        pasteButton = new Button("Paste");
        seedLabel = new Label();
        iterationLabel = new Label();
        startButton.setOnAction(event -> startAnimation());
        pauseButton.setOnAction(event -> pauseAnimation());
        iterationButton.setOnAction(event -> advance(iterations));
        restartButton.setOnAction(event -> restart());
        copyButton.setOnAction(event -> copySeed());
        pasteButton.setOnAction(event -> pasteSeed());

        averages = new Averages();
        averages.setOnKind(this::updateAverages);
        // The tool of the moment sits over the mean genome: the plot, or the detail of the square.
        VBox side = new VBox(tools, averages);
        VBox.setVgrow(averages, Priority.ALWAYS);

        HBox toolbar = new HBox(6, startButton, pauseButton, iterationButton, restartButton,
                copyButton, pasteButton, seedLabel, iterationLabel);
        toolbar.setPadding(new Insets(4, 8, 4, 8));
        BorderPane root = new BorderPane();
        root.setCenter(canvas);
        root.setBottom(toolbar);
        root.setRight(side);

        animationTimer = new AnimationTimer() {
            /**
             * One pulse: advances the simulation by the ticks that fit in the elapsed
             * time and, every {@code TICKS_PER_PAINT} ticks, paints the screen.
             */
            @Override
            public void handle(long now) {
                try {
                    int ticks = frameTimer.ticksFor(now);
                    for (int i = 0; i < ticks; i++) {
                        renderer.step(iterations);
                        iterations++;
                        sample();
                    }
                    ticksSincePaint += ticks;
                    if (ticksSincePaint >= TICKS_PER_PAINT) {
                        ticksSincePaint = 0;      // at most one picture per pulse
                        paintWorld();
                        iterationLabel.setText("Iteration: " + iterations);
                        updateAverages();
                    }
                } catch (RuntimeException exception) {
                    pauseAnimation();
                    exception.printStackTrace();
                }
            }
        };
        updateControls();
        updateAverages();
        seedLabel.setText("Seed: " + renderer.getSeed());
        sample();
        stage.setTitle("Evolution");
        stage.setScene(new Scene(root));
        stage.setResizable(false);
        stage.show();
    }

    private static int positiveParameter(Map<String, String> parameters, String name, int fallback) {
        String value = parameters.get(name);
        if (value == null) {
            return fallback;
        }
        try {
            int parsed = Integer.parseInt(value);
            if (parsed > 0) {
                return parsed;
            }
        } catch (NumberFormatException ignored) {
            // Non-integer values fall back to the same default as negative ones.
        }
        System.err.println("Invalid --" + name + " parameter; using " + fallback + ".");
        return fallback;
    }

    private void startAnimation() {
        frameTimer.reset();
        ticksSincePaint = 0;
        running = true;
        clearSquare();          // the tools of the pause give the column back to the chart
        updateControls();
        animationTimer.start();
    }

    private void pauseAnimation() {
        animationTimer.stop();
        running = false;
        updateControls();
    }

    /** One manual iteration: a single tick followed by its picture. */
    private void advance(long tick) {
        renderer.step(tick);
        iterations++;
        paintWorld();
        sample();
        iterationLabel.setText("Iteration: " + iterations);
        updateAverages();
    }

    /** Starts the world over from the beginning, running or paused as it was, with a new seed. */
    private void restart() {
        renderer.reset();
        restartWorld();
    }

    /** Starts the world over from the beginning with the given seed, running or paused as it was. */
    private void restart(long seed) {
        renderer.reset(seed);
        restartWorld();
    }

    private void restartWorld() {
        animationTimer.stop();
        ticksSincePaint = 0;
        iterations = 0;
        chart.reset();
        clearSquare();
        seedLabel.setText("Seed: " + renderer.getSeed());
        sample();
        updateControls();
        updateAverages();
        if (running) {
            startAnimation();
        }
    }

    /** Copies the seed of the world to the clipboard, so the run can be started again from it. */
    private void copySeed() {
        ClipboardContent content = new ClipboardContent();
        content.putString(Long.toString(renderer.getSeed()));
        Clipboard.getSystemClipboard().setContent(content);
    }

    /** Starts the world over with the seed on the clipboard, if the clipboard holds one. */
    private void pasteSeed() {
        String text = Clipboard.getSystemClipboard().getString();
        if (text == null) {
            return;
        }
        try {
            restart(Long.parseLong(text.trim()));
        } catch (NumberFormatException exception) {
            System.err.println("The clipboard does not hold a seed: " + text);
        }
    }

    /**
     * One picture of the world, with the square of the inspector marked over it when there is one
     * and the list of the bacteria under it read again: the world moves on between pictures.
     */
    private void paintWorld() {
        renderer.paint();
        if (squareX < 0) {
            return;
        }
        worldGraphics.setStroke(Color.WHITE);
        worldGraphics.setLineWidth(1);
        worldGraphics.strokeRect(squareX * cellSize + 0.5, squareY * cellSize + 0.5,
                SQUARE_CELLS * cellSize - 1, SQUARE_CELLS * cellSize - 1);
        inspector.show(renderer.organismsIn(squareX, squareY, SQUARE_CELLS));
    }

    /**
     * Reads one sample of the chart, one every {@link #TICKS_PER_SAMPLE} ticks: the living bacteria
     * of each plant species, the scavengers, the herbivores and the predators, and the cells of
     * plant of each species and of meat.
     */
    private void sample() {
        if (iterations % TICKS_PER_SAMPLE != 0) {
            return;
        }
        int[] census = renderer.census();
        int scavengers = census[3] - census[5];
        chart.record(census[0], census[1], census[2], scavengers,
                census[0] + census[1] + census[2], census[5],
                renderer.plants(CellGrid.YELLOW), renderer.plants(CellGrid.GREEN),
                renderer.plants(CellGrid.BLUE), renderer.meatCells());
        if (chart.isVisible()) {
            chart.paint();
        }
    }

    /**
     * Moves the square of the inspector to the cell under the mouse, which is what marks it. The
     * square only moves with the world stopped: a list that changes under the mouse is not a
     * detail of anything.
     */
    private void markSquare(double pixelX, double pixelY) {
        if (running) {
            return;
        }
        squareX = Math.max(0, Math.min(renderer.columns() - SQUARE_CELLS,
                (int) pixelX / cellSize));
        squareY = Math.max(0, Math.min(renderer.rows() - SQUARE_CELLS,
                (int) pixelY / cellSize));
        chart.setVisible(false);
        inspector.setVisible(true);
        paintWorld();
    }

    /** Drops the square and gives the column back to the chart. */
    private void clearSquare() {
        squareX = -1;
        squareY = -1;
        inspector.setVisible(false);
        chart.setVisible(true);
        chart.paint();
        paintWorld();
    }

    /**
     * Writes the mean genome of the kind picked in the panel: the sums of genes of the living
     * bacteria of that kind, which the simulation keeps as they are born and die, and how many of
     * them there are — the three plants for a herbivore, the carnivores below the attack genes of a
     * predator for a scavenger, and the predators.
     */
    private void updateAverages() {
        int[] census = renderer.census();
        Simulation.Kind kind = averages.kind();
        int bacteria = switch (kind) {
            case HERBIVORE -> census[0] + census[1] + census[2];
            case SCAVENGER -> census[3] - census[5];
            case PREDATOR -> census[5];
        };
        averages.show(renderer.genes(kind), bacteria);
    }

    private void updateControls() {
        startButton.setDisable(running);
        pauseButton.setDisable(!running);
        iterationButton.setDisable(running);
        iterationLabel.setText("Iteration: " + iterations);
    }

    @Override
    public void stop() {
        if (animationTimer != null) {
            animationTimer.stop();
        }
    }

    /**
     * Turns the time between pulses into fixed-length ticks, so the simulation
     * speed does not depend on the screen refresh rate.
     */
    private static final class FrameTimer {
        /** Length of one simulation tick: sixty per second. */
        private static final long TICK_NANOS = 1_000_000_000L / 60;
        /**
         * Longest delay one pulse makes up: four ticks, that is, down to about
         * fifteen pulses per second.
         */
        private static final int MAX_TICKS_PER_PULSE = 4;

        /** Timestamp of the previous pulse, in nanoseconds; -1 before the first one. */
        private long last = -1;
        /** Time left over from the previous pulses, in nanoseconds. */
        private long pending;

        /** Forgets the count so that a pause does not become a burst of ticks. */
        void reset() {
            last = -1;
            pending = 0;
        }

        /**
         * Tells how many ticks the simulation must advance to keep its pace.
         *
         * @param now timestamp of the pulse, in nanoseconds
         * @return ticks to advance now: 0, 1 or more if the machine is falling behind
         */
        int ticksFor(long now) {
            if (last < 0) {
                last = now;
                return 0;                      // the first pulse only opens the count
            }
            long elapsed = Math.max(0,
                    Math.min(now - last, TICK_NANOS * MAX_TICKS_PER_PULSE));
            last = now;
            pending += elapsed;

            int ticks = 0;
            while (pending >= TICK_NANOS) {
                pending -= TICK_NANOS;
                ticks++;
            }
            return ticks;
        }
    }
}