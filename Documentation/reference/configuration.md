# Configuration du client

> Vérifié le 2026-10-03. Le mod n'a **pas encore d'écran ni de fichier de paramètres** pour le joueur : les
> réglages ci-dessous sont dans le code ou les fichiers de build.

## 0. Fichier de configuration du joueur

`config/phantasmon.json` dans le dossier de l'instance Minecraft, créé au premier lancement :

```json
{
  "backend_url": ""
}
```

| Clé | Valeur par défaut | Règles |
|---|---|---|
| `backend_url` | vide : **aucune adresse par défaut** depuis le 2026-11-25 (avant : `https://server-linux.example.ts.net`, notre backend). Le joueur saisit l'adresse de sa communauté dans le menu H, page Réglages ; les instances déjà installées gardent la leur. | `http://` ou `https://` + hôte + port éventuel, sans chemin ni paramètres (une barre finale est tolérée). `https` donne un WebSocket `wss`. Enregistrée depuis la page Réglages (menu H), l'adresse sert tout de suite : déconnexion de l'ancien backend et connexion au nouveau, sans redémarrer (2026-11-25). Modifié à la main, le fichier n'est relu qu'au lancement du jeu. Valeur vide, absente ou invalide, ou fichier illisible : aucun backend, le mod ne se connecte nulle part (ligne dans le log, `BackendUrlFile`). |
| `community_offer_answered` | absente | `true` quand le joueur a répondu, oui ou non, à la question posée sur le serveur Cobblemon Academy (D-44, `network/CommunityBackend`). La retirer, avec `backend_url` vide, fait reposer la question. |
| `check_updates` | absente (oui) | `false` quand le joueur a coupé l'annonce des nouvelles versions dans Paramètres (D-46). |

## 1. Constantes du code

| Réglage | Valeur | Où |
|---|---|---|
| Version Cobblemon enregistrée sur les Pokémon créés | celle du Cobblemon installé (`1.8.1` si illisible) | `pokemon/CobblemonDataVersion` |
| Lien de mise à jour (nouvelle version, version refusée) | `https://www.curseforge.com/minecraft/mc-mods/phantasmon` | `version/UpdateCheck` |
| Dernière version connue | dernière release GitHub de `Phantasmon-Client`, et des add-ons inscrits par `PhantasmonApi.registerUpdateCheck` | `version/UpdateCheck` |
| Position + heartbeat WebSocket | toutes les 1 s | `ghost/GhostSession` |
| Vérification du renouvellement du JWT | toutes les 60 s, marge de 30 s avant expiration | `auth/SessionRefreshScheduler`, `auth/AuthSession` |
| Ping de santé (si activé) | toutes les 30 s, délai de 2 s | `network/BackendHealthPinger` |
| Échelle des menus | 80 % de la fenêtre | `gui/PhantasmonCanvasScreen.MENU_SCALE` |
| Suivi et balade des Ghost | voir [`architecture/ghost-entities.md`](../architecture/ghost-entities.md) | `ghost/GhostEntityManager` |

Changer l'URL du backend impose de recompiler et de redéployer le mod sur toutes les machines de test.

## 2. Fichiers créés sur la machine du joueur

| Fichier | Contenu | Quand |
|---|---|---|
| `config/phantasmon-ui.json` | Thème des menus choisi (`v1` ou `cobblemon`) | Page Réglages du menu H |
| `config/phantasmon-pc-boxes.json` | Type et noms des boîtes du PC (boîtes d'équipes, format de chaque rangée) ; rien côté backend | Menus du PC |
| `config/phantasmon-hub-schematics/` | Constructions des hubs téléchargées, une fois chacune, nommées par leur SHA-256 | Quand un hub construit apparaît autour d'un Anchor |
| `phantasmon/replays/` | Replays reçus ; `pending/` garde un combat non envoyé, retenté à la connexion pendant 7 jours | À la fin d'un combat Ghost, à l'ouverture d'un replay |
| `phantasmon/previews/<type>/` | Aperçus des choix du lobby de combat | `/phantasmon preview` |
| `phantasmon/badges-mock.json` | Badges de ligue de test, en attendant l'API de Leagueway | Écrit à la main |
| `options.txt` (Minecraft) | Touches choisies (`key.phantasmon.*`) | Géré par Minecraft |
| `logs/latest.log` (Minecraft) | Journaux du mod (logger `phantasmon`, classes `GhostSession`, `PhantasmonWebSocketClient`…) | À chaque partie |

Le JWT n'est **jamais** écrit sur disque.

## 3. Build

| Fichier | Réglages |
|---|---|
| `gradle.properties` | `minecraft_version=1.21.1`, `loader_version=0.18.1`, `loom_version=1.18-SNAPSHOT`, `fabric_api_version=0.116.17+1.21.1`, `cobblemon_version=gBW3vLC7` (identifiant de version **Modrinth** du build Fabric 1.8.1 ; ne pas le remplacer par `1.8.1`, ambigu avec le build NeoForge), `showtime_version` (Cobblemon Battle Showtime, depuis le Maven local), `voicechat_api_version` (API de Simple Voice Chat, facultative), `version` (le dernier chiffre monte à chaque build local ; 0.2.0 à la première publication) |
| `build.gradle` | Loom (`splitEnvironmentSourceSets`, mappings officiels), dépôt Maven Modrinth, `kotlin-stdlib` en `compileOnly`, JUnit 5, `options.release = 21`, le jeu de sources `client` branché sur les tests |
| `src/main/resources/fabric.mod.json` | Identifiant `phantasmon`, `environment: client`, points d'entrée, dépendances (`fabricloader >= 0.18.1`, `minecraft ~1.21.1`, `java >= 21`, `fabric-api`, `cobblemon >= 1.8.1`, `cobblemon_battle_showtime >=1.7.39 <2.0.0`), licence `Apache-2.0`, liens `homepage`/`sources` vers le dépôt GitHub |
| `src/client/resources/phantasmon.client.mixins.json` | 25 Mixins client, `defaultRequire = 1` (ceux de la mise en scène sont dans Cobblemon Battle Showtime, D-37) |
| `.env` / `.env.template` | Non utilisés par le mod (reliquat aligné sur le backend : clés `BDD_*`) |

