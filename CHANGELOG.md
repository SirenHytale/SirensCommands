# Siren's Commands - Changelog

Release notes before 1.3.0 are in `CHANGELOG_DISCORD.md` and `docs/changelog-*.html`.

## 1.3.0

*Updated for Hytale Update 7.* Built against Hytale Server API *0.7.0-pre.5.1* (the Update 7
pre-release). `ServerVersion` is now `>=0.7.0-pre.0 <0.8.0`: this version does not run on an
Update 6 server - stay on 1.2.0 there. Once an Update 7 server has opened a world, an Update 6
server cannot open it again, so back up before upgrading.

- `/rtp` finds its landing spot through Update 7's new chunk API: it loads the destination column,
  reads its surface height, and still refuses empty columns and spots under water or lava. It no
  longer assumes the old fixed world height, so it also works in worlds taller or deeper than the
  legacy 0-319 range.
- `/tpworld` resolves the destination's spawn point the Update 7 way (asynchronously, so a world
  that fits its spawn to the terrain can load it first), then teleports. A world with no spawn
  setting at all now gets the "no spawn" message instead of an error.
- `/jump` and `/thru` read blocks through Update 7's section storage; they still stop at an
  unloaded area rather than guessing.
- `/condense` no longer merges a stack that carries its own quality (an Update 7 per-stack
  quality override): it is left as it is, like worn tools and items with custom data.
- `/top` now uses Update 7's vanilla `tp top`, which lands on the highest walkable surface (it can
  stop under an overhang with headroom rather than always on the very top) and refuses a column
  with nothing in it.
