# Déployer pour les tests

> Ce guide décrit l'environnement de test (mis à jour le 2026-12-14 : instances dev et prod).

## 1. Script de déploiement

`scripts/deploy-to-prod-server.sh` (Bash, Git Bash sous Windows) :

1. compile Showtime et Phantasmon, et avec `--events` Events et son bundle (`./gradlew build bundleJar`) ;
2. copie les jars dans chaque instance Prism Launcher `%USERPROFILE%/Minecraft/Phantasmon Dev*` dont le dossier
   `minecraft/mods/` contient déjà Phantasmon, seul ou en bundle (« Phantasmon Dev - MystAria_ » et une
   seconde instance dev, un compte de test chacune, lançables en même temps), après y avoir supprimé tous nos
   anciens jars (Phantasmon seul, Events seul, bundle, Showtime). Prism Launcher est portable dans
   `%USERPROFILE%/PrismLauncher` (hors AppData), son dossier d'instances réglé sur `%USERPROFILE%/Minecraft` ;
3. avec `--events` (depuis le 2026-12-05), les instances reçoivent Showtime et le **bundle**
   `phantasmon-<P>+events-<E>.jar`, le fichier principal publié (Events avec Phantasmon imbriqué) : on teste ce que
   les joueurs installent. Sans `--events`, elles reçoivent Showtime et Phantasmon seul. Events (D-41) demande aussi
   son module dans le backend (`deploy-ubuntu.sh`, sans `--no-events`).

```bash
./scripts/deploy-to-prod-server.sh
```

Depuis le 2026-12-14, une instance **prod** (« Phantasmon Prod - MystAria_ ») joue les versions publiées : le script
n'y touche jamais. Elle vise le backend de la prod (`phantasmon.duckdns.org`), les instances dev celui du dev. À chaque
release, ses jars sont remplacés à la main par ceux de la release (le bundle et Showtime), une fois la release faite.

Le 2026-11-10 au soir, Events est réinstallé dans les deux instances (`--events`) pour tester son onglet du
gestionnaire des hubs. Plus tôt le même jour, les tests se faisaient **sans Events** : Phantasmon seul, sur notre serveur Minecraft, avec
le backend lancé par `deploy-ubuntu.sh --no-events`. Les instances « Phantasmon Test » ne servent plus.

Les jeux déjà lancés doivent être redémarrés. **Ce script n'est pas versionné** (il est dans `.gitignore`, car il
contient des chemins propres à la machine de développement) : il n'existe que sur la machine de développement.

## 2. Environnement de test à deux comptes

| Machine | Compte | Instance | Rôle |
|---|---|---|---|
| Développement (`192.0.2.10` sur Tailscale) | `MystAria_` | Phantasmon Dev - MystAria_ (Prism Launcher) | Premier client |
| Développement | second compte de test | seconde instance `Phantasmon Dev - …` (Prism Launcher) | Second client, lancé en même temps |
| Développement | `MystAria_` | Phantasmon Prod - MystAria_ (Prism Launcher) | Versions publiées, backend de la prod, aucun serveur au lancement |
| Serveur Ubuntu (`192.0.2.20`) | — | — | Backend + PostgreSQL (`guides/deploying-ubuntu.md` du dépôt Backend), et notre serveur Minecraft Cobblemon Academy (port 25565) où jouent les deux clients |

Les deux clients dev doivent viser **le même backend** (celui du serveur de dev) : `backend_url` de
`config/phantasmon.json` dans chaque instance, modifiable dans les Réglages du menu H (ou Mod Menu → Configurer),
pris en compte dès l'enregistrement.

### Rejoindre la même partie

Les tests se font sur **notre serveur Minecraft dédié** (server-linux, Cobblemon Academy, `192.0.2.20:25565`,
Tailscale seulement ; allumé et éteint depuis la supervision) avec les deux comptes (2026-11-03). Tout le monde
y tape la même adresse, donc a la même empreinte de serveur : plus de LAN ni d'empreinte forcée (la commande de test
`/phantasmon admin debug fingerprint` a été retirée le 2026-11-03).

## 3. Avant une publication

- URL du backend configurable (aujourd'hui en dur).
- Lien de mise à jour (`AuthService`) : aujourd'hui les versions GitHub du projet, à remplacer par la page
  Modrinth ou CurseForge.
- Traiter les points de priorité haute de [`project/known-issues.md`](../project/known-issues.md).
- Aligner `version` (`gradle.properties`) et `phantasmon.version.current` / `min-supported` du backend.
