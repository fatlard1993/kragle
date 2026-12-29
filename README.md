# Kragle

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/kragle"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

A bottle of glue. What you put it on, nobody else takes apart.

![A Kragle bottle the size of a house diving neck first out of the sky onto a village cottage, as /kragle glues an area](screenshots/kragled-house.jpg)

## What it does

Right-click any block with the Kragle and that block is yours. Nobody else can break it, and no explosion takes it either. Sneak and right-click a block you glued and the glue comes off. A mob can be glued too: see [Mobs](docs/mobs.md).

Any block at all: a chest, a spawner, one block of somebody's roof, the bell in the middle of a village. It does not care what the block is, which is the point.

Glue holds the one block it is on and nothing under it. Something that hangs or stands on another block, such as a bell, a torch or a door, still drops if that block is taken, so glue what it hangs on too, and both halves of a door.

## What to know first

- **No recipe.** There is not going to be one. It comes out of `/give`: an operator hands somebody a bottle for a reason.
- **A bottle does one block or one mob.** A block its owner builds onto a glued one is glued with it, though, so a glued house stays glued as it grows.
- **Who can take it off**: the player who glued it, and operators. Nobody else, including whoever owns the land it is standing on.
- **Nothing that answers to nobody**, and nobody else's tools, takes glue apart. Using a glued block stays open to anyone: a chest or barrel, a cauldron, a composter.
- **An operator can glue a whole area at once**, for the players they name.

## Learn more

- [The glue](docs/glue.md): why there is no recipe, who can take glue off, every case it holds against (building, water and lava, mobs, pistons, tools), and explosions.
- [Mobs](docs/mobs.md): what glue keeps from a mob, and what still ends one.
- [Whole areas](docs/areas.md): gluing an area for the players named, and what is glued with it.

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
