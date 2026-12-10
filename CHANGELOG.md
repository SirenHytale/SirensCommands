# Siren's Commands - Changelog

Release notes before 1.3.0 are in `CHANGELOG_DISCORD.md` and `docs/changelog-*.html`.

## 1.4.0

*Updated for Hytale Update 8.* Built against Hytale Server API *0.8.0-pre.8* (the Update 8
pre-release). `ServerVersion` is now `>=0.8.0-pre.0 <0.9.0`: this version does not run on an
Update 7 server - stay on 1.3.0 there. Back up worlds before moving a server to Update 8.

### New

- *Rules page.* `/rules` now opens the server rules as a page with Accept and Later buttons (the
  console still gets them in chat). A player who has not accepted the current rules sees the page a
  few seconds after joining; Later just closes it, and they are asked again next time. Raise
  `Rules-Version` after editing the rules to ask everyone again. `Rules-Show-On-Join` turns the
  join prompt off. Nobody is kicked or frozen for not accepting.
- *`/bctitle <title> | <subtitle>`* (staff) shows an announcement across the middle of every
  player's screen, the banner vanilla uses for zone names; a `|` splits off a smaller second line.
  It is copied to chat with the broadcast prefix unless `Broadcast-Title-Chat-Copy` is off;
  `Broadcast-Title-Seconds` (1-30) sets how long it stays up and `Broadcast-Title-Major` switches to
  the larger banner.
- *`/season`* shows which of Update 8's festive looks (the seasonal model outfits) are showing
  today, until when, and which season comes next. It reads every loaded model, so festive models
  from other mods count too, and it notes when `/model seasondate` is overriding today's date.
  `/season on` and `/season off` (admin) switch festive looks for the world you are in. The join
  message gains a festive line while a season is on; `Motd-Season-Line` turns it off.
- *World presets.* `/worldpreset` (admin) lists named sets of world settings; `/worldpreset
  <preset>` applies one to your world and `/worldpreset <preset> <world>` to any world (also from
  the console). A preset can set PvP, fall damage, creature spawning, frozen creatures, paused time
  and festive looks, and leaves anything it does not mention alone. Four ship by default: PvE, PvP,
  Event and Maintenance. Edit them under `World-Presets` in the config. Changes are saved with the
  world, like vanilla's own world settings.
- *`/lockdown` can apply a preset.* Set `Lockdown-World-Preset` (empty by default, so nothing
  changes unless you opt in), for example to `Maintenance`, and locking down applies it to every
  loaded world. Lifting the lockdown puts back exactly the settings it changed, even after a
  restart. A world that is not loaded at that moment is put back the next time it starts. A preset
  setting changed by hand during the lockdown is also put back to its pre-lockdown value.

### Updated for Update 8

- *Server no longer shuts down at boot on Update 8.* Update 8 removed the shared server timer the
  metrics and the hourly update check ran on, and touching it now stops the whole server. Both now
  run on the mod's own background thread, which is stopped cleanly on shutdown. The first metrics
  report no longer runs during server start-up, and the hourly update check can no longer be
  scheduled twice.
- `/rtp` loads the ground at the landing spot before checking it for water and lava. Update 8 loads
  a world's blocks separately from its height data, so an unloaded spot read as dry land and could
  drop a player into a lake or lava. A spot that still has not loaded is skipped like any other bad
  spot.
- `/jump` and `/thru` check that every block they pass through is loaded, not only the chunk
  column. Before, an unloaded block read as air on Update 8, so `/thru` could put a player inside a
  wall. They still stop at an unloaded area rather than guessing; empty sky and the space below the
  world still count as empty.
- Under the hood: the jar now deploys on macOS as well as Windows, and an install removes the
  previous version's jar from the server's mods folder so the server never loads two copies.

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
