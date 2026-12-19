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
and its intensity is the energy it has left. A herbivore's colour says what the genome
can use: the yellow plant paints the red channel and the green one, because that is
what yellow is made of, the green plant paints green and the blue plant blue, and the
share of carnivore frames it red as well, so a herbivore comes out as a mix of the three
plants. A carnivore is painted by what it carries: saddle brown, a reddish brown, with no
gene of attack — a carrion eater —, redder with every gene of attack until four or more
make it pure red — a hunter —, and every channel dimmed by its share of carnivore, so a
carnivore at the threshold comes out dimmer than a full one.

A turn lasts ten ticks. At the start of the turn every chromosome whose stimulus is
found queues its run of actions, every bacterium pays two energy just for living, and
the ones left without energy die before acting. The chromosomes are read with the specific
plants first — yellow, green and blue — and then any plant, so the actions of a colour reach
the food before the ones of any plant. The turn then runs one action per tick,
or more when the queue is longer than the turn, so the whole queue of a genome runs
before the next turn starts. A bacterium that senses nothing runs its default
chromosome, so it is never left standing still until it starves.

A genome with fifteen advance genes or more grows a flagellum: an animated tail behind the
body. A flagellated bacterium pays a fifth less for living and for moving but gets a fifth
less energy from what it eats.

Each bacterium has an energy between 0 and 255, painted as the intensity of its picture.

| Action       | Cost | What it does                                           |
|--------------|------|--------------------------------------------------------|
| `TURN_TO`    | 1    | faces the nearest thing one stimulus watches           |
| `TURN_AWAY`  | 1    | faces away from it                                     |
| `ADVANCE`    | 2    | moves one cell forward                                 |
| `TURN_RIGHT` | 1    | turns one step clockwise                               |
| `TURN_LEFT`  | 1    | turns one step anticlockwise                           |
| `EAT`        | 15   | eats the plants and the meat around                    |
| `ATTACK`     | 10   | hurts the bacteria around                              |
| `SPLIT`      | 175  | splits in two: sexual with a partner, fission on its own |

The plants, the meat and the reach of an attack are looked for in the five by five cells around
the anchor, and every other bacterium in the nine by nine, over the edges of the world as well.

- **Eat**: every plant around goes down with the chance of the affinity of the genome, and
  every piece of meat with the chance of the share of carnivore. What goes down gives its
  life times that share — a plant 1.05 times over, meat 1.2 — so a genome fit for a plant
  eats most of them and a genome unfit for it leaves them standing.
- **Attack**: every bacterium around is hurt with the chance of the share of carnivore,
  a hundred and twenty points of energy each, and a bacterium left without energy dies on its
  next tick. Only a carnivore attacks: a herbivore skips the action with no effect and no
  cost, so an attack gene does not tax it. Carnivores are left alone, so they never kill each
  other, and an attack that finds no herbivore to hurt costs nothing.
- **Split**: needs more than 180 energy: 5 for the attempt and 175 for the division, with
  nothing kept on top, so a bacterium that splits with little to spare comes out of it with a
  single point of energy and dies on the next turn charge: a birth can be paid with the
  parent. With another bacterium of the same kind within four cells it is sexual: that partner
  is the other parent the child takes half of its genome from, and a herbivore only pairs with
  herbivores while a carnivore only pairs with carnivores. With no same-kind bacterium within
  four cells it is fission: the bacterium is its own two parents and the same recombination runs
  with itself on both sides, but only two attempts in a hundred come off, so a lonely lineage
  grows slowly instead of exploding. Either way the child is born next to it with 180 energy —
  the 175 of the division and the 5 of the attempt — and does not act until the next turn, so a
  birth neither makes nor destroys energy. The 5 of the attempt is paid whatever comes of it,
  so a genome pays for every split gene it queues and not only for the child that comes out; a
  split the bacterium has not energy for is not attempted and costs nothing.

## The dead

Every death leaves meat where the bacterium stood: four cells for a herbivore and one for
a carnivore, each cell carrying half the life of a plant less the share of carnivore of
the dead one. Where it falls on meat already on the ground the cell keeps the greater of
the two lives, so a corpse never lowers the meat that was there. Meat loses one point of
life per generation, far slower than the four a plant loses, so the ground fills with meat
as the plants run out. Because a corpse shrinks with the gene of the dead one, a world of
carnivores runs out of food on its own dead: a herbivore leaves 580, a carnivore at half
leaves 77 and a pure one leaves nothing.

## The genome

One chromosome per stimulus — out of any plant, a yellow, a green or a blue one, meat,
another bacterium of the same kind, a herbivore, a predator, being alone, or nothing at
all — and no genome is ever without one of them. Being alone holds when no other bacterium
is within four cells, and is the stimulus through which an isolated bacterium queues a split
of its own. The herbivore stimulus sees a bacterium that feeds on plants, the predator one a
carnivore that carries four genes of attack or more, and the bacterium stimulus sees one of
the same kind, which is what makes a partner, so a genome can learn to turn away from what
would eat it. A genome is born with a run of four to eight actions in five of the nine
chromosomes, drawn at random, always including the run for nothing; the other chromosomes are
born empty, and an empty one queues nothing.

A child mixes the chromosomes of its two parents: for each chromosome one of the two
parents is drawn at random as the dominant one, and the same draw is made once for each of
the two chains. Gene by gene, seven genes in ten come from the dominant parent, two in ten
from the other, one in twenty from both and one in twenty dropped. No chromosome is lost,
not even when the dice take every gene: it is handed on empty, and an empty chromosome is
born with one action of its own alphabet at random one time in a hundred, so a trait a
lineage had lost can turn up in it again. After that, one gene in a hundred goes through
the die of the mutation, which gives it another action, drawn evenly among all of them.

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
and none that lives on meat. Both chains are shuffled at seeding, because their genes are bags
with no place of their own: the mix takes them by position, so a symbol left at the end would be
tied to one slot. A bacterium counts as a carnivore from four and a half tenths of the share of
carnivore, and the same line decides whose corpse is the small one and whom an attack leaves
alone.

## The window

`Start`, `Pause`, `Iteration`, `Restart`, `Copy` and `Paste`, with a column on the right: the
tool of the moment on top and, under it, the mean genome of one kind of bacterium — herbivores,
scavengers or predators, with a switch button for each —: one line per stimulus with every
action of its alphabet and the share of it in the chromosomes of that stimulus of the kind,
written in two positions — a zero as 00 % — so a line keeps its width and only the digits
change, and an empty stimulus as a dash, so the panel reads as the detail of the inspector
summed over every living bacterium of the kind. Every action and its number are painted in
the colour of its share: red at nothing, ochre at the even share of the stimulus — a quarter
when there are four actions — and green at the whole of it. Over the buttons sits the legend
of the action codes, the same one the detail of the inspector reads and always in sight, so it
serves both panels. The actions go in the same order in the legend and in every line: eat,
attack and split first, then the four turns together and walking last. The sums it divides are
kept as the bacteria are born and die, so reading the panel never walks the world at paint
time. The toolbar shows the seed the world was started with: `Copy` takes it to the clipboard
and `Paste` starts the world over with the seed the clipboard holds, which is the seed
`Headless` takes as well, so a run seen in the window repeats in the console.

## The tools

The **chart** keeps one column of the plot per sample and paints ten series in it, so that the
plot says which one wins ground as the run goes: a dot on every column and a segment from the
column to the one before it, so a jump between two samples is a line and not a hole. The series
are the living bacteria of each plant species, the scavengers — the carnivores with fewer than
four genes of attack —, the herbivores — the sum of the three plant species — and the predators
— the carnivores with four genes of attack or more —, and the cells of plant of each species and
of meat; the chart starts with only the scavengers, the herbivores and the meat switched on.
The six series of bacteria share a fixed top of their own —
2 000 bacteria — and so do the four of cells — 80 000 cells — and the top is never moved: a value
paints at the fraction of the height its top says, so a dot already painted stays put, and a
value over its top is painted on the top edge. The tops are round numbers a little over what long runs reach — some
1 600 bacteria, 65 000 cells of plant and 38 000 of meat in thirty thousand ticks. A sample is
read every second of the world and the history is a ring of as many samples as the plot has
columns, the last 328 samples, near 19 700 ticks — five and a half minutes of world —, so a
longer run slides its oldest column out.
Under the plot a box per series switches it on and off, so the column can be left to the two
curves being compared; the legend gives each series its colour, its name, its current value,
its top and the share of that value in the total of its family — the living bacteria for the
bacteria series, the cells of plant and meat for the food series — written as a whole per
cent, and in grey the ones switched off.

The **inspector** is the other tool and takes the place of the chart. With the world paused,
the left button marks a square of ten by ten cells that follows the mouse and the right button
drops it; Start drops it too and gives the column back to the chart. The panel lists the
bacteria anchored inside — number, cell, energy and the share of each symbol of the two chains
— and under the list it writes the detail of the chosen one: its number, the numbers of its two
parents, its energy, cell and direction, the share of every symbol, the two chains gene by gene
and every chromosome with the run of actions it queues, an empty one as a dash. Actions are
written with two letters, explained in the legend over the buttons of the mean genome panel,
so that a run of eight of them fits in a line; the share of a plant the carnivore leaves is not
written, because it is the share of the plant times one less the share of carnivore.

Every bacterium is numbered when it is born and carries the numbers of the two parents its
genome was mixed from: the bacterium that split and the partner it split with — in a fission
both are that same one — and zero in both when the world was seeded with it. The dead are not
kept, so a number can be read long after it can no longer be opened.

## A note on the numbers

Nothing here is calibrated. A sexual split needs a partner within four cells, so a world
that thins out reproduces more slowly — but an isolated bacterium can still split by
fission two attempts in a hundred, so a handful of survivors can crawl back instead of
dying out for good. Each attempt costs 5, so the run of splits a genome queues is paid for
gene by gene and not only by the child that comes out; the attempt is cheap because a lone
carnivore has no partner and pays many attempts that come to nothing — a full bacterium fits
fifteen tries in a turn at 5 with the gate at 180, eleven with the gate at 200, seven at 8 and
three at 15, so a lonely lineage throws the die of fission fifteen times a turn instead of
three. That charge alone does not hold the trait down: what decides it is whether the price of
the child is above or below what the child is worth. At 210, with the child at 180 and the
attempt at 30, the share of split genes in the run for being alone sat near two fifths instead
of the five sixths it reached for free; with the division at 150 and the child at 180 the price
fell below what the child is worth, the world gained fifteen of energy with every birth and the
share climbed to seven eighths; with the child at 165 the birth neither makes nor destroys
energy, the price is the worth, and the share settles near two thirds. Five seeds of twenty
thousand ticks: fifty-one thousand births and two hundred meat eaters on average, against five
under the dearer rule. The division is at 175 and the child at 180, so the price of a birth is
the worth again and the gate is the 180 it was before the attempt was ever charged; what the
five of the attempt add is a tax on the tries that come to nothing. The die of fission was the
last neck: five seeds of fifteen thousand ticks end with carnivores in all five worlds and the
children as carnivorous as the living, 0.28, against two worlds and 0.10 with the die at one in
a hundred. Attack costs 10 since 2026-12-16; it was 25 for a pass the same day, 5 since
2026-12-14 and 15 before: a herbivore skips the action with no effect and no cost, so only
a carnivore pays it and the gene does not tax the herbivores that carry it. At 5, with
one-pixel cells, the pure red hunters took the world: over eight seeds of forty thousand
ticks a fifth of the living bacteria were pure red and nearly half were carnivores, and one
seed of a hundred and twenty thousand ticks ended with 1 688 pure red of 2 877 — nine of
every ten carnivores —, averaging 38 % pure red and 62 % carnivores. At 25 the same nine
runs average 4 % pure red over the eight seeds and 10 % in the long one, with the
carnivores at 38 % and 46 %: the brown carrion eater keeps the meat and the red hunter is
a minority. At 15 one seed of a hundred and twenty thousand ticks still averaged 17 % pure
red and peaked at 46 %; at 40 the attack gene was wiped out, half a per cent pure red and
no hunter left. The author settled the cost at 10, between the 5 that let the hunters take
the world and the 25 that measured 4 % and 10 % pure red. Halving the damage to 60 did not
do it, 19 % pure red against 26 % at 120 over four seeds of forty thousand ticks: what
wears the gene down is the price of every attack it queues, not the hurt of one hit. An
attack hurts for
120 where it used to hurt for 60: five seeds of fifteen thousand ticks end with 488 meat
eaters on average, 5 of 5 over 10 and 4 of 5 over 50, 1 191 bacteria and the children as
carnivorous as the living, 0.249 against 0.250 — where 60 ended with 231, 4 of 5 over 10, 664
bacteria and the children below the living, 0.21 against 0.31. One seed of the five explodes
to 1 760 carnivores of 2 077 and another stays at 20. Shuffling the chains at seeding draws more
dice, so those five seeds are other worlds: with the shuffle they end with 187 meat eaters on
average, 4 of 5 over 10 and 2 of 5 over 50, 686 bacteria, and the children behind the living in
carnivory, 0.17 against 0.19 (6, 154, 42, 709 and 22 in the five seeds). Meat is worth 1.2
times its life since 2026-12-16, where it was 1.4: a herbivore corpse eaten by a pure carnivore
falls from 716 to 616 and the cell of a carnivore at half from 90 to 77; the life a corpse
leaves is unchanged.
Mutation alone still drags any composition towards the uniform one — a third of each plant,
half carnivores — because the die is symmetric: the even fifth of it keeps a chain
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

The engine — everything but the window classes, `Evolution`, `WorldRenderer`, `Chart`,
`Averages` and `Inspector` — compiles and runs with no JavaFX at all. `Headless` steps a
seeded world and writes the counters as CSV to standard output every thousand ticks;
the same seed gives the same run. The first argument is the random seed, the second
the number of ticks. Columns:
`tick,bacteria,yellow,green,blue,carnivores,plants,meat,births,meanBlue,meanCarnivore,bornBlue,bornCarnivore`.

The last four are the genotype: the mean share of blue plant and of carnivore of the living
bacteria, and the mean of the children born since the previous row. Divided by the population,
the births give how many times the world has turned over, and only at the same turnover can the
means be read against the neutral control — when the children are bluer than the bacteria they
were born among, the world is choosing them.

Windows (PowerShell):

```powershell
javac -d out-engine src\evolution\CellGrid.java src\evolution\Chromosome.java src\evolution\Genome.java src\evolution\Headless.java src\evolution\Organism.java src\evolution\Palette.java src\evolution\Simulation.java src\evolution\Sprite.java src\evolution\SpriteFactory.java
java -cp out-engine evolution.Headless 1 20000
```

Linux (bash):

```bash
javac -d out-engine src/evolution/{CellGrid,Chromosome,Genome,Headless,Organism,Palette,Simulation,Sprite,SpriteFactory}.java
java -cp out-engine evolution.Headless 1 20000
```

## Project layout

```
src/
    evolution/
        Evolution.java     window, toolbar, the mean genome panel, the tools and the animation loop
        WorldRenderer.java uploads the painted framebuffer to the canvas
        CellGrid.java      framebuffer, layers of plants and meat, organisms by cell
        Simulation.java    turns, actions, death, meat, numbers of the organisms, the clock
        Organism.java      one bacterium: number, parents, place, direction, energy, colour
        Chart.java         the counters of the world over time, one dot per sample
        Averages.java      the mean genome of the chosen kind: every action of every stimulus
        Inspector.java     the bacteria of the marked square and the detail of one
        Genome.java        genome: chains, chromosomes, their alphabet, Action and Stimulus
        Chromosome.java    one stimulus and the run of actions it queues
        Palette.java       the named colours of the world, as RGB (no JavaFX)
        Sprite.java        frames of a creature and which one each direction paints
        SpriteFactory.java outlines of the bacterium and their turns
        Headless.java      pure-engine run: seed and ticks, CSV to stdout, no JavaFX
out/                       compiled classes (generated by javac, not versioned)
DISENO.txt                 design notebook, in Spanish
```

## License

Released under the MIT License. See [LICENSE](LICENSE).
