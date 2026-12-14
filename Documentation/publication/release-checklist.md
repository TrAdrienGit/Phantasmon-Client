# Publishing on CurseForge: release checklist

> **CurseForge only (decided 2026-12-14).** Phantasmon (bundle and Phantasmon alone) is published on CurseForge;
> publishing on Modrinth was dropped, as for Showtime. The Modrinth rows and sections below are kept for reference only.

> **One project since 2026-12-04**: Phantasmon and Phantasmon Events are published as a single project,
> « Phantasmon », with two files per version (decision below). This file and [`description.md`](description.md) cover
> both mods; `Phantasmon-Events/Documentation/publication/` only points here. Platform audit of 2026-11-25:
> [`audit-plateformes.md`](audit-plateformes.md). Contact: the GitHub issue tracker (no e-mail address, 2026-11-25).

Same process as Cobblemon Battle Showtime (`Cobblemon-Battle-Showtime/Documentation/publication/`), which keeps its own
project. Page text for both sites: [`description.md`](description.md), in Markdown (on CurseForge, pick the Markdown
editor). The page's images are in `art/publication/screenshots/` (in-game captures, committed) and are linked by their
`raw.githubusercontent.com` URL on `main`, as Showtime does (every image of the page is there since 2026-12-07). Backend
hosting guide linked from the page: `Phantasmon-Backend/Documentation/guides/self-hosting.md`.

## Decisions

| Point | Decision |
|---|---|
| Projects (2026-12-04) | **One project, « Phantasmon »**, on each site. Each version has two files: the **main file** is the bundle (Phantasmon Events with Phantasmon nested inside, jar-in-jar), because launchers only install and update the main file and the community uses Events; **Phantasmon alone** is the additional file. No separate « Phantasmon Events » project. Showtime keeps its own project, declared as a dependency. |
| Sounds `pc_login.ogg`, `pc_logout.ogg`, `pressing_a.ogg` | Checked by the author: fine to publish (2026-11-18). |
| Default backend address | **None** (2026-11-25): the player enters their community's on the Settings page; the mod connects nowhere and does nothing until then (2026-12-03). On the Cobblemon Academy server only, the mod offers the author's backend and uses it if the player clicks Join (2026-12-10, D-44). |
| Age | No age statement on the page, as Simple Voice Chat (2026-11-25). |
| Author | MystAria on both sites; GitHub links stay on the source account (2026-11-25). |
| Community named on the page | Made for a community on the Cobblemon Academy server, usable by any community that hosts its backend; « not affiliated with Cobblemon Academy » (2026-12-04). |
| Icon | Made by hand by MystAria. |
| Version (2026-12-06) | **0.2.0** for the first public release: `version` in `gradle.properties`, the same as the backend's `phantasmon.version.current`. |
| Channel | **Beta**. |
| Order | Cobblemon Battle Showtime first (1.8.0 or later, as `fabric.mod.json` requires; in its current version), then Phantasmon. |
| Events content (2026-11-18) | League logo, Unown glyphs, type symbols, `ai/smogon_sets.json`, `ai/reborn_moves.json`: checked by the author, fine to publish. Pokémon Reborn credited in the description, Events' `NOTICE` and `fabric.mod.json`; its texts and graphics stay out of the jar. The betrayal game ships, presented as in development. |
| « Phantasmon Additional Resources » pack (lobby music and Mega models, one pack since 2026-12-13) | Never on Modrinth / CurseForge (Mega Showdown models, CC BY-NC-SA, D-42): shared only on the community cloud and download page. The page says the new Megas keep their normal model without it. |

## Fields to fill in

| Field | Value |
|---|---|
| Name | Phantasmon |
| Slug / URL | `phantasmon` (check it is free on both sites) |
| Summary (Modrinth, 256 characters max) | A second, fully custom Pokémon team on any Cobblemon server, nothing to install on it: Ghost Pokémon to trade, battle and replay, hubs across servers, and an Events extension for NPCs, tournaments and a League. Needs a Phantasmon backend. |
| Summary (CurseForge) | Same text |
| Project type | Mod |
| Loader | Fabric |
| Minecraft version | 1.21.1 |
| Environment (Modrinth) | Client: required. Server: unsupported (not needed) |
| Categories (Modrinth) | Social, Game Mechanics, Utility; Cobblemon add-on if offered |
| Categories (CurseForge) | Addons, Multiplayer, Miscellaneous; Fabric |
| License | Apache-2.0 |
| Source | https://github.com/TrAdrienGit/Phantasmon-Client |
| Issues | https://github.com/TrAdrienGit/Phantasmon-Client/issues |
| Other links | Events: https://github.com/TrAdrienGit/Phantasmon-Events ; Backend: https://github.com/TrAdrienGit/Phantasmon-Backend |
| Discord | Only if it is public (Modrinth: links must lead to public resources). |
| Icon | `src/assets/logo/Phantasmon_Icon.png` (1024 × 1024) |

## Modrinth rules: what to tick and check

Checked against Modrinth's Content Rules (version of 2026-08-13), as for Showtime.

| Rule | What it means for Phantasmon |
|---|---|
| 1.11 Data sent to a remote server must be clearly disclosed | **The main point.** The description's "Network and privacy" says what goes to the backend, Events included (mirror hubs' blocks, with the opt-out), and to Mojang, that there is no default backend, and that the author's is offered, never set without consent, on the Cobblemon Academy server (D-44). Tick the **external system interaction** disclosure. Keep that section true if the network behaviour changes. |
| Usefulness / public resources | The mod needs a backend: the page says so at the top, explains who it is for, and links the self-hosting guide and the sources. |
| 1.3 / 1.9 / 4 Trademarks, endorsement, copyright | No game assets; Pokémon Reborn, Smogon and Showdown credited; the Minecraft notice and the "not affiliated" notice end the description, with the contact. |
| 2.1 / 2.2 Clear description, English | Done; which file to pick, what it adds, how to use it, dependencies, network. |
| 3 Cheats | None: Ghosts and their battles never touch the Minecraft server's game. The hubs' client blocks are disclosed in "Known limits" (LIM-14, accepted 2026-10-08). |
| 5.1 / 5.9 Metadata and disclosures | Environment: client required, server unsupported. License Apache-2.0. |
| 5.6 Dependencies on each version | Table below. |
| Nested jars | The main file nests Phantasmon (our own mod, same license): allowed. |
| **6.1 AI disclosure** | **Tick "Contains AI-generated content"** (2026-11-25). The description says so ("How it was made"). |
| **6.2.1 No AI images** | Icon, gallery and description images: in-game captures or hand-made only. |
| **6.2.2 Not primarily AI output** | A reviewer may refuse it; the risk is accepted (2026-11-25). |

## Dependencies to declare

| Mod | Type |
|---|---|
| Fabric API | Required |
| Cobblemon (1.8.1+) | Required |
| Cobblemon Battle Showtime (1.8.0+) | Required |
| Simple Voice Chat | Optional |
| Mod Menu | Optional |
| Cobblemon Battle Extras | Optional (compatible) |

No resource pack is required.

## The files

Build with JDK 25, in this order:

1. Showtime, then Phantasmon: `./gradlew build publishToMavenLocal` in each (or `scripts/deploy-to-prod-server.sh
   --events`, which builds all three).
2. In `Phantasmon-Events`: set `phantasmon_version` in `gradle.properties` to the Phantasmon version just built, then
   `./gradlew build bundleJar --refresh-dependencies`.

| File | Where | Upload as |
|---|---|---|
| `phantasmon-<P>+events-<E>.jar` | `Phantasmon-Events/build/bundle/` | **Main file** |
| `phantasmon-client-<P>.jar` (not `-sources`) | `Phantasmon-Client/build/libs/` | Additional file, renamed `phantasmon-<P>.jar` |

- Version number: Phantasmon's (`<P>`), the same as the backend's `phantasmon.version.current`. Version name:
  `Phantasmon <P> (Events <E>)`. Channel: Beta. Game version 1.21.1, loader Fabric.
- Modrinth: one version, the bundle as primary file, Phantasmon alone as an additional file.
- CurseForge: upload the bundle as the file, then add Phantasmon alone as an additional file of it.
- The first lines of each version's changelog say which file is which (see below).

### Changelog 0.3.1

Released 2026-12-14 (Events 0.3.1, Showtime 1.8.0, backend unchanged at 0.3.0): Cobblemon 1.8.4 support (Cobblemon
Academy 1.1.1). Built as 0.3.0 was. Events 0.3.1 has no change of its own: its version rises so that its new version
notice (D-46) sees the new bundle. The full notes and the CurseForge texts are on the two GitHub releases.

- Phantasmon: going back from the Phantasmon PC to Cobblemon's PC no longer crashes on Cobblemon 1.8.4 (`PCGUI`'s
  constructor changed).
- « Phantasmon Additional Resources » 1.0.2 (download page only): Greninja's poser and animations from Cobblemon 1.8.4,
  over those of CCC 2.2 (LIM-16). For Cobblemon 1.8.4 only.

### Changelog 0.3.0

Released 2026-12-14 at exactly 0.3.0 (Events 0.3.0, Showtime 1.8.0): built with `./gradlew check publishToMavenLocal
uploadToCloud` (Events: `check bundleJar uploadToCloud`), which skip the local version bump.

```
Phantasmon 0.3.0: account deletion and privacy, new version notices, a clean stop when the backend session ends, and a reworked menu.

**Requires:** Minecraft 1.21.1, Fabric Loader 0.18.1+, Fabric API, Cobblemon 1.8.1, Cobblemon Battle Showtime 1.8.0+, and a Phantasmon backend (v0.3.0).

**What's new**
- Settings: log out and clear the backend address, or also delete your account and all your data for good; a Privacy tab says what the backend knows about you (see `PRIVACY.md`)
- A chat notice, once per game launch, when a newer Phantasmon is out, with the CurseForge link (can be turned off in Settings)
- On Cobblemon Academy, players without a backend address are offered the community's in one click
- When the backend session ends (address cleared or changed, account deleted, session expired, or 30 s without connection), every Phantasmon feature stops at once, and comes back on reconnection
- Messages that send you to the Phantasmon menu name the key you bound to it
- The menu has an emblem, a title and an icon on every tab; the Music page is grouped by game under foldable headers
- One resource pack, "Phantasmon Additional Resources" (lobby music and Mega models), replaces the two former ones
- Battles: Zoroark's Illusion disguises show on the field; one-off animations no longer loop; a battle seen from afar keeps its field on the send-out spots
- Lobby formats follow Showdown: 52 formats, Champions Doubles is now Champions Doubles OU
- Replays: Cobblemon's back button is hidden during playback (it left the ambiance in the world); close with the replay's own ✕

**Files**
- `phantasmon-0.3.0.jar`: Phantasmon alone. If you also want Phantasmon Events, take the bundle from the Phantasmon Events release instead, and never install both.
```

### Changelog 0.2.0 (first public release)

```
First public release.

Main file: Phantasmon with the Events extension. Phantasmon alone: see the additional files.

Phantasmon
- Ghost Pokémon: a second team of fully custom Pokémon, kept outside the Minecraft world
- PC with 16 boxes, full Pokémon cards, drag and drop, Showdown import
- Editor for every detail, checked for legality; Pokémon terastallized from the start
- Send your Ghosts out with Cobblemon's animations; every Phantasmon player sees them
- Live trades through Cobblemon's interaction wheel
- Ghost battles in Cobblemon's engine: lobby, Showdown and Champions formats, singles and doubles,
  random battles, hidden lead, turn timer, staged by Cobblemon Battle Showtime
- The Megas of Legends Z-A and Champions in Ghost battles
- Spectators, and replays of every battle (Phantasmon menu): favourites, sharing, playback in game
- Hubs: meet, trade and battle with players of other servers; voice with Simple Voice Chat
- Rewards: auras, looks, reserved intros and ambiances
- One menu (H); no default backend: enter your community's address in Settings (offered in one click on Cobblemon Academy)
- French and English

Events extension
- Trainer NPCs with an expert AI and a Reborn AI, grouped by event
- League intros: gym leaders, Elite Four, Champion
- League Reborn: Pokémon Reborn's field effects, with an ambiance, a stadium and transitions per field
- Tournaments: Swiss or double elimination, planned steps, live bracket in game and on a web page
- Mirror hubs, with a player opt-out
```

## GitHub releases

Decided 2026-12-06: each repository releases what it builds; the bundle goes with Events, whose build makes it.

| Repository | Tag | Files |
|---|---|---|
| Phantasmon-Backend | `v<P>` | The backend jar (unchanged). |
| Phantasmon-Client | `v<P>` | Phantasmon alone: `phantasmon-client-<P>.jar`, renamed `phantasmon-<P>.jar`. |
| Phantasmon-Events | `v<E>` | The bundle `phantasmon-<P>+events-<E>.jar` (main file), Events alone `phantasmon-events-<E>.jar`, and the server module `phantasmon-events-backend-<version>.jar` (`backend/build/libs/`), which a host puts in the backend's `addons/`. |

The Events release notes say which Phantasmon version the bundle holds, that Events alone needs Phantasmon `<P>`
installed beside it, and that the bundle and Phantasmon alone must never be installed together.

### The CurseForge text in the release notes

The notes of the Events and Client releases end with the text to paste on CurseForge (2026-12-10), folded, in a block with
a copy button. On the **Phantasmon-Events** release, the one of the main file (the bundle):

````markdown
<details>
<summary>CurseForge file description (copy and paste)</summary>

```markdown
**Phantasmon <P> with the Events extension <E>**: <one sentence on this version>.

This is the main file: install this one jar. Phantasmon alone is in the additional files. Never install both.

**What's new in Phantasmon**
- <change, as a player sees it>

**What's new in Events**
- <change, as a player sees it>

**Requires:** Minecraft 1.21.1, Fabric, Fabric API, Cobblemon 1.8.1+, Cobblemon Battle Showtime <minimum>+, and the address of a Phantasmon backend.
```

</details>
````

On the **Phantasmon-Client** release, the one of the additional file (Phantasmon alone):

````markdown
<details>
<summary>CurseForge additional file description (copy and paste)</summary>

```markdown
**Phantasmon <P> alone**, without the Events extension. Never install it together with the main file, which already contains it.

**What's new**
- <change, as a player sees it>

**Requires:** Minecraft 1.21.1, Fabric, Fabric API, Cobblemon 1.8.1+, Cobblemon Battle Showtime <minimum>+, and the address of a Phantasmon backend.
```

</details>
````

The block is the whole changelog of the CurseForge file, in English, and stands on its own: what is new since the last
version **published on CurseForge**, seen by a player, then what it requires. Nothing that only makes sense on GitHub
(backend jar, commits, relative links), and no code block inside it.

1. Create each release as a **draft** (`gh release create v<version> --draft --target <commit> --title … --notes-file …
   <files>`): its page already holds the files and the text, but only the repositories' owner sees it, and the update
   check ignores it.
2. MystAria uploads the files on CurseForge, picks Markdown for the changelog and pastes each
   block (copy button at its top right).
3. Once CurseForge has accepted the files, publish the drafts: `gh release edit v<version> --draft=false --latest`.
   Players are told of the new version from then on.

## Gallery to prepare

In-game captures only, 1920×1080 if you can, HUD hidden (F1) where it helps:

1. The PC with a full team and a Pokémon card.
2. The editor with its live preview.
3. A Ghost following its player.
4. The battle lobby (formats, red circles), then a moment of the battle.
5. A replay playing, with its turn bar.
6. A hub with players from two servers.
7. An event NPC's intro, or the Champion's intro.
8. A League Reborn field and its stadium.
9. A tournament's web page with a bracket.

## Before you publish

- [x] **The backend of the published version is on `main`** (the hosting guide links `main`): `migration-oracle`
      merged into `main` on 2026-12-04. Keep it so: merge the backend's work into `main` before each release.
- [ ] Showtime 1.8.0 or later is published, in its current version (Phantasmon 0.3.0 asks `>=1.8.0`).
- [x] Phantasmon Events' `fabric.mod.json` accepts Phantasmon 0.3.0 (`>=0.3.0 <0.4.0`, 2026-12-14; BUG-12's trap).
- [ ] Both files built as above, then checked in a **clean instance**: Fabric API + Cobblemon + Showtime + the
      **bundle only**, no resource pack. It launches (Mod Menu lists Phantasmon and Phantasmon Events), connects nowhere
      (H shows only Settings); with a test backend it logs in, opens the PC, sends a Ghost out, runs a battle against a
      second account, and the Tournaments page opens. Then the same with **Phantasmon alone**.
- [ ] Follow `self-hosting.md` once on a blank machine (or a VM), module included, to check that a stranger can do it.
- [x] GitHub releases (0.2.0, 2026-12-07; 0.3.0 and 0.3.1, 2026-12-14), as in « GitHub releases » above: `v<P>` on Phantasmon-Client (Phantasmon alone), `v<E>` on
      Phantasmon-Events (bundle, Events alone, server module), `v<P>` on Phantasmon-Backend (backend jar).
- [-] Modrinth: dropped on 2026-12-14 (CurseForge only).
- [x] CurseForge: create the project, upload the bundle, then Phantasmon alone as its additional file. Reviewed before
      going public. Published: <https://www.curseforge.com/minecraft/mc-mods/phantasmon>.
- [ ] Every later version: GitHub releases as drafts (Client and Events, tag `v` + version) with the CurseForge text,
      published once CurseForge has accepted the files: the update check reads them (D-46).
