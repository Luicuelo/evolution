package evolution;

import java.util.List;
import java.util.Locale;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * The bacteria of the marked square of the world: the list of the ones anchored inside it and,
 * under the list, the detail of the chosen one — its number, its two parents, the two chains of
 * genes with the share of every symbol and every chromosome with the run of actions it queues —
 * so that a genome can be read while the world is stopped.
 *
 * <p>The detail writes every chromosome of the genome, the ones it has not been given a gene for
 * yet as a dash: no chromosome is missing, an empty one is waiting for a mutation to fill it.
 *
 * <p>The actions are written with two letters and explained in a glossary at the foot of the
 * panel, and the plants and the carnivore by the letter of their gene, so that a run of eight
 * actions still fits in one line of the column.
 *
 * <p>The list is rebuilt on every picture, because the bacteria of the square move, are born and
 * die under it; the chosen one is kept as long as it is still inside.
 */
final class Inspector extends VBox {
    /** Width of the panel in pixels, the same as the plot it replaces. */
    private static final int WIDTH = 340;
    /**
     * Height of the panel in pixels: taller than the plot, because the genes of one bacterium take
     * more lines than the legend of the chart, and the column it sits in has room to spare.
     */
    private static final int HEIGHT = 400;
    /** Room given to the list of bacteria of the square, in pixels. */
    private static final int LIST_HEIGHT = 80;
    /** Columns the name of a stimulus is padded to, so that its run of actions lines up. */
    private static final int STIMULUS_WIDTH = 10;
    /** Columns given to each half of the glossary. */
    private static final int GLOSSARY_WIDTH = 16;

    private final Label title = new Label();
    private final ListView<Organism> bacteria = new ListView<>();
    private final TextArea detail = new TextArea();
    private final Label glossaryLabel = new Label(glossary());

    Inspector() {
        setSpacing(4);
        setPadding(new Insets(4, 8, 4, 8));
        setPrefSize(WIDTH, HEIGHT);
        setMinSize(WIDTH, HEIGHT);
        setMaxSize(WIDTH, HEIGHT);
        bacteria.setPrefHeight(LIST_HEIGHT);
        bacteria.setMinHeight(LIST_HEIGHT);
        bacteria.setCellFactory(view -> new ListCell<>() {
            @Override
            protected void updateItem(Organism organism, boolean empty) {
                super.updateItem(organism, empty);
                setText(empty || organism == null ? null : line(organism));
            }
        });
        detail.setEditable(false);
        detail.setWrapText(true);
        detail.setStyle("-fx-font-family: monospace; -fx-font-size: 11px;");
        glossaryLabel.setStyle("-fx-font-family: monospace; -fx-font-size: 10px;");
        VBox.setVgrow(detail, Priority.ALWAYS);
        bacteria.getSelectionModel().selectedItemProperty()
                .addListener((property, previous, chosen) -> detail.setText(describe(chosen)));
        getChildren().addAll(title, bacteria, detail, glossaryLabel);
    }

    /**
     * Shows the bacteria of the square in the list, keeping the chosen one when it is still among
     * them and taking the first one otherwise, and writes the detail of the one shown.
     *
     * @param square bacteria anchored inside the marked square, as the grid keeps them
     */
    void show(List<Organism> square) {
        Organism chosen = bacteria.getSelectionModel().getSelectedItem();
        Organism kept = chosen != null && square.contains(chosen) ? chosen : null;
        title.setText("Inside the square: " + square.size() + " bacteria");
        bacteria.getItems().setAll(square);
        bacteria.getSelectionModel().select(kept != null ? kept
                : square.isEmpty() ? null : square.get(0));
        if (square.isEmpty()) {
            detail.setText(describe(null));
        }
    }

    /** One row of the list: number, cell, energy and the share of every symbol of the chains. */
    private static String line(Organism organism) {
        Genome genome = organism.getGenome();
        return "#" + organism.getId() + " cell " + organism.getX() + "," + organism.getY()
                + "  E" + organism.getEnergy()
                + "  Y" + whole(genome.share(CellGrid.YELLOW))
                + " G" + whole(genome.share(CellGrid.GREEN))
                + " B" + whole(genome.share(CellGrid.BLUE))
                + " C" + whole(genome.getCarnivore());
    }

    /**
     * The whole detail of one bacterium: its number and those of the two parents they took its
     * genome from, the cell of the grid it is anchored in — column and row —, how much energy it
     * has left and the way it faces, the share of every symbol of the two chains, the two chains
     * gene by gene, and every chromosome with the run of actions it queues, an empty one as a dash.
     * The share of a plant the carnivore leaves is not written: it is the share of the plant times
     * one less the share of carnivore, which the line of the shares already says.
     */
    private static String describe(Organism organism) {
        if (organism == null) {
            return "No bacterium inside the square.";
        }
        Genome genome = organism.getGenome();
        StringBuilder text = new StringBuilder();
        text.append("id ").append(organism.getId())
                .append("  par ").append(organism.getFather()).append('/').append(organism.getMother())
                .append("  cell ").append(organism.getX()).append(',').append(organism.getY())
                .append("  E").append(organism.getEnergy())
                .append(' ').append(organism.getDirection()).append('\n');
        text.append("genes Y").append(whole(genome.share(CellGrid.YELLOW)))
                .append(" G").append(whole(genome.share(CellGrid.GREEN)))
                .append(" B").append(whole(genome.share(CellGrid.BLUE)))
                .append(" C").append(whole(genome.getCarnivore())).append('\n');
        text.append("plants ").append(chain(genome.plants())).append('\n');
        text.append("carniv ").append(chain(genome.carnivores())).append('\n');
        for (Chromosome chromosome : genome.chromosomes()) {
            text.append(pad(chromosome.getStimulus().name(), STIMULUS_WIDTH));
            if (chromosome.size() == 0) {
                text.append(" -");
            }
            for (int gene = 0; gene < chromosome.size(); gene++) {
                text.append(' ').append(code(chromosome.get(gene)));
            }
            text.append('\n');
        }
        return text.toString();
    }

    /** The actions and the two letters each one is written with, in two columns. */
    private static String glossary() {
        Action[] actions = Action.values();
        StringBuilder text = new StringBuilder();
        for (int action = 0; action < actions.length; action += 2) {
            text.append(pad(code(actions[action]) + " " + spoken(actions[action]),
                    GLOSSARY_WIDTH));
            text.append(code(actions[action + 1])).append(' ')
                    .append(spoken(actions[action + 1])).append('\n');
        }
        text.setLength(text.length() - 1);
        return text.toString();
    }

    /** The two letters an action is written with in the detail. */
    private static String code(Action action) {
        return switch (action) {
            case TURN_TO -> "TT";
            case TURN_AWAY -> "TA";
            case ADVANCE -> "AD";
            case TURN_RIGHT -> "TR";
            case TURN_LEFT -> "TL";
            case EAT -> "EA";
            case ATTACK -> "AT";
            case SPLIT -> "SP";
        };
    }

    /** The name of an action as the glossary reads it. */
    private static String spoken(Action action) {
        return action.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    /** A chain of genes as letters: Y, G and B for the plants and H and C for the carnivores. */
    private static String chain(byte[] genes) {
        StringBuilder text = new StringBuilder(genes.length);
        for (byte gene : genes) {
            text.append(letter(gene));
        }
        return text.toString();
    }

    /** The letter a gene of a chain paints, which is its symbol and not its palette index. */
    private static char letter(byte gene) {
        if (gene == Alphabet.YELLOW) {
            return 'Y';
        }
        if (gene == Alphabet.GREEN) {
            return 'G';
        }
        return gene == Alphabet.BLUE ? 'B' : gene == Alphabet.CARNIVORE ? 'C' : 'H';
    }

    /** A share of one, in whole per cent. */
    private static int whole(float share) {
        return Math.round(share * 100);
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
