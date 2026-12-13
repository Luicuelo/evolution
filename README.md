# Evolution

A JavaFX world of bacteria that live, eat, fight and split, with no fitness function
anywhere: what survives is what finds energy and manages to split, and the genome is
whatever its ancestors handed down. The whole world is painted into one framebuffer, sixty
ticks per second.

## The world

The window shows 800 by 800 pixels of 2 by 2 pixel cells — 400 by 400 cells — closed on
itself: the column past the right edge is the first one and the row past the bottom edge
is the top one.

The background holds three species of plant: green, yellow and blue. An island of three
cells is dropped every seven generations and grows only at its front, with a chance that
falls with the life of the plant that reproduces; every cell loses life with each
generation and with each plant around it, so a bank lasts seconds. A plant is painted
with half its life, which keeps it behind the bacteria. Four hundred plant generations
are grown before the bacteria are put down, so that they land on something to eat. Two
hundred bacteria start, each with a random genome, each placed on a plant.

## The bacterium

The picture is five cells wide and twelve tall, in four frames for the eight directions,
and its intensity is the energy it has left. The colour says what the genome can use:
the yellow plant paints the red channel and the green one, because that is what yellow
is made of, the green plant paints green and the blue plant blue, and the share of
carnivore paints red as well, so a herbivore comes out as a mix of the three plants and
a carnivore comes out red.

A turn lasts ten ticks. At the start of the turn every chromosome whose stimulus is
found queues its run of actions, every bacterium pays two energy just for living, and
the ones left without energy die before acting. The turn then runs one action per tick,
or more when the queue is longer than the turn, so the whole queue of a genome runs
before the next turn starts. A bacterium that senses nothing runs its default
chromosome, so it is never left standing still until it starves.

| Action       | Cost | What it does                                           |
|--------------|------|--------------------------------------------------------|
| `TURN_TO`    | 1    | faces the nearest thing one stimulus watches           |
| `TURN_AWAY`  | 1    | faces away from it                                     |
| `ADVANCE`    | 2    | moves one cell forward                                 |
| `TURN_RIGHT` | 1    | turns one step clockwise                               |
| `TURN_LEFT`  | 1    | turns one step anticlockwise                           |
| `EAT`        | 15   | eats the plants and the meat around                    |
| `ATTACK`     | 15   | hurts the bacteria around                              |
| `SPLIT`      | 180  | splits in two: sexual with a partner, fission on its own |

The stimuli and the food are looked for in the five by five cells around the anchor, over
the edges of the world as well.

- **Eat**: every plant around goes down with the chance of the affinity of the genome, and
  every piece of meat with the chance of the share of carnivore. What goes down gives its
  life times that share — a plant 1.05 times over, meat 1.4 — so a genome fit for a plant
  eats most of them and a genome unfit for it leaves them standing.
- **Attack**: every bacterium around is hurt with the chance of the share of carnivore,
  sixty points of energy each, and a bacterium left without energy dies on its next tick.
  Carnivores are left alone, so they never kill each other, and an attack that finds no
  herbivore to hurt costs nothing.
- **Split**: needs more than 180 energy. With another bacterium of the same kind within two
  cells it is sexual: that partner is the other parent the child takes half of its genome
  from, and a herbivore only pairs with herbivores while a carnivore only pairs with
  carnivores. With no same-kind bacterium within two cells it is fission: the bacterium is
  its own two parents and the same recombination runs with itself on both sides, but only one
  attempt in a hundred comes off, so a lonely lineage grows slowly instead of exploding.
  Either way the child is born next to it with 180 energy and does not act until the next
  turn, and a split that does not happen costs nothing.

## The dead

Every death leaves meat where the bacterium stood: four cells for a herbivore and one for
a carnivore, each cell carrying half the life of a plant less the share of carnivore of
the dead one. Meat loses one point of life per generation, far slower than the four a
plant loses, so the ground fills with meat as the plants run out. Because a corpse
shrinks with the gene of the dead one, a world of carnivores runs out of food on its own
dead: a herbivore leaves 678, a carnivore at half leaves 89 and a pure one leaves nothing.

## The genome

One chromosome per stimulus at most, out of any plant, a yellow, a green or a blue one,
meat, another bacterium of the same kind, a herbivore, a carnivore, being alone, or nothing
at all. Being alone holds when no other bacterium is within two cells, and is the stimulus
through which an isolated bacterium queues a split of its own. The carnivore and herbivore
stimuli still see the other kind even though it is no partner, so a genome can learn to turn
away from what would eat it. A genome is born with five of them — always including the run
for nothing — and every chromosome holds a run of four to eight actions.

A child mixes the chromosomes of its two parents gene by gene: seven genes in ten from
the dominant parent, two in ten from the other, one in twenty from both and one in twenty
dropped; after that, one gene in a hundred goes through the die of the mutation, which gives it
another action, drawn evenly among all of them.

Plants and carnivory are chains of genes as well. One gene of the plant chain is a plant, and
the affinity of a plant is the share of its gene in the chain, so the three affinities always
add up to one; one gene of the carnivore chain is a herbivore or a carnivore gene, and the
share of carnivore is the share of carnivore genes, which cuts every plant: half a carnivore
uses every plant at half. A gene is only ever drawn from the alphabet of its own place — the
three plants, the two carnivore genes and, for a chromosome, the actions that make sense for the
stimulus it watches: one list for each stimulus, because a chromosome for a plant can eat but
not split, and one for another bacterium can split but not eat. Attacking needs a chromosome for
a plant feeder, since an attack leaves carnivores alone; splitting needs one for another
bacterium or for being alone; and moving is in every list.

The chains go through the same dice as the chromosomes; the die of the mutation is the one that
differs: one gene in a hundred takes a new symbol, drawn among every symbol of the alphabet with
four fifths of the weight following the share that symbol already has and one fifth even, so a chain
with one blue gene in twenty draws the blue about one time in nine and not one in three. No gene is
protected, so this die can lose a symbol too, though the even fifth can bring back one that is
gone. A chain can lose a symbol to the other dice as well: a plant a genome has no gene for is worth
nothing to it, and a genome with no carnivore gene — or with nothing else — is a pure herbivore or a
pure carnivore, whose corpse is worth nothing.

The world is seeded with a chain of twenty plant genes, one of them the blue plant, and eleven
carnivore genes, one of them a carnivore, so it starts with no lineage fit for the blue plant
and none that lives on meat. A bacterium counts as a carnivore from four tenths of the share of
carnivore, and the same line decides whose corpse is the small one and whom an attack leaves
alone.

## The window

`Start`, `Pause`, `Iteration` and `Restart`, with the counters on the right: living
bacteria by the plant they are fittest for, the carnivores apart, the plants by species
and the cells holding meat. The counters are kept up to date as the grid changes, so
counting never walks the world at paint time.

## A note on the numbers

Nothing here is calibrated. A sexual split needs a partner within two cells, so a world
that thins out reproduces more slowly — but an isolated bacterium can still split by
fission one attempt in a hundred, so a handful of survivors can crawl back instead of
dying out for good. Mutation alone still drags any composition towards the uniform one — a third
of each plant, half carnivores — because the die is symmetric: the even fifth of it keeps a chain
from fixing on one symbol for good, and the four fifths that follow the share only scale how fast
the chain wanders. With no selection at all, ten populations of two hundred reach a third of blue
and half carnivores in about a thousand generations, and a genome with a single blue gene loses it
in one birth in a hundred and ten. A run says something about selection only next to that control.

## Requirements

- JDK 17 or newer (`javac` and `java` must be 17+; check with `java -version`)
- JavaFX SDK 21.0.8, from <https://openjfx.io> — only its `lib` folder is needed
- No Maven, Gradle or other build tool

The commands below use `path\to\javafx-sdk-21.0.8\lib` (Windows) and
`/path/to/javafx-sdk-21.0.8/lib` (Linux) as placeholders: replace them with the `lib`
folder of your own JavaFX SDK. Keep the quotes around the path if it contains spaces.

## Compile

Windows (PowerShell):

```powershell
javac -d out --module-path "path\to\javafx-sdk-21.0.8\lib" --add-modules javafx.controls src\evolution\*.java
```

Linux (bash):

```bash
javac -d out --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls src/evolution/*.java
```

The classes are written to `out/`.

## Run

Windows (PowerShell):

```powershell
java --module-path "path\to\javafx-sdk-21.0.8\lib" --add-modules javafx.controls -cp out evolution.Evolution
```

Linux (bash):

```bash
java --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls -cp out evolution.Evolution
```

Named parameters are appended after the main class:

| Parameter     | Default | Meaning                    |
|---------------|---------|----------------------------|
| `--width`     | 800     | canvas width in pixels     |
| `--height`    | 800     | canvas height in pixels    |
| `--cell-size` | 2       | size of one cell in pixels |

```bash
java --module-path "/path/to/javafx-sdk-21.0.8/lib" --add-modules javafx.controls -cp out evolution.Evolution --width=1024 --height=768 --cell-size=4
```

Frames that would need more than 128 MB of pixels fall back to the default 800 × 800
canvas, and invalid values fall back to their defaults with a message on standard error.

## Headless run

The engine — everything but `Evolution` and `WorldRenderer` — compiles and runs with no
JavaFX at all. `Headless` steps a seeded world and writes the counters as CSV to standard
output every thousand ticks; the same seed gives the same run. The first argument is the
random seed, the second the number of ticks. Columns:
`tick,bacteria,yellow,green,blue,carnivores,plants,meat,births,meanBlue,meanCarnivore,bornBlue,bornCarnivore`.

The last four are the genotype: the mean share of blue plant and of carnivore of the living
bacteria, and the mean of the children born since the previous row. Divided by the population,
the births give how many times the world has turned over, and only at the same turnover can the
means be read against the neutral control — when the children are bluer than the bacteria they
were born among, the world is choosing them.

Windows (PowerShell):

```powershell
javac -d out-engine src\evolution\Action.java src\evolution\Alphabet.java src\evolution\CellGrid.java src\evolution\Chromosome.java src\evolution\Genome.java src\evolution\Headless.java src\evolution\Organism.java src\evolution\Palette.java src\evolution\Simulation.java src\evolution\Sprite.java src\evolution\SpriteFactory.java src\evolution\Stimulus.java
java -cp out-engine evolution.Headless 1 20000
```

Linux (bash):

```bash
javac -d out-engine src/evolution/{Action,Alphabet,CellGrid,Chromosome,Genome,Headless,Organism,Palette,Simulation,Sprite,SpriteFactory,Stimulus}.java
java -cp out-engine evolution.Headless 1 20000
```

## Project layout

```
src/
    evolution/
        Evolution.java     window, toolbar, counters and the animation loop
        WorldRenderer.java uploads the painted framebuffer to the canvas
        CellGrid.java      framebuffer, layers of plants and meat, organisms by cell
        Simulation.java    turns, actions, death, meat, the world's own clock
        Organism.java      one bacterium: place, direction, energy, queue, colour
        Genome.java        plant and carnivore gene chains, chromosomes
        Chromosome.java    one stimulus and the run of actions it queues
        Alphabet.java      the symbols a gene can take, one alphabet per chain
        Action.java        the actions and what each one costs
        Stimulus.java      what a chromosome watches for
        Palette.java       the named colours of the world, as RGB (no JavaFX)
        Sprite.java        frames of a creature and which one each direction paints
        SpriteFactory.java outlines of the bacterium and their turns
        Headless.java      pure-engine run: seed and ticks, CSV to stdout, no JavaFX
out/                       compiled classes (generated by javac, not versioned)
DISENO.txt                 design notebook, in Spanish
```

## License

Released under the MIT License. See [LICENSE](LICENSE).
