# Phantasmon

**A second Pokémon world on top of any Cobblemon server, with nothing to install on it: build your own team, send it
out, trade and battle with it, meet players from other servers, and take part in your community's events.**

Phantasmon gives every player a second team of **Ghost Pokémon**, built exactly as they want them and kept outside the
Minecraft world. You send your Ghosts out to follow you, trade them, battle other players with them in Cobblemon's own
battle engine (under Smogon's or Pokémon Champions' rules if you like), watch and replay those battles, and meet
players from other Minecraft servers in shared hubs. The **Events extension**, included in the main file, adds what a
community needs to run events: trainer NPCs with real AIs, a Pokémon League, Pokémon Reborn's field effects,
tournaments with a live bracket.

**Client-side only, but not standalone.** Nothing goes on the Minecraft server: Phantasmon works on any Cobblemon
server, and in single player. What you own and win lives on a **Phantasmon backend**, a separate program that a
community hosts for its players. Without a backend address, the mod does nothing.

![The PC: a team, 16 boxes and a Pokémon's card](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/01_pc.png)

## Which file to download

This project has two files for each version:

| File | What it contains | For whom |
|---|---|---|
| **`phantasmon-<version>+events-<version>.jar`** (main file) | Phantasmon **and** the Events extension, in one jar | Players of a community that runs events, and organisers. This is the one launchers install. |
| `phantasmon-<version>.jar` (additional file) | Phantasmon alone | Communities that only want the Ghosts, trades, battles and hubs. |

Install **one** of the two, never both. Both need [Cobblemon Battle Showtime](https://www.curseforge.com/minecraft/mc-addons/cobblemon-battle-showtime)
(see [Dependencies](#dependencies)).

## Where it comes from, and who it is for

Phantasmon was made by MystAria for a Cobblemon community that plays on the **Cobblemon Academy** server, where players
cannot add anything to the server. The community wanted more than the server offers: teams built freely for
competitive play, battles under real tournament rules, trades and battles with friends who play elsewhere, and events
run by its own organisers. Phantasmon does all of it from the players' side, with a backend the community hosts
itself.

It is not tied to that server or that community: **any community can use it on any Cobblemon server**, as long as it
hosts its own backend.

- **You join a community that runs Phantasmon:** install the mod, press **H**, enter the backend address your community
  gives you on the Settings page, and save. It connects at once, without restarting the game. There is no default
  address: until you enter one, the mod connects nowhere and does nothing.
- **You play on the Cobblemon Academy server:** the first time you join it without a backend address, the mod asks
  whether you want to join the Phantasmon community of its players, hosted by the mod's author. One click accepts;
  if you refuse, nothing is sent.
- **You run it for your own community:** host the backend (free and open source: a small Java program and a PostgreSQL
  database), then give its address to your players. The guide is linked [below](#host-your-own-backend).

*Phantasmon is not affiliated with or endorsed by Cobblemon Academy.*

## How it works

- **Each player's game** runs the mod. Ghosts are drawn locally by every player who has the mod, with Cobblemon's own
  models, forms and shininess; players without the mod see nothing.
- **The backend** is the only authority: accounts, Pokémon, legality checks, trades, battle results, hubs, events. The
  players' games never talk to each other directly; they go through the backend (a web API and one live connection).
- **Battles** run in Cobblemon's own battle engine, on one of the two players' games, with Cobblemon's battle screen;
  the backend relays the turns to the opponent and the spectators, and records the result.
- **The Minecraft server** is never touched: no plugin, no mod, no command. Your login is proven with Mojang's own
  session check, as a Minecraft server does; your password and tokens never reach the backend.

## What Phantasmon does

### A PC of your own

Right-click a Cobblemon PC block: Cobblemon's PC opens with a ⇄ button at its top right that switches to your
Phantasmon PC, and back. You can also bind "Open PC" in Options → Controls to open it anywhere. Your team and 16
boxes of 30, with a full card for each Pokémon (3D model, types, item, nature, ability, Tera type, moves, IVs and EVs).
Drag and drop between any slots. Import a team straight from a Pokémon Showdown paste.

### An editor for every detail

Nickname, gender, level, shiny, ability, held item, nature, Tera type, IVs and EVs, four moves, all with a live
preview. Paste a Showdown set to fill it in. Every value is checked by the backend: no illegal stats. A Pokémon can be
set as **terastallized from the start**, in its Tera type.

![The editor: every detail of a Pokémon, checked for legality](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/08_editor.png)

### Ghosts that follow you

Cobblemon's party key (**O**) now also shows your Ghost team; pick a Ghost and press **R** to send it out with
Cobblemon's own Poké Ball animation. It follows you, roams when you stand still, and every other player with
Phantasmon sees it.

### Trade

Look at a player and pick **Ghost Trade** in Cobblemon's interaction wheel (**R**). Both of you see each other's team,
make an offer, confirm, and both Pokémon change hands at once.

### Battle

Pick **Ghost Battle** in the wheel. A lobby opens on both screens:

- your Ghost team or your Cobblemon party;
- the format: free, Pokémon Showdown's own rules (National Dex, Gen 9 tiers…), **Pokémon Champions** formats, singles
  or **doubles** (pick 4 of 6, as in VGC), or a **random battle** with a team generated for you; each Pokémon that
  breaks the rules is circled in red, with the reason;
- your lead, kept hidden from your opponent;
- an optional turn timer;
- the intro, the arena and the music, from Cobblemon Battle Showtime.

The battle runs in Cobblemon's engine with Cobblemon's battle screen and animations, staged by
[Cobblemon Battle Showtime](https://www.curseforge.com/minecraft/mc-addons/cobblemon-battle-showtime): cinematic camera, intros, battle
ambiances and your own music. Mega Evolution, Z-Moves and Terastallization are played and staged.

**New Megas:** the Mega Evolutions of Pokémon Legends Z-A and Pokémon Champions (49 forms, their Mega Stones and new
abilities) are available in Ghost battles, in the free and Champions formats. Their 3D models are not included: the
Pokémon keeps its normal model, with Showtime's Mega set piece.

![The battle lobby: each Pokémon that breaks the format is circled in red](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/02_battle_lobby.png)

![A Ghost battle in Cobblemon's engine, staged by Cobblemon Battle Showtime](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/03_battle.png)

### Watch and replay

- **Spectators:** pick **Watch the battle** in the wheel on a player who is battling, even if the battle started
  long ago.
- **Replays (H → Replays):** every Ghost battle is recorded for both players. Keep your favourites, rename them, share one with
  another player, and replay it on the spot in your world: pause, step by action or by turn, ×1, ×2 or ×5.

![A replay playing in the world, with its turn bar](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/04_replay.png)

### Hubs between servers

Hubs bring together players from **different Minecraft servers**, with nothing installed on any of them. A player
places an **Anchor** (a 21-block zone) on their server; the hub's build appears in it for every Phantasmon player of
that server. Step in, and you see the players who came in through other servers' anchors, with their skins and
Ghosts: talk with `/hc`, trade, battle, watch. Your real coordinates and your server's address are never shared. With
[Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat), you hear the hub's players by their avatar.

![A hub: players from two servers side by side](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/10_hub.png)

### Rewards, looks and music

- Communities can reward their players: auras and looks on their Pokémon, reserved battle intros and ambiances. Admins
  give them from the game.
- The music page of the menu lists the battle tracks of your active resource packs: untick those you never want to
  hear.

### For admins

Admins (listed in the backend by whoever hosts it) get admin pages in the menu: players, hubs and their builds,
rewards, admins, a solo battle to test a team. Everything is done from the game, nothing on the Minecraft server.

**What an admin can do to players**, so you know before you join a community: open any player's PC, edit or delete
their Pokémon, stop a battle they are in, mute them in the hubs' chat, lock that chat to admins only, and restart the
backend. Pick a community whose admins you trust.

## What the Events extension adds

Included in the main file. Everything it adds is run from the game by the community's organisers (its Phantasmon
admins) and stored on its backend, which needs the free **Phantasmon Events module** (one file, see
[below](#host-your-own-backend)). On a backend without the module, the extension does nothing.

### Trainer NPCs

Place a trainer anywhere, with any player's skin, and give it a team copied from yours. Players challenge it through
Cobblemon's interaction wheel, with their Ghost team or their Cobblemon party, in a full Phantasmon battle lobby.

- **AI levels**, from random to an **expert AI** that reads the battle (it knows the usual competitive sets from
  Smogon's usage statistics), and an AI adapted from [Pokémon Reborn](https://www.rebornevo.com)'s, with its settings
  and its reasoning about the field.
- **What its battles impose:** the format (free, Smogon or Champions rules, singles or doubles), the intro and the
  ambiance from Cobblemon Battle Showtime, the NPC starring in the intro. The player cannot change them in the lobby.
- **Events:** NPCs are grouped by event. Prepare an event closed (only organisers see its NPCs and can test them), then
  open it: all its NPCs appear for the players at once.
- One editor for everything: name, skin, event, AI, format, intro, ambiance, team, place.

![The event trainer editor](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/05_npc_editor.png)

### A Pokémon League

Battle intros made for a League, in Cobblemon Battle Showtime: **gym leaders** (one intro per type, in the type's
colours, with its symbol), the **Elite Four** (a grander entrance) and the **Champion** (the grandest of all). Give
them to an NPC, or as a reward to a player: a player who became a gym leader gets their gym's intro.

![The Champion's intro](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/06_champion_intro.png)

### League Reborn: field effects

The field effects of the fan game [Pokémon Reborn](https://www.rebornevo.com), adapted to Cobblemon's battle engine as a
battle rule:

- every field of the game, each with its own effects on moves, abilities and items, the seeds and the Amplifield Rock;
- a Cobblemon Battle Showtime ambiance and stadium for each field, and a transition when a move changes the field;
- players around a battle see its field from afar;
- an organiser imposes a field on an NPC's battles, or gives a field as a reward: its owner can turn it on in the
  battle lobby.

![A League Reborn field: Crystal Cavern](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/07_reborn_field.png)

### Tournaments

- **Swiss** or **double elimination**, best of 1, 3 or 5, in a Smogon or Champions format.
- **Planned steps:** registration, check-in, start; set the dates and the tournament runs itself.
- **In game**, a Tournaments page in the Phantasmon menu: list, players, matches, standings, the bracket, and the
  organisers' tools. Each match opens the usual battle lobby for both players, in the tournament's format.
- **A public web page** for each tournament, served by your backend: bracket, standings, matches, players' heads,
  updated live.


### Mirror hubs

An organiser can copy a zone of a multiplayer server into their own single-player world, as a Phantasmon hub: players
from other servers then meet in that copy, see it change live, talk, trade and battle there.

**How the copy is made, and who sends it:** when a player who has the extension walks near the zone an organiser chose
as a mirror hub's source, their game reads the blocks of that zone as the server sends them and uploads them to the
backend (the whole zone the first time, then each block that changes, including what blocks hold, such as the text of
signs). Nothing is sent to the Minecraft server. **Only set up a mirror hub on a server whose owners agree**: many
servers forbid copying their builds, and the builds belong to their authors.

Sending is on by default. Any player can turn it off: Phantasmon menu (**H**), Settings, "Hub terrain sync"; their
game then reads and sends nothing.

![A mirror hub: a server's build, copied into a solo world](https://raw.githubusercontent.com/TrAdrienGit/Phantasmon-Client/main/art/publication/screenshots/09_mirror_hub.png)

### Public web pages

The Events module also serves public web pages for your community: each tournament's page, and a wiki of the League
Reborn fields. They show players' names and heads (from their Minecraft skins) and match results.

### Coming later

A betrayal game for nine players, played in rooms built in a hub (escape-game rooms, secret votes, roles, ghosts, a
game master), with Simple Voice Chat lowering or muting what each player hears of the others. It is in development and
not open to players yet.

## How to use

**Players**

| Key or action | What it does |
|---|---|
| **H** | The Phantasmon menu: your replays, hubs and your anchors, tournaments (with Events), music, settings (backend address, menu style, extension settings); admins also get the game master, rewards and admins pages. Press it again to close. Until a backend address is set, it only shows Settings. |
| **⇄** in Cobblemon's PC | Your Phantasmon PC (or bind "Open PC" in Controls). |
| **O** (Cobblemon's party key) | Cycles to your Ghost team; **R** sends the picked Ghost out or recalls it. |
| **R** on a player (Cobblemon's wheel) | Ghost Trade, Ghost Battle, Watch the battle. With Events: challenge an event NPC. |

Change the keys in Options → Controls → Phantasmon (and Phantasmon Events, which also has an unbound "Tournaments"
key). Everything else is done from the screens and the chat buttons. The few commands: `/phantasmon login` (log in
again by hand), `/phantasmon hub leave`, and `/hc <message>` for the hub's chat. French and English.

**Organisers (with Events)**

- `/phantasmon event npc create <event> <name>` places a trainer where you stand; `npc edit` opens the nearest one's
  editor; `npc move` brings it to you.
- `/phantasmon event open <event>` / `close <event>` shows or hides an event's NPCs; `list` lists the events.
- Tournaments are created and run from their page in the Phantasmon menu.
- Mirror hubs: created in the hub manager ("Event hubs" tab); `/phantasmon event hub anchor <hub>` places the source
  zone on the server, or the copy in your single-player world.

## Network and privacy

Phantasmon is an online mod: it needs a backend, and it talks to it while you play.

- **The backend**: only the one whose address **you** enter in Settings (`config/phantasmon.json`), or accept when
  the mod offers its author's on the Cobblemon Academy server. There is no default: until you enter or accept one,
  the mod connects nowhere. Whoever hosts that backend is responsible for the data it
  keeps. The mod sends it:
  - your Minecraft UUID and username (your account there);
  - your Pokémon, trades, battles, their results and their replays;
  - while you play: which server you are on, as a SHA-256 hash of its address rather than the address in clear (a hash
    of a known public address can still be matched to it), your dimension, and your position, so that players on the
    same server and dimension see your Ghost; in a hub, only your position inside the hub's zone;
  - your emotes, your pose and whether your microphone is on, so the other players see them;
  - the moves of your Ghost battles, relayed by the backend to your opponent and the spectators;
  - in a hub: your **chat messages**, relayed to the hub's players and written with your username in the backend's
    log files (kept 30 days by default), so admins can moderate; your **voice** (Simple Voice
    Chat), relayed to the hub's players as it is and never recorded;
  - for an admin who copies a zone of their world into a hub's build: the blocks of that zone;
  - **with Events**: event NPCs, tournaments, registrations and results; and, near the source zone of a mirror hub,
    the blocks of that zone, as described above (you can turn it off).
- **Mojang**: to log in, the mod proves your Minecraft session to Mojang's session server, the same check a Minecraft
  server makes; your password and tokens never reach the backend. Player skins come from Mojang as in vanilla.
- **Deleting your data**: Settings has a button that deletes your account and personal data on the backend, at once. The
  Privacy tab next to it sums up the [privacy policy](https://github.com/TrAdrienGit/Phantasmon-Client/blob/main/PRIVACY.md).
- **GitHub**: once per game launch, when a backend address is set, the mod asks GitHub's public API (`api.github.com`)
  whether a newer version exists, and tells you in the chat. The request carries the installed version and, like any
  connection, your IP address; no username, no account data. Turn it off in Settings.
- Nothing else, and no other server. Nothing is sent when no backend is set or reachable. Tournament results and
  players' names are shown on the backend's public web pages.

## Dependencies

**Required mods**

| Mod | Version |
|---|---|
| [Fabric Loader](https://fabricmc.net/use/) | 0.18.1 or later, Minecraft 1.21.1, Java 21 |
| [Fabric API](https://modrinth.com/mod/fabric-api) | any for 1.21.1 |
| [Cobblemon](https://modrinth.com/mod/cobblemon) | 1.8.1 or later |
| [Cobblemon Battle Showtime](https://www.curseforge.com/minecraft/mc-addons/cobblemon-battle-showtime) | 1.8.0 or later (1.x) |

**Optional mods**

| Mod | Adds |
|---|---|
| [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) | Voice in the hubs (also needed on the server or in the single-player world). |
| [Mod Menu](https://modrinth.com/mod/modmenu) | Opens the Phantasmon menu from the mod list. |
| [Cobblemon Battle Extras](https://modrinth.com/mod/cobblemon-battle-extras) | Works alongside. |

**Also needed:** a premium (Microsoft) Minecraft account, and a Phantasmon backend (with the Events module for the
Events part).

## Host your own backend

The backend is free and open source (Java 21 + PostgreSQL). One backend serves a whole community, on as many Minecraft
servers as you like. Step-by-step guide (build, database, settings, HTTPS, players' address, updates, and section 7
for the Events module, one file dropped in the backend's `addons/` folder):
**https://github.com/TrAdrienGit/Phantasmon-Backend/blob/main/Documentation/guides/self-hosting.md**

## Known limits

- Models come from each player's own Cobblemon and resource packs: a Pokémon form that one player's pack lacks shows
  with its base model on their screen.
- The hubs' builds are blocks only your game knows: the Minecraft server does not, so standing on them can look like
  flying to it. A server with flight disabled or a strict anti-cheat may kick you.
- On servers running Cobblemon Delta (as Cobblemon Academy does), its client mod replaces Cobblemon's battle screen;
  Phantasmon works with it.

## How it was made

Phantasmon and its Events extension were developed with the help of generative AI coding tools, under their author's
direction, design and testing in game with the community. The held item icons and the Reborn item icons are drawn by
scripts that were also written with AI; the mod's icon is hand-made. Pokémon models, animations and battles come from
each player's own Cobblemon; the mod contains no game assets and no music.

## Credits

- **[Pokémon Reborn](https://www.rebornevo.com)** by Amethyst and the Pokémon Reborn team: the League Reborn field data
  and effects, the move table and the Reborn AI are adapted from the game's scripts, as its FAQ allows with credit.
  The game's texts and graphics are not included. Phantasmon is not affiliated with or endorsed by the Pokémon Reborn
  team.
- **[Smogon](https://www.smogon.com/stats/)**: the expert AI's competitive sets come from Smogon's usage statistics.
- **[Pokémon Showdown](https://github.com/smogon/pokemon-showdown)** (MIT): the data of the new Megas.

## Links

- Mod source and issues: https://github.com/TrAdrienGit/Phantasmon-Client
- Events extension and its backend module: https://github.com/TrAdrienGit/Phantasmon-Events
- Backend source: https://github.com/TrAdrienGit/Phantasmon-Backend
- License: Apache 2.0
- Author: MystAria. Contact: the issue tracker, https://github.com/TrAdrienGit/Phantasmon-Client/issues

**NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.**

*A fan project, not affiliated with Nintendo, The Pokémon Company, Game Freak, the Cobblemon team, Cobblemon Academy or
the Pokémon Reborn team.*
