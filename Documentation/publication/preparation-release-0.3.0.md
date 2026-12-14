# Préparation de la release Phantasmon 0.3.0 / Showtime 1.8.0

Plan décidé le 2026-12-13, à suivre point par point avant la release. Chaque point se fait seul, se teste, se valide
(en jeu quand il se voit), se commite, puis se coche ici. La release elle-même suit ensuite
[release-checklist.md](release-checklist.md).

Ce qui est parti depuis les releases du 2026-12-07 (Showtime 1.7.95, Phantasmon / Events / backend 0.2.0) : voir les
journaux git (`git log v1.7.95..` et `git log v0.2.0..` dans chaque dépôt).

## Ordre

| # | Point | Dépôt | État |
|---|---|---|---|
| 1 | BUG-14 : test des dates de tournoi instable | Events (backend) | fait (10 passages sur 10) |
| 2 | BUG-7 : test du lobby qui attend 20 formats | Backend (+ Events) | fait, validé le 2026-12-13 |
| 3 | BUG-15 : hub miroir pas réabonné après une coupure | Events | fait, validé le 2026-12-14 |
| 4 | « Aucune ambiance » coupe l'ambiance d'un combat vu de loin | Showtime | fait, validé le 2026-12-14 |
| 5 | Deux correctifs de performance | Showtime | fait, validé le 2026-12-14 |
| 6 | Copie des sauvegardes de la prod vers le dev | Backend (scripts) | fait le 2026-12-14 (copie nocturne à vérifier) |
| 7 | Feuille de route de Showtime à jour | Showtime | fait le 2026-12-14 (Modrinth abandonné) |
| 8 | Numéros de version et bornes de dépendance | tous | fait, validé le 2026-12-14 (1.8 et 0.3) |
| 9 | `/maj-documentation` sur chaque dépôt | tous | fait le 2026-12-14 (Showtime 9d4f852, Client 5c2d169, Backend 79d2045, Events 6fffa95, Site 5ed0b23) |
| 10 | Release (dev puis prod) | tous | fait le 2026-12-14 : dev et prod en 0.3.0, CurseForge accepté, releases GitHub Showtime `v1.8.0`, Client, Events et Backend `v0.3.0` publiées |

## 1. BUG-14 : test des dates de tournoi instable

- **Problème :** `TournamentDatesIntegrationTest.datesOutOfOrderAreRefused` calcule deux fois « dans 60 s » ; si la
  seconde change entre les deux, les dates diffèrent et le test échoue de temps en temps.
- **Correction :** calculer la date une seule fois dans le test et la réutiliser.
- **Fini quand :** le test passe dix fois de suite ; BUG-14 passe en « Résolu » dans `known-issues.md` (miroir Client /
  Backend).

## 2. BUG-7 : test du lobby qui attend 20 formats

- **Problème :** `LiveBattleWebSocketIntegrationTest.theLobbyOffersTheFormatsAndStartsFree` attend 20 formats, le
  backend en propose 50 (le catalogue de tous les formats Showdown compatibles). Au démarrage, un avertissement
  signale aussi un format proposé qui n'existe plus dans les données de Showdown.
- **Correction :** vérifier que les 50 formats sont bien voulus dans le lobby, aligner le test sur le catalogue (sans
  nombre écrit en dur si possible), et retirer ou renommer le format disparu.
- **Fini quand :** toute la suite de tests du backend passe ; plus d'avertissement au démarrage ; BUG-7 résolu.

## 3. BUG-15 : hub miroir pas réabonné après une coupure

- **Problème :** après une coupure de moins de 30 s, le backend oublie l'abonnement du joueur au hub miroir
  (`MirrorService.onDisconnect`), mais `MirrorGhosts` et `MirrorCopy` se croient encore abonnés : les changements de
  blocs n'arrivent plus jusqu'à la prochaine entrée dans le monde.
- **Correction :** se réabonner quand la connexion revient (`PhantasmonApi.isConnected`, passage de faux à vrai).
- **Fini quand :** test unitaire de la logique de réabonnement ; vérifié en jeu (couper le backend quelques secondes
  dans un hub miroir, un bloc posé ensuite arrive) ; BUG-15 résolu.

## 4. Showtime : « aucune ambiance » près d'un combat vu de loin

- **Problème :** choisir « aucune ambiance » dans le menu, près d'un combat vu de loin, arrête l'ambiance de ce combat.
- **Correction :** dans `BattleAmbiance.preview`, ne rien faire quand l'id est `none` et qu'une ambiance hors aperçu
  joue.
- **Fini quand :** vérifié en jeu près d'un combat Ghost ; retiré de `known-bugs.md` de Showtime.

## 5. Showtime : deux correctifs de performance

- **`TrainerEmotes.facingYaw`** parcourt toutes les entités, par dresseur et par image, quand l'adversaire n'est pas un
  joueur. Garder l'entité adverse par UUID, rafraîchie chaque seconde.
- **`PlayerAnimatorEmotes`** demande « shaders actifs ? » à Iris par réflexion pour chaque os plié. Lire l'état d'Iris
  une fois par image et le garder.
- **Fini quand :** les dresseurs se tournent toujours l'un vers l'autre (combat contre un PNJ et entre joueurs, avec et
  sans Iris) ; retirés de la section « Performance » de `known-bugs.md`.

## 6. Copie des sauvegardes de la prod vers le dev (TODO-16)

- **Décision du 2026-12-13 :** sens unique. Le `pg_dump` quotidien du VPS de prod (`/opt/phantasmon/backups`) est copié
  chaque nuit sur `server-linux` (le dev). Le dev, lui, n'est pas sauvegardé.
- **À faire :**
  - vérifier d'abord que le timer `phantasmon-backup` tourne bien sur le VPS (dumps présents et récents) ;
  - une tâche planifiée sur `server-linux` qui tire les dumps du VPS par SSH (le dev va chercher, la prod n'a aucun
    accès au dev), avec la même rotation que sur le VPS (14 jours + hebdomadaires 92 jours) ;
  - un essai de restauration d'un dump copié dans un conteneur jetable (`test-restore`).
- **Fini quand :** une copie est arrivée seule pendant la nuit et se restaure ; `deploying-vps.md` §10 et TODO-16
  (miroir) à jour.

## 7. Feuille de route de Showtime

- `roadmap.md` dit encore que les étapes 6 (combats vus de loin, spectateurs) et 7 (doubles) de l'animation restent à
  faire, et que la publication sur Modrinth / CurseForge est à venir : les passer dans `features.md` (déjà publiées et
  validées), garder les attaques redessinées (151 / 884) et l'aperçu des attaques.

## 8. Numéros de version et bornes

- **Showtime : 1.8.0** (caméra V3 « Animation »). `version` de `gradle.properties` = numéro sur Modrinth.
- **Phantasmon, Events, backend : 0.3.0** (version unique, TODO-4). L'API de Phantasmon gagne un ajout compatible
  (`MenuPageEntry.icon`).
- **Bornes à changer :**
  - Events `fabric.mod.json` : `"phantasmon": ">=0.2.27 <0.3.0"` refuserait Phantasmon 0.3.0 (piège du BUG-12) →
    `>=0.3.0 <0.4.0` ;
  - vérifier `"cobblemon_battle_showtime"` dans Phantasmon et Events (`<2.0.0` : 1.8.0 passe) et monter le minimum
    si Phantasmon utilise du nouveau de Showtime ;
  - backend `phantasmon.version.current=0.3.0` ; `min-supported` reste à 0.1.0 tant que le protocole ne change pas.
- **Fini quand :** les trois mods se chargent ensemble dans une instance de test ; l'annonce de nouvelle version
  apparaît bien sur un client 0.2.x.

## 9. `/maj-documentation`

- Sur Showtime, Phantasmon (Client et Backend, miroirs vérifiés par `diff`), Events et le site, un dépôt à la fois,
  après les points 1 à 8.

## 10. Release

- Sur son ordre seulement, avec [release-checklist.md](release-checklist.md) : dev (`server-linux`) puis prod (VPS).
