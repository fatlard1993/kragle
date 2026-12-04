# Kragle

A Minecraft Fabric mod. A bottle of glue. What you put it on, nobody else takes apart.

## What This Mod Does

Right-click any block with the Kragle and that block is yours. Nobody else can break it, and no explosion takes it either. Sneak and right-click a block you glued and the glue comes off. A mob can be glued too: see [Mobs](#mobs).

Any block at all: a chest, a spawner, one block of somebody's roof, the bell in the middle of a village. It does not care what the block is, which is the point.

## No Recipe

There is not going to be one. A block nobody can break is not a thing to be farmed. It lives in a creative tab and comes out of `/give`, and that is the whole supply — an operator hands somebody a bottle for a reason.

A bottle does one block or one mob, and that is what keeps it in proportion. They stack like anything else — to 64, or as far as [stackz](https://github.com/fatlard1993/stackz) takes a stack where it is installed.

## Who Can Take It Off

The player who glued it, and operators. Nobody else, including whoever owns the land it is standing on.

Both the refusal and the glue say who to ask. A block that simply will not break and says nothing reads as a bug rather than as somebody's.

With [block-tip](https://github.com/fatlard1993/block-tip) installed, a glued block's card says "Kragled by" and the name of whoever glued it, so the question is answered before anybody starts swinging.

## Mobs

Right-click a mob with the Kragle and nothing hurts it but you and operators: not other players, not other mobs, not a blast, fire, lava, a fall or drowning. It still walks and works as it did; the glue keeps it from being broken, not from moving. A glued mob no longer despawns, and the glue goes with it wherever it goes. Sneak and right-click it with the bottle to take the glue off, as with a block.

A copper golem left to guard a door is the case it was made for. Wax one with honeycomb too: a fully weathered copper golem turns into a statue on its own, and that is not damage for the glue to stop.

The void and `/kill` still end a glued mob, so an operator always has a way to be rid of one. Players cannot be glued.

## Explosions

A glued block is taken out of the blast rather than given a blast resistance. Resistance belongs to a kind of block; this belongs to one block in one place, and obsidian-proof cobblestone is not a thing to make every cobblestone.

Everything around it goes as it would have. Only the glued block stays.

## Pandorical

Kragle goes on the server only, and **Pandorical is required there and on every player's client**: the bottle is a new item, and a client without Pandorical has no entry for it. The glue itself is all server-side, so a glued block holds whatever the player trying to break it has installed.

## Development

Installing is in [DEVELOPMENT.md](DEVELOPMENT.md).

## License

MIT, see [LICENSE](LICENSE).
