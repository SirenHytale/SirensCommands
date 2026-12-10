# Siren's Commands Discord Changelog - v1.4.0

Discord chat markdown doesn't support inline colors (that's a CurseForge-only HTML trick), so this uses Discord's native heading/bullet formatting with single-asterisk emphasis. Copy-paste the block below directly into Discord as one message (1510 characters, under the 2000 cap). The full details are in `CHANGELOG_CURSEFORGE.md`, which the message links to.

---

## ⚔️ Siren's Commands v1.4.0 -- Update 8

*Now built for Hytale's Update 8.* v1.3.0 shuts an Update 8 server down at start-up, so update the mod before your server. Still on Update 7? Stay on v1.3.0.

### ✨ New
- *Rules page* -- `/rules` opens your rules with *Accept* and *Later* buttons, and new players see it a few seconds after joining. Edited the rules? Raise `Rules-Version` and everyone is asked again.
- `/bctitle <title> | <subtitle>` -- an announcement across everyone's screen, with a copy in chat.
- `/season` -- which festive looks are showing, until when, and what's next. Admins can switch them per world with `/season on` and `/season off`.
- `/worldpreset` -- PvE, PvP, Event and Maintenance world settings in one command, or your own from the config.
- `/lockdown` can apply a preset to every world and put each one back exactly as it was when you lift it (opt-in: `Lockdown-World-Preset`).

### 🔧 Fixed for Update 8
- Start-up no longer stops the server: metrics and the update check run on the mod's own thread.
- `/rtp` can't drop you into a lake or lava that hadn't loaded yet.
- `/thru` can't put you inside a wall that hadn't loaded yet.

Drop-in upgrade: config, homes, mail, nicknames, mutes and playtime all carry over. Back up your worlds before updating your server.

📜 Full changelog on CurseForge: <https://www.curseforge.com/hytale/mods/sirenscommands>

Free, and staying free -- if you'd like to support the work: <https://sirenhytale.com/store/>

@Siren's Commands Changelog

---

# Siren's Commands Discord Changelog - v1.2.0

v1.2.0 updates the mod to run on current Hytale servers and tightens up permissions -- no new commands, but *if you run homes, nicknames, kits, or the inventory-tidy commands open to everyone right now, check your permission groups after updating.*

---

## ⚔️ Siren's Commands v1.2.0 -- Compatibility & Permissions Update

*Now targets Hytale server 0.6.0-pre.13.1*, up from 0.5.x. Every command carried over with zero code changes needed for the server-version jump itself.

### 🔒 Permission changes
- *Homes* (`/sethome`, `/home`, `/homes`, `/delhome`), *nicknames* (`/nick`, `/realname`), `/kit`, and the *inventory-tidy commands* (`/condense`, `/sortinv`, `/trash`) are now **staff-gated** instead of open to every player.
- *Every single command* in the mod now declares its own dedicated permission node (`sirenscommands.<command>`), so any one of them can be granted or revoked independently of its rank -- previously most commands only had an implicit, auto-generated node.

### 🔧 Changed
- Requires server *0.6.0-pre.13.1* or later now, not 0.5.x.

### 🔩 Under the hood
- Built with JDK 26.
- Rebuilding while a server has the old jar open now deletes it before copying the new one in, instead of overwriting it in place -- avoids a half-old-half-new jar throwing `NoClassDefFoundError` on a live server.

Free, and staying free -- if you'd like to support the work: <https://xianxia.dev/store/>

@Siren's Commands Changelog

---

# Siren's Commands Discord Changelog - v1.1.0

Discord chat markdown doesn't support inline colors (that's a CurseForge-only HTML trick), so this uses Discord's native heading/bullet formatting with single-asterisk emphasis. Copy-paste the block below directly into Discord.

Note: a plain user message caps out at 2000 characters. The block below is 1,954 -- it posts as a single message with no splitting, but it is close enough to the ceiling that any edit needs re-counting. (It is comfortably inside one webhook embed, those cap at 4096, so an embed leaves room to restore anything trimmed.)

Making room for the store line cost three asides: the teleport warmup's cancel condition (it breaks if you move or take damage), the AFK idle timer, and half the `/back` explanation. All three survive in full on the CurseForge page. If you post this as a webhook embed instead, the 4096 cap leaves room to put them back.

The CurseForge changelog names all sixty-seven commands across eleven sections. That is the right shape for a file page someone opened on purpose, and the wrong shape for a post someone is scrolling past -- so this version groups them four ways and leads each group with what it is for. Every command still appears; only the prose around them was cut.

Two things kept an explanation on purpose. The *no player-to-player messaging at all* line, because it is the single most surprising gap in vanilla Hytale and the strongest reason to read further. And `/back`, because it is the one entry that changes behavior players already rely on -- "it goes somewhere else now" without any why would read as a regression rather than the fix it is. Its reason is compressed to a clause rather than dropped, which is the least it can carry and still land.

---

## ⚔️ Siren's Commands v1.1.0 -- The Big One

*Nine commands became sixty-seven*, plus a config file, saved player data and real permissions.

### 💬 Talking to people
- *Private messages* -- `/msg`, `/reply`, `/msgtoggle`, `/socialspy` for staff. Hytale has no player-to-player messaging at all. Now it does, across worlds.
- *Mail* -- `/mail send` reaches anyone who has ever played here, online or not. Unread letters greet you at login.
- *Ignore* -- chat and DMs, stored by account, so a rename won't shake it off.

### 🧭 Getting around
- *Teleport requests* -- `/tpa`, `/tpahere`, accept, deny, cancel, with an optional warmup.
- *Homes* -- `/sethome`, `/home`, `/homes`, `/delhome`, with per-rank limits.
- Plus `/rtp`, `/jump`, `/thru`, `/tphere`, `/tpall`, `/tpworld`.

### 🛡️ Running a server
- *Chat moderation* -- `/mute` (offline too), `/mutechat`, `/slowchat`, `/lockdown`. All four survive a restart.
- *Staff* -- `/helpop`, `/report`, `/staff`, `/broadcast`.
- *History* -- `/playtime`, `/seen`, `/firstjoin`, `/whois`, `/near`, `/mods`, `/afk`.
- *Pages and kits* -- `/motd`, `/rules`, `/kit`, with permissions and cooldowns.

### 🎒 Comfort
- *Nicknames* -- unique, so nobody can impersonate you.
- `/heal`, `/repair`, `/god`, `/trash`, `/condense`, `/sortinv`, `/clearinv`.
- `/sun`, `/rain`, `/storm`, `/dawn`, `/midday`, `/dusk`, `/midnight`.

### 🔧 Changed
- *`/back` now returns you to where you died*, instead of shortcutting vanilla's teleport history -- which a death never enters.
- `/scmds` is grouped now. Sixty-seven commands do not fit in a chat window.

*Config.json* writes itself on first boot with everything at its default, and homes, mail, nicknames, mutes, god mode and playtime all persist. Requires Hytale server *0.5.x*.

Free, and staying free -- if you'd like to support the work: <https://xianxia.dev/store/>

@Siren's Commands Changelog
<https://www.curseforge.com/hytale/mods/sirenscommands/files/???????>
