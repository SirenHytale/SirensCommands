# Siren's Commands v1.3.0 - Changelog (CurseForge)

Paste the block below into the CurseForge "Changelog" field when uploading the v1.3.0 file.

---

<span style="color: #2dc26b;"><strong>Siren's Commands v1.3.0</strong></span>

<span style="color: #bfedd2;">An Update 7 compatibility release. No new commands, but the commands that read the world (<em>/rtp</em>, <em>/tpworld</em>, <em>/jump</em>, <em>/thru</em>, <em>/top</em>) were rebuilt for Update 7's new world storage, and the AFK auto-kick got a stability fix. Everything else works exactly as it did in v1.2.0.</span>

<span style="color: #169179;">===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===</span>

<span style="color: #2dc26b;"><strong>Changed</strong>:</span>

<span style="color: #bfedd2;">Now targets Hytale server <strong>0.7.0+</strong> (Update 7, pre-release included). If you are still running a 0.6.x server, stay on v1.2.0 until you update.</span> <span style="color: #bfedd2;">Back up your worlds before moving a server to Update 7: a world saved on the pre-release isn't guaranteed to open on Update 6 again.</span>

<span style="color: #2dc26b;"><strong>Updated for Update 7</strong>:</span>

<span style="color: #bfedd2;"><strong>/rtp</strong> finds its landing spot through Update 7's new chunk system. It loads the destination, reads the real surface height, and still refuses ground that hasn't generated and spots under water or lava. It no longer assumes the old fixed world height, so it also works in worlds taller or deeper than the old 0–319 range.</span> <span style="color: #bfedd2;"><strong>/tpworld</strong> looks up the destination's spawn point the Update 7 way, so a world that fits its spawn to the terrain gets the chance to load it first. A world with no spawn setting at all now gets a clear "no spawn" message instead of an error.</span> <span style="color: #bfedd2;"><strong>/jump</strong> and <strong>/thru</strong> read blocks through Update 7's new block storage, and still stop at the edge of an unloaded area rather than guessing.</span> <span style="color: #bfedd2;"><strong>/top</strong> runs vanilla <em>tp top</em>, which Update 7 improved: it puts you on the highest solid block in your column, and tells you when there is nothing there to stand on.</span> <span style="color: #bfedd2;"><strong>/condense</strong> leaves alone any stack that carries its own quality (new in Update 7), the same way it already leaves worn tools and items with custom data.</span>

<span style="color: #2dc26b;"><strong>Fixed</strong>:</span>

<span style="color: #bfedd2;"><strong>AFK auto-kick</strong>: with <em>Afk-Kick-Minutes</em> turned on, an idle player was disconnected in the middle of the server's world update, which could cause a server error. The kick now waits until that update has finished. The option is off by default, so only servers that turned it on were affected.</span>

<span style="color: #169179;">===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===</span>

<span style="color: #bfedd2;">Requires Hytale server <strong>0.7.0</strong>&nbsp;or later. Upgrading from v1.2.0 is a straight drop-in: your config, homes, mail, nicknames, mutes and playtime all carry over. Drop the jar in <strong>/mods</strong> and restart.</span>
