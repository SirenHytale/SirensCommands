# Siren's Commands v1.4.0 - Changelog (CurseForge)

Paste the block below into the CurseForge "Changelog" field when uploading the v1.4.0 file.

---

<span style="color: #2dc26b;"><strong>Siren's Commands v1.4.0 - Update 8</strong></span>

<span style="color: #bfedd2;">Siren's Commands is ready for Update 8. v1.3.0 shuts an Update 8 server down at start-up, so update the mod before you update your server. This release also brings a rules page players accept, on-screen announcements, festive season info, and one-command world presets that <em>/lockdown</em> can use.</span>

<span style="color: #169179;">===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===</span>

<span style="color: #2dc26b;"><strong>New</strong>:</span>

<span style="color: #bfedd2;"><strong>Rules page</strong>: <em>/rules</em> now opens your server rules as a page with <strong>Accept</strong> and <strong>Later</strong> buttons. Long rulebooks scroll inside the page. The console still gets them in chat.</span>

*   <span style="color: #bfedd2;">Players who have not accepted the current rules see the page a few seconds after joining. <strong>Later</strong> just closes it, and they are asked again next time they join.</span>
*   <span style="color: #bfedd2;">Edited your rules? Raise <em>Rules-Version</em> in the config and everyone is asked to accept them again.</span>
*   <span style="color: #bfedd2;">Nobody is kicked or frozen for not accepting. Turn the join prompt off with <em>Rules-Show-On-Join</em>.</span>

<span style="color: #bfedd2;"><strong>/bctitle &lt;title&gt; | &lt;subtitle&gt;</strong> (staff): an announcement across the middle of every player's screen, the same banner vanilla uses for zone names. Put a <strong>|</strong> between the title and a smaller line under it.</span>

*   <span style="color: #bfedd2;">A copy goes to chat with your broadcast prefix, so nobody who looked away misses it (<em>Broadcast-Title-Chat-Copy</em>).</span>
*   <span style="color: #bfedd2;">How long it stays up (<em>Broadcast-Title-Seconds</em>, 1-30) and whether it uses the larger banner (<em>Broadcast-Title-Major</em>) are config settings.</span>

<span style="color: #bfedd2;"><strong>/season</strong>: Update 8 dresses some creatures up for the holidays. <em>/season</em> shows which festive looks are showing today, until when, and which season comes next.</span>

*   <span style="color: #bfedd2;">It reads every loaded model, so festive models from other mods are listed too.</span>
*   <span style="color: #bfedd2;">While a season is on, the join message says so (<em>Motd-Season-Line</em>).</span>
*   <span style="color: #bfedd2;"><strong>/season on</strong> and <strong>/season off</strong> (admin) switch festive looks for the world you are in. Grant <strong>sirenscommands.season.toggle</strong> to let other staff use them.</span>

<span style="color: #bfedd2;"><strong>/worldpreset</strong> (admin): named sets of world settings, applied to a world in one command.</span>

*   <span style="color: #bfedd2;"><em>/worldpreset</em> lists them, <em>/worldpreset &lt;preset&gt;</em> applies one to your world, and <em>/worldpreset &lt;preset&gt; &lt;world&gt;</em> applies one to any world, from the console too.</span>
*   <span style="color: #bfedd2;">A preset can set PvP, fall damage, creature spawning, frozen creatures, paused time and festive looks, and leaves anything it does not mention alone.</span>
*   <span style="color: #bfedd2;"><strong>PvE</strong>, <strong>PvP</strong>, <strong>Event</strong> and <strong>Maintenance</strong> ship ready to use. Edit them or add your own under <em>World-Presets</em> in the config.</span>

<span style="color: #bfedd2;"><strong>/lockdown + presets</strong>: point <em>Lockdown-World-Preset</em> at a preset (say, Maintenance) and locking the server down also applies it to every loaded world. Lifting the lockdown puts each world back exactly as it was, even after a restart, and a world that isn't loaded at that moment is put back the next time it starts. Off by default, so <em>/lockdown</em> works as before unless you set it.</span>

<span style="color: #169179;">===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===</span>

<span style="color: #2dc26b;"><strong>Updated for Update 8</strong>:</span>

<span style="color: #bfedd2;"><strong>Start-up</strong>: Update 8 removed the shared timer the metrics and the hourly update check ran on, and using it now stops the whole server. Both now run on the mod's own background thread, and the first metrics report no longer slows server start-up.</span>

<span style="color: #bfedd2;"><strong>/rtp</strong> loads the ground at its landing spot before checking it for water and lava. Update 8 loads blocks separately from the height map, so without this an unloaded spot looked dry and could drop you into a lake or lava.</span>

<span style="color: #bfedd2;"><strong>/jump</strong> and <strong>/thru</strong> check that every block they pass through is loaded, so <em>/thru</em> can no longer put you inside a wall that had not loaded yet. Open sky still counts as empty.</span>

<span style="color: #169179;">===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===</span>

<span style="color: #2dc26b;"><strong>Changed</strong>:</span>

<span style="color: #bfedd2;">Now requires Hytale server <strong>0.8.0+</strong> (Update 8, pre-release included). If your server is still on Update 7, stay on v1.3.0 until you update. Back up your worlds before moving a server to Update 8.</span>

<span style="color: #169179;">===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===--===</span>

<span style="color: #bfedd2;">Upgrading from v1.3.0 is a straight drop-in: your config, homes, mail, nicknames, mutes and playtime all carry over, and the new settings fill in with defaults. Drop the jar in <strong>/mods</strong>, remove the old one, and restart.</span>

<span style="color: #bfedd2;">Siren's Commands is free and staying free. If you'd like to support the work, my other mods are in <a href="https://sirenhytale.com/store/">the store</a>.</span>
