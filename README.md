# Kragle

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/kragle"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

A bottle of glue. What you put it on, nobody else takes apart.

![A Kragle bottle the size of a house diving neck first out of the sky onto a village cottage, as /kragle glues an area](screenshots/kragled-house.jpg)

## What it does

Right-click any block with the Kragle and that block is yours. Nobody else can break it, and no explosion takes it either. Sneak and right-click a block you glued and the glue comes off. A mob can be glued too: see [Mobs](#mobs).

Any block at all: a chest, a spawner, one block of somebody's roof, the bell in the middle of a village. It does not care what the block is, which is the point.

## No recipe

There is not going to be one. A block nobody can break is not a thing to be farmed. It sits in the Tools and Utilities tab beside the lead and comes out of `/give`, and that is the whole supply: an operator hands somebody a bottle for a reason.

A bottle does one block or one mob. A block its owner builds onto a glued one is glued with it, though, so a glued house stays glued as it grows: one bottle on a foundation block can end up holding a whole build. Nobody but the owners and operators can build against glue at all, so nobody else can spread it. They stack like anything else: to 64, or as far as [stackz](https://github.com/fatlard1993/stackz) takes a stack where it is installed.

## Who can take it off

The player who glued it, and operators. Nobody else, including whoever owns the land it is standing on.

Nothing that answers to nobody, and nobody else's tools, takes glue apart.

Both the refusal and the glue say who to ask.

With [Block Tip](https://github.com/fatlard1993/block-tip) installed, a glued block's card says "Kragled by" and the name of whoever glued it, so the question is answered before anybody starts swinging.

With [Knick Knacks](https://github.com/fatlard1993/knick-knacks) installed, a loaf, book or potion set down on a glued block, or anywhere in a glued area, is glued with it, and nobody else sets one down there.

With [Web Map](https://github.com/fatlard1993/web-map) installed, its page shows the glued areas, and its glue button selects an area on the map and gives the `/kragle` and `/unkragle` commands for it.

### Every case

Nobody else builds onto glue either: a block cannot go down against a glued block, or anywhere in a glued area, except by its owners and operators. Otherwise a wall built flush against a glued door, or a chest dropped in somebody's glued area that its own placer could then never take back, turns the glue against its owner.

Water and lava keep the same rule. Nobody else empties a bucket in or against glue, or fills one from a glued pool. Neither flows into glue from outside it, so a flood cannot wash out glued torches and lava cannot turn glued water to stone, while water an owner pours inside their own area flows as ever. Fire burns no glued block.

Nor does anything that answers to nobody take glue apart. Endermen leave glued blocks where they are and set nothing down in glue. Zombies do not break down glued doors or trample glued turtle eggs. Sheep do not graze glued grass, rabbits leave glued carrots, silverfish do not hide in glued stone, and ravagers, the Wither and the dragon go round or stop at it. Glued farmland is not trampled, glued crops, frogspawn and powder snow are not broken by what goes through them, glued brittle ice does not crack under anyone else's feet or a mob's, nor from the ice beside it giving way, and sand or an anvil does not land in a glued place. A projectile, or a boat on lily pads, answers to whoever shot or steers it, so a stranger's arrow sets off no glued TNT and shatters no glued pot, and nobody else's flint and steel lights glued TNT.

A piston or a dispenser works on glue only when it is glued the same. An owner's piston door inside their area still opens, but a stranger's piston outside it moves nothing in or out, and a stranger's dispenser facing it does nothing at all. Villagers still harvest and replant glued crops, since that is a farm working, and glue holds a block in place rather than as it is, so a bee can still grow a glued crop and a fox can still eat berries off a glued bush.

Nor do anybody else's tools change it. An axe does not strip a glued log, a hoe does not till glued grass, and shears do not carve a glued pumpkin. Bone meal, honeycomb, flint and steel, a brush on suspicious sand and a spawn egg on a spawner do nothing either, nor does a candle on a cake or dye, ink or wax on a sign, and nobody else opens a glued sign to rewrite it. Using a glued block stays open to anyone: a chest or barrel, a cauldron, a composter, a sign's click, reading the book on a lectern, a slice of cake, a disc put in a jukebox or a plant put in an empty pot. What a glued display block shows is the exception, since taking it is taking the block apart: nobody else takes the book off a lectern, a book out of a chiseled bookshelf, a disc out of a jukebox or a plant out of a pot, eats the last slice of a cake or the candle off one. So do the few items that leave a block as it was, such as a lead on a fence, a minecart on a rail or an eye of ender in a portal frame.

## Mobs

Right-click a mob with the Kragle and nothing hurts it but you and operators: not other players, not other mobs, not a blast, fire, lava, a fall or drowning. It still walks and works as it did; the glue keeps it from being broken, not from moving. Nobody else's lead, name tag, bucket, shears or dye works on it either; that list is the `kragle:refused_on_glued_mobs` item tag. A glued mob no longer despawns, and the glue goes with it wherever it goes. Sneak and right-click it with the bottle to take the glue off, as with a block.

A copper golem left to guard a door is the case it was made for. Wax one with honeycomb too: a fully weathered copper golem turns into a statue on its own, and that is not damage for the glue to stop.

The void and `/kill` still end a glued mob, so an operator always has a way to be rid of one. Players cannot be glued.

## Whole areas

An operator can glue a whole area at once, for the players they name: `/kragle <from> <to> [players...]` glues it, and `/unkragle <from> <to>` takes it off.

Any of the players named can break blocks in it, build in it and hurt the mobs in it. Nobody else can. A Kragle the size of the area falls out of the sky, bursts in the middle, and the glue washes out to its edges. Taking it off lifts the glue off as smoke.

An area is glued as a place, not block by block, so a block built in it later is glued too, and breaking one leaves the glue there for whatever comes next. The mobs standing in it when it is glued are glued with it; a mob that walks in afterwards is not. Item frames and paintings hung in it are glued as its blocks are, including ones hung later: nobody else takes one down, takes a frame's item out, puts one in or turns it, and no blast or piston moves one. Whatever was glued in the box before, single blocks, mobs or part of another area, now belongs to the players just named. A bottle cannot take an area's glue off one of its blocks; `/unkragle` on that block can.

## Explosions

A glued block is taken out of the blast rather than given a blast resistance. Resistance belongs to a kind of block; this belongs to one block in one place, and obsidian-proof cobblestone is not a thing to make every cobblestone.

Everything around it goes as it would have. Only the glued block stays.

## For server owners

### Gluing whole areas

Operators can glue an area at once, for whoever they name:

- `/kragle <from> <to> [players...]` glues a box of blocks.
- `/kragle columns <from> <to> [players...]` glues whole columns, from the bottom of the world to the top, between two `x z` corners.
- `/unkragle <from> <to>` and `/unkragle columns <from> <to>` take the glue off everything in a box or in columns.
- `/kragle list` says which areas are glued in the dimension you are in, and for whom.

Name any number of players, online or not, as long as they have been on the server; with nobody named, the area is yours.

### Items that work on glue

The few items that leave a block as it was, such as a lead on a fence, are in the `kragle:works_on_glue` item tag; a datapack can add to it.

### Pandorical

Kragle goes on the server only, beside [Fabric API](https://modrinth.com/mod/fabric-api), and **[Pandorical](https://github.com/fatlard1993/pandorical) is required there and on every player's client**: the bottle is a new item, and a client without Pandorical has no entry for it. The glue itself is all server-side, so a glued block holds whatever the player trying to break it has installed.

### Development

Installing is in [DEVELOPMENT.md](DEVELOPMENT.md).

### License

MIT, see [LICENSE](LICENSE).
