# Phantasmon Client

> Client-only Fabric mod for Minecraft 1.21.1 + Cobblemon 1.8.1. Players create, edit, send out, trade and battle fully custom **Ghost Pokémon** — visible only to other players who also run the mod.

## Overview

Phantasmon never touches the Minecraft server: no server mod, no plugin, no server-side entity. The mod talks only to the [Phantasmon Backend](https://github.com/TrAdrienGit/Phantasmon-Backend), the single source of truth, over REST (data) and one WebSocket (presence, Ghosts, live trades, live battles). A player without the mod sees nothing at all.

Full documentation (player guide, commands, architecture, build and QA guides, specifications, project status) lives in [`Documentation/`](./Documentation/README.md), in French.

## Features

| Feature | How |
|---|---|
| **Login** | Automatic on world/server join when the backend is up (Mojang session proof → JWT, kept in memory and auto-refreshed). Manual fallback: `/phantasmon login`. Version handshake first; outdated clients get a download link. |
| **PC** | From a Cobblemon PC block (⇄ button), or a key you bind. Team rail, full Pokémon card (3D model, types, item, nature ±, ability, Tera, Hidden Power, moves with types, IV/EV), 16 boxes × 30 slots, loose boxes or team boxes (one team per row), named boxes, word search. Drag & drop between any slots (move or swap), multi-pick, whole team into a row. Showdown import window (paste, live check, model preview) and export. Delete with confirmation. |
| **Editor** | **ÉDITER** in the PC. Live preview card + form: nickname, gender (when the species allows it), level, shiny, ability (species' own), held item (battle items, Z-Crystals and Mega Stones held virtually, searchable), nature, Tera type, *terastallized from the start*, IVs/EVs (live EV total, Hidden Power), 4 moves (searchable, no duplicates). |
| **Ghost Pokémon** | Cobblemon's party keys on the Ghost overlay (**O** cycles to it, up / down picks, **R** sends out or recalls), with Cobblemon's Poké Ball animations. Rendered client-side with Cobblemon's own models (forms, gender, shiny, looks won as rewards), follows you smoothly, roams around when you stand still, despawns on recall, death, dimension change or disconnect. |
| **Live trade** | Cobblemon's interaction wheel (**R** on a player → *Ghost Trade*). The other player clicks **[Accept]** in chat; both get the trade screen, pick an offer, flag *ready*: the backend swaps both Pokémon atomically. |
| **Ghost battle** | The wheel (**R** on a player → *Ghost Battle*), or an event NPC (Phantasmon Events). A lobby to pick the format (Smogon formats), the intro, the scene and the field; the backend picks a host client, which runs Cobblemon's own battle engine; both players get Cobblemon's native battle UI, staged by Cobblemon Battle Showtime. Optional 90 s turn timer. Spectators through the wheel (*Watch the Ghost battle*), also mid-battle. |
| **Hubs** (Phantasmon Network) | Players of different servers meet in shared hubs: avatars with skins, chat, 3D voice (Simple Voice Chat), emotes, trades and battles across servers. Managed in the Phantasmon menu (**H**). |
| **Replays** | Every Ghost battle recorded for both players: recent and favourite replays, sharing with another player, playback in the world (pause, step, ×1 / ×2 / ×5). Opened from the Phantasmon menu's **Replays** tab. |
| **Phantasmon menu** | **H**, the only default key: Replays, Hubs, add-on pages (Tournaments with Phantasmon Events), Music, add-on tools, Rewards and Admins for admins, Settings (backend address). Until a backend address is set, it only shows Settings and the rest of the mod does nothing. |
| **Rewards** | Looks (recoloured textures, glowing shells, auras, size) and reserved intros and ambiances, given by an admin. |
| **Commands** | Only `/phantasmon login`, `/phantasmon hub leave\|chat`, `/hc` and the admin ones (D-39). Full list: [`commands-and-keybinds.md`](./Documentation/reference/commands-and-keybinds.md). |

All player-facing text is translated (French and English); backend errors arrive as `ERROR_*` codes and are translated locally. Keybinds are rebindable under *Options → Controls → Phantasmon*.

## Tech stack

| | |
|---|---|
| Minecraft | 1.21.1 (official Mojang mappings) |
| Loader | Fabric Loader ≥ 0.18.1, Fabric API 0.116.17+1.21.1 |
| Cobblemon | 1.8.1 (Fabric) |
| Language | Java 21 |
| Build | Gradle + Fabric Loom — **needs a JDK 25 to run Gradle** (compiled bytecode still targets Java 21) |
| Tests | JUnit 5 |

## Requirements

- **JDK 25** to build (Loom requirement). JDK 21 is enough to *play*.
- A Minecraft 1.21.1 client with Fabric Loader, Fabric API, Cobblemon 1.8.1 and Cobblemon Battle Showtime 1.7.39 or later.
- A reachable Phantasmon Backend. There is no default address: enter your community's in the Phantasmon menu (**H**, Settings page; used as soon as it is saved) or as `backend_url` in `config/phantasmon.json` (created empty on first launch; a hand edit needs a restart). Without one, the mod connects nowhere. On the Cobblemon Academy server, the mod offers its community's address, used only if you accept.
- A premium (Microsoft) Minecraft account — offline accounts are not supported.

## Build & run

```bash
./gradlew build        # jar in build/libs/phantasmon-client-<version>.jar
./gradlew runClient    # development Minecraft instance with the mod loaded
./gradlew test
```

On a machine whose default Java is 21, point Gradle at a JDK 25 for that command only, e.g.:

```bash
JAVA_HOME="C:\Program Files\Microsoft\jdk-25.0.4.101-hotspot" ./gradlew build
```

A local, untracked `scripts/deploy-to-prod-server.sh` builds once and copies the jar to the test instances. Guides: [build](./Documentation/guides/building.md), [install](./Documentation/guides/installing.md), [testing & QA](./Documentation/guides/testing-and-qa.md); the history of every development pass is in [`development-journal.md`](./Documentation/project/development-journal.md).

## Project structure

```text
src/client/java/com/mystaria/phantasmon/client/
├── admin/       # admin commands (player PC, stop battle, reboot, solo battle, hub chat moderation)
├── api/         # PhantasmonApi: extension points for add-ons (Phantasmon Events)
├── audio/       # sound effects
├── auth/        # Mojang join proof, JWT session, auto-refresh
├── battle/      # Ghost battles: lobby, host-side Cobblemon engine, relay, visuals, spectators
├── command/     # /phantasmon login and chat actions (Brigadier, client-side)
├── compat/      # optional mods (Battle Extras, Mod Menu, Emotecraft, Simple Voice Chat)
├── ghost/       # presence WebSocket session, client-only Ghost entities, looks
├── gui/         # PC (and its ⇄ swap with Cobblemon's PC), editor, trade, lobby, replay screens and the Phantasmon menu
├── hub/         # hubs (Phantasmon Network): avatars, builds, chat, hub manager
├── mixin/       # Mixins (interaction wheel, party keys, Ghost labels, hub builds, Battle Extras, looks)
├── network/     # REST + WebSocket clients, error-code translation
├── pokemon/     # DTOs, Showdown parser/mapper, natures, Hidden Power, gender
├── replay/      # battle replays: recording on the host, .phr files, in-world player
├── trade/       # live trade state/controller
├── version/     # client/backend version compatibility
├── voice/       # hub voice through Simple Voice Chat
└── wheel/       # Ghost Trade / Ghost Battle / Watch entries in Cobblemon's interaction wheel
src/main/resources/assets/phantasmon/
├── lang/        # fr_fr.json, en_us.json
└── textures/gui/  # PC sprites + trade/ (generated by scripts/generate_trade_textures.py)
```

The PC, editor and trade screens extend `gui/PhantasmonCanvasScreen`: a 1600×900 px layout drawn at 80 % of the window, with pixel-snapped lines and text, shared panels, slots, Pokémon card, buttons and modals.

## Tests

`./gradlew test` covers the logic that doesn't need a running game: Showdown parsing and identifier mapping, natures, Hidden Power, gender resolution, version compatibility, live-trade state, Gson UUID handling. Rendering and world interaction are checked by manual QA (see the building doc).

## License

Apache License 2.0 — see [`LICENSE`](./LICENSE). Free to use, modify and redistribute; forks and redistributions must keep [`NOTICE`](./NOTICE) and credit the original author.

## Privacy

What a backend knows about you, for how long, and how to delete it: [PRIVACY.md](PRIVACY.md).
