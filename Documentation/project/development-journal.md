# Journal de développement du client

> **Document historique.** Récit chronologique de chaque passe de développement du client, du premier ping au
> combat Ghost (2026-09-25 → 2026-10-03), avec les bugs rencontrés, leurs causes et les retours de test en jeu.
> Les numéros de section (§4.1 à §4.45) sont **conservés** car cités dans le code, la mémoire de projet et les
> anciens messages.
>
> Ce journal n'est **pas** la référence de l'état actuel : un comportement décrit dans une section peut avoir été
> modifié par une section suivante, et les mentions « non testé » datent de leur rédaction (la plupart ont été
> validées depuis, voir [`status.md`](status.md)). Pour l'état actuel : [`../architecture/`](../architecture/),
> [`../reference/`](../reference/), [`../guides/`](../guides/).
>
> À compléter : chaque passe de développement notable ajoute une section `### 4.N Titre (AAAA-MM-JJ)` à la fin.
>
> Les entrées citent les **anciens noms de fichiers** de la documentation, réorganisée le 2026-10-03 :
>
> | Ancien nom | Nouveau document |
> |---|---|
> | `PHANTASMON_CLIENT_BUILDING.md` (§1-3, §5) | `guides/building.md`, `guides/installing.md`, `guides/troubleshooting.md` ; §4 → ce journal |
> | `PHANTASMON_API_REFERENCE.md` (backend) | `reference/rest-api.md`, `reference/websocket-protocol.md` (backend) |
> | `PHANTASMON_DB_SCHEMA.md` | `reference/database-schema.md` (backend uniquement) |
> | `PHANTASMON_BACKEND_RUNNING.md` (backend) | `guides/running.md` (backend) |
> | `SERVER_AGENT_BRIEFING.md` (backend) | `agents/server-machine-briefing.md` (backend) |
> | `CONTEXT_CURSOR_CLIENT.md` / `CONTEXT_CURSOR_BACKEND.md` | `agents/client-agent-context.md` / `agents/backend-agent-context.md` |
> | `CAD_Ghost_Pokemon_Partie_N*.md`, `CAD_Phantasmon_Partie_4*.md` | `specifications/cad-N-*.md` |
> | `Documentation/ecran_echange/` | `design/trade-screen/` |
> | `Documentation/prototype_pc.html` | `design/pc-prototype/prototype_pc.html` |

## Index

| Section | Date | Sujet |
|---|---|---|
| §4.1 | 2026-09-25 | Heartbeat backend (Phase 0 groundwork) |
| §4.2 | 2026-09-26 | Connexion (Phase 5) — automatique depuis le polissage du 2026-09-26 |
| §4.3 | 2026-09-26 | Pokémon — création (import Showdown), PC, édition (Phase 6) |
| §4.4 | 2026-09-26 | Ghost Entity — rendu, envoi/rappel (Phase 7) |
| §4.5 | 2026-09-26 | Trade — proposer/accepter/annuler (Phase 8) |
| §4.6 | 2026-09-27 | HUD graphique — écran PC |
| §4.7 | 2026-09-27 | HUD graphique — éditeur complet + import |
| §4.8 | 2026-09-27 | Vraies textures pour le menu PC |
| §4.9 | 2026-09-27 | Refonte du layout — panneau unique + boîte carrée + sous-boîtes |
| §4.10 | 2026-09-27 | Deuxième round de rectifications détaillées |
| §4.11 | 2026-09-27 | Troisième round de rectifications détaillées |
| §4.12 | 2026-09-27 | Quatrième round + fond teinté par type + transparence du panneau racine |
| §4.13 | 2026-09-27 | Retrait du dégradé, panneau racine uni, recentrage des modèles 3D |
| §4.14 | 2026-09-27 | Modèles 3D agrandis ×3, refonte visuelle de l'éditeur |
| §4.15 | 2026-09-27 | Correctifs suite au premier test avec captures |
| §4.16 | 2026-09-27 | Vraie cause du décentrage 3D trouvée, chevauchement IVs corrigé |
| §4.17 | 2026-09-27 | Deux bugs persistants, corrigés différemment |
| §4.18 | 2026-09-27 | Diagnostic précis grâce aux captures du jeu |
| §4.19 | 2026-09-27 | Menu déroulant confirmé résolu ; vraie direction du ratio d'ancrage trouvée |
| §4.20 | 2026-09-27 | Boîte équipe redimensionnée, panneau racine compacté, nouvel ajustement 3D |
| §4.21 | 2026-09-27 | Commande de debug temporaire pour le ratio d'ancrage 3D |
| §4.22 | 2026-09-27 | Ratio final trouvé, commande retirée, finitions du panneau de présentation |
| §4.23 | 2026-09-27 | Badges à droite, ratio 3D indépendant pour l'écran, icône d'objet réelle |
| §4.24 | 2026-09-27 | Talent/Objet/Capacités : sélecteurs au lieu de texte libre |
| §4.25 | 2026-09-29 | Filtrage des objets « stratégiques » et noms localisés |
| §4.26 | 2026-09-29 | Correctifs suite au test en jeu : plus aucun objet trouvé, talents non traduits |
| §4.27 | 2026-09-29 | Couverture de la liste d'objets + traduction des talents oubliée dans le panneau de détail |
| §4.28 | 2026-09-29 | Recherche Objet/Capacité moins stricte : mots-clés dans n'importe quel ordre |
| §4.29 | 2026-09-29 | Nature/nom/objet non traduits dans le panneau de détail ; confirmation objets manquants |
| §4.30 | 2026-09-29 | Premier test multijoueur réel : URL du backend pointée sur la machine dev |
| §4.31 | 2026-09-29 | Bug réel trouvé au 1er test : le sendout ne se propage pas à l'autre joueur |
| §4.32 | 2026-09-29 | Raccourcis clavier PC/sendout, et sendout simplifié |
| §4.33 | 2026-10-02 | Écran d'échange en direct |
| §4.34 | 2026-10-02 | Écran d'échange — retours du premier test à deux comptes |
| §4.35 | 2026-10-02 | PC refait avec la DA de l'écran d'échange |
| §4.36 | 2026-10-02 | Finitions PC + éditeur refait dans la même DA |
| §4.37 | 2026-10-03 | Bouton ✕ du PC, modèles 3D des formes |
| §4.38 | 2026-10-03 | Phase 9 — prototype du moteur de combat local |
| §4.39 | 2026-10-03 | Phase 9 — combat à deux joueurs |
| §4.40 | 2026-10-03 | Phase 9 — animations d'attaque identiques à Cobblemon |
| §4.41 | 2026-10-03 | Ghost : suivi fluide du propriétaire |
| §4.42 | 2026-10-03 | Ghost : roaming, caméra sans effet, animations de sortie/rappel, formes et shiny |
| §4.43 | 2026-10-03 | Éditeur : champ sexe |
| §4.44 | 2026-10-03 | Le sexe change le modèle 3D |
| §4.45 | 2026-10-03 | « Échange Ghost » et « Combat Ghost » dans la roue Cobblemon |
| §4.46 | 2026-10-03 | Corrections BUG-1 à BUG-5 (`fabric.mod.json`, indicateur `[Ghost]`, TTL, échange et PC plein) |
| §4.47 | 2026-10-03 | TODO-1 : URL du backend configurable (`config/phantasmon.json`) |
| §4.48 | 2026-10-03 | TODO-4 : version unique 0.1.0 |
| §4.49 | 2026-10-03 | TODO-5 : sauvegardes PostgreSQL (native ou Docker) et test de restauration |
| §4.50 | 2026-10-03 | TODO-6 : PostgreSQL natif limité à localhost |
| §4.51 | 2026-10-03 | TODO-8 : commentaires de code vers les nouveaux noms de documentation |
| §4.52 | 2026-10-03 | TODO-9 : javadocs obsolètes corrigées |
| §4.53 | 2026-10-03 | TODO-10 : textures inutilisées du PC supprimées |
| §4.54 | 2026-10-03 | TODO-11 : export Showdown vers le presse-papiers |
| §4.55 | 2026-10-04 | TODO-12 : formes spéciales en combat |
| §4.56 | 2026-10-04 | TODO-14 : Ghost rappelés et bloqués pendant un combat |
| §4.57 | 2026-10-04 | TODO-13 : nom des Ghost toujours affiché (pas de « ??? ») |
| §4.58 | 2026-10-04 | TODO-15 : audit de sécurité |
| §4.59 | 2026-10-04 | Corrections de sécurité SEC-1 à SEC-5, SEC-7 à SEC-9 |
| §4.60 | 2026-10-04 | Analyse des logs : coupure en combat, reconnexion, présence jamais rejointe |
| §4.61 | 2026-10-04 | Dette technique : DEBT-2, DEBT-4, DEBT-5 |
| §4.62 | 2026-10-04 | DEBT-1 : clés de `data` en snake_case (migration V9) |
| §4.63 | 2026-10-04 | Puissance Cachée (type Eau partout) et combat hébergé par un client pur |
| §4.64 | 2026-10-04 | Match nul si le backend est perdu en combat (CAD Partie 1 §44) |
| §4.65 | 2026-10-04 | Ghost contre Pokémon normal : combat avec une copie de l'équipe Cobblemon |

---

## Entrées

### 4.1 Heartbeat backend (Phase 0 groundwork)

**Désactivé par défaut** (2026-09-26, pour ne pas spammer le chat par défaut). Taper
`/phantasmon toggle-ping` pour l'activer/désactiver pour la session de jeu en cours (pas persisté). Une
fois activé, le mod envoie un appel `GET /health` au backend **toutes les 30 secondes** et affiche le
résultat dans le chat du joueur (préfixe `[Phantasmon]`). Le ping s'arrête aussi automatiquement à la
déconnexion.

Pour le voir fonctionner :

1. Démarrer le backend en local sur le port 8080 (voir `PHANTASMON_BACKEND_RUNNING.md` dans le repo
   backend).
2. Lancer Minecraft avec le mod installé et rejoindre un monde (solo ou serveur).
3. Taper `/phantasmon toggle-ping` → message de confirmation d'activation.
4. Observer le chat : un message `[Phantasmon] Backend 200 {"status":"UP",...}` doit apparaître toutes
   les 30 secondes. Si le backend n'est pas joignable, le message affiche `Backend injoignable (...)` à
   la place — c'est le comportement attendu, pas un bug.

### 4.2 Connexion (Phase 5) — automatique depuis le polissage du 2026-09-26

**Depuis le polissage post-Phase 8** : plus besoin de taper `/phantasmon login` manuellement dans le cas
courant. À chaque entrée dans un monde/serveur, le mod fait un **unique** `GET /health` ; si la réponse
est `{"status":"UP","database":"UP"}`, il lance automatiquement le même flux que `/phantasmon login`
(silencieusement si le backend est down/injoignable — pas de message parasite si le joueur n'a juste pas
de backend à portée, ex. singleplayer classique). La commande manuelle reste disponible (utile si le
backend était down à l'entrée dans le monde, pour relancer sans quitter/rejoindre).

Taper `/phantasmon login` dans le chat une fois connecté à un monde (ou laisser l'auto-login agir). Le mod, dans l'ordre :

1. Appelle `GET /version` (avant toute authentification, CAD Partie 3 §E).
2. Si la version du mod est sous `min_supported_version` : affiche un message d'incompatibilité et
   s'arrête là (pas de tentative d'auth).
3. Si compatible mais sous `current_version` : affiche un avertissement non bloquant et continue.
4. Effectue le flux Mojang `joinServer` (nécessite un **vrai compte Microsoft/Mojang** — les comptes
   hors-ligne/crackés sont explicitement non supportés et rejetés avant même l'appel réseau) puis
   `POST /auth/session`.
5. En cas de succès, le JWT (access + refresh) est conservé **en mémoire uniquement** le temps de la
   session de jeu (jamais écrit sur disque) et un message de confirmation s'affiche.

Tous les messages (succès, erreurs, avertissements) passent par `lang/fr_fr.json`/`lang/en_us.json` — le
jeu doit être en français ou en anglais pour voir la traduction correspondante, aucun texte brut n'est
affiché.

**Notes** :
- L'URL du backend est actuellement codée en dur sur `http://localhost:8080`
  (`BackendConfig.BASE_URL`) — le client et le backend doivent tourner sur la même machine pour ce test.
  Ce sera rendu configurable avant toute utilisation réelle multi-machines.
- Pour tester le cas "version incompatible", changer temporairement
  `phantasmon.version.min-supported` côté backend (`application.properties`) à une valeur supérieure à
  `1.0.0` (version actuelle du mod, `gradle.properties`), relancer le backend, puis réessayer
  `/phantasmon login`. Le message affiche un lien cliquable (actuellement un placeholder
  `https://modrinth.com/mod/phantasmon`, à remplacer une fois le mod réellement publié).
- Pour tester le renouvellement automatique du token (`SessionRefreshScheduler`, vérifie toutes les 60s
  si un renouvellement est nécessaire), baisser temporairement `phantasmon.jwt.access-ttl` côté backend
  à une valeur courte mais **pas trop courte** (ex. `PT3M` — avec un TTL de 1 min pile, la marge de
  sécurité de 30s combinée à l'intervalle de vérification de 60s peut faire manquer la fenêtre). Rester
  connecté plus longtemps que le TTL choisi et vérifier dans les logs backend qu'un `POST /auth/refresh`
  apparaît tout seul, sans relancer `/phantasmon login`. Remettre le TTL par défaut ensuite.

### 4.3 Pokémon — création (import Showdown), PC, édition (Phase 6)

**Approche "tout en commandes" (2026-09-26)** : pas d'écran graphique pour l'instant (PC/éditeur
visuel), tout passe par `/phantasmon pokemon *`. Nécessite d'être connecté (`/phantasmon login`).

- `/phantasmon pokemon import` — lit le **presse-papiers** (pas un argument de commande, le chat Minecraft
  ne supporte pas le texte multi-lignes) et y cherche un ou plusieurs sets au format Pokémon Showdown
  (blocs séparés par une ligne vide). Copier un export Showdown (depuis le site Showdown, un calculateur
  de dégâts, etc.) presse-papiers, puis taper la commande en jeu.
- `/phantasmon pokemon list` — liste tous les Pokémon du joueur (espèce, niveau, **UUID complet affiché en
  clair** — les commandes ci-dessous exigent l'UUID entier, une version tronquée est rejetée par
  Minecraft avec `UUID non valide`. Cliquer sur l'UUID le pré-remplit dans la barre de chat comme
  raccourci copier-coller, en plus du texte visible, pas à la place).
- `/phantasmon pokemon pc <1-16>` — contenu d'une boîte du PC.
- `/phantasmon pokemon delete <uuid>` — `<uuid>` = UUID complet (ex. `a1b2c3d4-...-...-...-............`), jamais une forme raccourcie.
- `/phantasmon pokemon clone <uuid>`
- `/phantasmon pokemon edit <uuid> level <1-100>`
- `/phantasmon pokemon team` — affiche l'équipe active (1 à 6 Pokémon, triés par emplacement).
- `/phantasmon pokemon team set <uuid> <1-6>` — place un Pokémon à cet emplacement d'équipe.
- `/phantasmon pokemon team clear <uuid> <box 1-16> <slot 1-30>` — retire un Pokémon de l'équipe vers le PC.
- `/phantasmon pokemon pc move <uuid> <box 1-16> <slot 1-30>` — déplace un Pokémon (du PC ou de l'équipe)
  vers cet emplacement PC précis — même mécanisme que `team clear`, en plus général (utile aussi pour
  réorganiser le PC lui-même).

**PC et équipe sont mutuellement exclusifs** (corrigé 2026-09-27, vrai bug de duplication avant ce
correctif) : n'importe lequel des trois déplacements ci-dessus efface automatiquement l'ancien type
d'emplacement du Pokémon. **Sémantique glisser-déposer uniforme**, quelle que soit la combinaison
PC/équipe des deux côtés : si l'emplacement visé est **vide**, simple déplacement ; s'il est **occupé**
par un autre Pokémon du joueur, les deux **échangent** leurs emplacements (PC↔PC, PC↔équipe,
équipe↔équipe — tous les cas, pas seulement équipe↔équipe). Le joueur nomme toujours la destination
exacte, jamais de premier-emplacement-libre automatique ici (à la différence de la création).

**Table de correspondance Showdown → Cobblemon** (`CobblemonIdentifiers`) : plutôt qu'une table figée de
1000+ entrées, une normalisation algorithmique vérifiée contre les vrais fichiers du repo de référence
`cobblemon` (2026-09-26) — espèces/formes/attaques : minuscules, tout séparateur supprimé (`"Body Slam"` →
`bodyslam`, `"Samurott-Hisui"` → espèce `samurott` + forme `hisui`) ; capacités/objets tenus : minuscules
avec underscore (`"Assault Vest"` → `assault_vest`). Une petite liste d'exceptions couvre les espèces dont
le nom contient un tiret sans que ce soit un séparateur de forme (Ho-Oh, Porygon-Z, Nidoran-M/F, etc.).
Couvert par `CobblemonIdentifiersTest`/`ShowdownParserTest`/`ShowdownImportMapperTest`.

**Volontairement absent de cette V1** (à ajouter plus tard si besoin) : édition des autres champs qu'un
Pokémon (nickname/IVs/EVs/moves/objet tenu — le backend ne permet de toute façon patcher que
`level`/`teamSlot`/`data` en bloc pour l'instant), export Showdown. Un écran PC graphique existe désormais
en parallèle des commandes ci-dessus — voir §4.6.

**Pour tester** : backend lancé, `/phantasmon login`, copier le bloc d'exemple du CAD (Partie 1 §8,
`Bichou (Samurott-Hisui) @ Assault Vest / Ability: Torrent / ...`) dans le presse-papiers, puis
`/phantasmon pokemon import`. Vérifier dans les logs backend un `POST /pokemon -> 201`, puis
`/phantasmon pokemon list` pour voir le Pokémon créé.

### 4.4 Ghost Entity — rendu, envoi/rappel (Phase 7)

**⚠️ Phase la plus technique à ce jour, jamais testée visuellement de mon côté** (pas d'affichage dans
cet environnement de dev) — la logique a été construite en vérifiant chaque signature Cobblemon/Mojmap
réelle par décompilation avant écriture (voir mémoire projet), et tout compile, mais le rendu en jeu
n'a été validé par personne. À tester en priorité, avec deux clients (deux comptes/deux instances) sur
le **même serveur/monde**.

**Correctif du 2026-09-26** : `/phantasmon sendout`/`recall` ne donnaient **aucun retour dans le chat**,
et le backend diffusait le spawn/despawn à tous les membres du groupe **sauf l'expéditeur lui-même** — un
test en solo (un seul compte connecté) ne pouvait donc rien montrer, ce qui ressemblait exactement à
"la commande ne fait rien". Les deux sont corrigés : le joueur voit maintenant son propre Ghost lui
aussi (spawn/move/despawn), et chaque commande donne un retour dans le chat (`Envoi en cours...` puis
`<espèce> est sorti.` une fois confirmé par le serveur, ou un message d'erreur explicite si la connexion
WebSocket n'est pas encore prête). **Ce test redevient possible avec un seul client** — deux clients
restent utiles pour vérifier la visibilité entre joueurs, mais ne sont plus indispensables pour un
premier test.

**Prérequis** : Cobblemon 1.8.1 installé (voir §1), backend lancé, le joueur connecté
(`/phantasmon login`) et avec au moins un Pokémon **placé dans l'équipe active**
(`/phantasmon pokemon team set <uuid> <1-6>`, voir §4.3 — depuis le polissage du 2026-09-26, seul un
Pokémon de l'équipe peut être sorti ; en tenter un du PC échoue avec `ERROR_POKEMON_NOT_IN_TEAM`).

1. `/phantasmon sendout <uuid>` avec l'**UUID complet** d'un des Pokémon de l'équipe (récupéré via
   `/phantasmon pokemon team`, voir §4.3 — une version tronquée donne `UUID non valide`). Le chat doit
   afficher `Envoi en cours...` puis `<espèce> est sorti.` — si rien n'apparaît après le deuxième
   message, c'est un vrai bug cette fois (le Ghost devrait être visible juste à côté du joueur).
1bis. Tester le cas rejeté : tenter `/phantasmon sendout` avec l'UUID d'un Pokémon **resté dans le PC**
   (`/phantasmon pokemon list` en montre, `/phantasmon pokemon team` non) → doit afficher le message
   "seuls les Pokémon de l'équipe active peuvent être sortis", aucun Ghost ne doit apparaître.
2. (Avec un second joueur B, dans la même dimension, à portée de rendu) : B doit voir apparaître le
   Pokémon de A, suivant sa position au fil de ses déplacements (mise à jour ~1×/seconde, pas
   d'interpolation lissée en V1 — un léger effet "saccadé" entre deux mises à jour est attendu, pas un
   bug).
3. `/phantasmon recall` → le Pokémon doit disparaître immédiatement (chat : `Ghost rappelé.`), pour soi
   et pour B le cas échéant.
4. Renvoyer, puis faire déconnecter A brutalement (fermer le jeu sans `/phantasmon recall`) → le Pokémon
   doit quand même disparaître chez B (despawn automatique côté backend à la fermeture de connexion).
5. Renvoyer, puis faire changer A de dimension (End/Nether/Overworld) → despawn automatique attendu.
6. Renvoyer, puis tuer le joueur A (`/kill` ou dégâts réels) → despawn automatique attendu à la mort.
7. Joueur B qui rejoint le monde/serveur **après** que A a déjà sorti son Ghost → doit voir le Ghost de A
   apparaître dès sa connexion (rattrapage `GhostEntitySpawn`), sans que A n'ait besoin de bouger.

**Points de vigilance particuliers, à signaler si observés** (limites connues, pas forcément des bugs,
mais pas garanties sans test réel) :
- Le Ghost pourrait tenter de se déplacer tout seul (IA de vagabondage) si `setNoAi(true)` ne suffit pas
  à bloquer tout le comportement de `PokemonEntity` — en théorie il ne devrait **jamais** bouger de
  lui-même, seulement suivre les mises à jour de position reçues.
- Species/forme non reconnue (`species null`/mismatch de `cobblemonDataVersion`) → le Ghost n'apparaîtra
  pas du tout côté receveur, avec un warning dans les logs client (`Cannot render Ghost: unresolved
  species ...`) plutôt qu'un crash — comportement voulu (cf. hard rule sur `cobblemon_data_version`),
  mais à vérifier que ça ne crashe pas.
- Aucune limite de portée de rendu vérifiée manuellement — un Ghost très loin du joueur B pourrait
  rester chargé indéfiniment (pas de despawn par distance en V1).

**Amélioration prévue, pas encore faite** : le Ghost se téléporte exactement sur les coordonnées du
propriétaire à chaque mise à jour (~1×/s), donc il apparaît superposé au joueur plutôt que de se
déplacer naturellement à côté. Une vraie IA de vagabondage autour du propriétaire est prévue plus tard
(demande du 2026-09-26) — pas dans le périmètre de cette passe.

### 4.5 Trade — proposer/accepter/annuler (Phase 8)

> Depuis le 2026-10-02, l'échange courant se fait plutôt via l'**écran d'échange en direct** (§4.33 :
> invitation par pseudo ou touche G, sans aucun UUID). Le flux par commandes ci-dessous reste disponible.

Nécessite deux joueurs connectés (`/phantasmon login`), chacun avec au moins un Pokémon
(`/phantasmon pokemon list` pour récupérer les UUID — joueur et Pokémon).

1. Joueur A : `/phantasmon trade propose <uuid-joueur-B> <uuid-pokemon-A> <uuid-pokemon-B>` — **limite
   connue** : aucune commande ne liste encore les joueurs connectés avec leur UUID (pas dans le périmètre
   de cette passe) ; pour tester, récupérer l'UUID Mojang du joueur B autrement (ex. il apparaît dans les
   logs backend au moment de sa connexion — `AuthController`/`WebSocket connected: player ...` — ou via
   NameMC/le pseudo).
2. Joueur B doit recevoir en temps réel (WebSocket, pas besoin de rafraîchir) : `Nouvel échange proposé
   (<uuid>) — /phantasmon trade accept ou cancel.`
3. Joueur B : `/phantasmon trade accept <uuid-échange>` → message `Échange accepté — Pokémon échangés.`
   chez B, et `Échange <uuid> accepté.` chez A (notification temps réel).
4. Vérifier avec `/phantasmon pokemon list` des deux côtés que les deux Pokémon ont bien changé de
   propriétaire.
5. Refaire un `propose` puis `/phantasmon trade cancel <uuid-échange>` (par A ou B) → les deux doivent
   recevoir `Échange <uuid> annulé.`, aucun Pokémon ne doit avoir changé de main.
6. `/phantasmon trade list` — doit lister les échanges initiés ou reçus, avec leur statut.

### 4.6 HUD graphique — écran PC (2026-09-27, première passe)

**Premier écran graphique du mod** (pas une commande) : ouvert via `/phantasmon pc`, modelé sur
`Documentation/prototype_pc.html`. Périmètre volontaire de cette passe (choix retenu) : grille PC 6×5 +
équipe + panneau de détail + glisser-déposer (déplacer/échanger) + suppression. **La modale d'édition
complète (formulaire IVs/EVs/capacités, ré-import Showdown) est explicitement reportée à une passe
suivante** — le bouton "Éditer" affiche pour l'instant un message indiquant que ce n'est pas encore
disponible.

**Fidélité visuelle** : approximation assumée, pas une réplique pixel-perfect du prototype HTML/CSS.
`GuiGraphics` (rendu Minecraft vanilla) n'a pas d'équivalent natif au flou/glow/`clip-path`/fond animé
"lava lamp" du prototype (esthétique "wisp" glassmorphism) — remplacé ici par des panneaux plats avec
bordure cyan. Accepté explicitement avant l'implémentation (question posée en amont).

**Icônes Pokémon réelles** : pas des sprites plats, mais le vrai mini-modèle 3D animé de Cobblemon
(`PokemonGuiUtilsKt.drawProfilePokemon`), la même API utilisée par l'écran PC natif de Cobblemon
lui-même. Point technique notable : cette fonction Kotlin a 9 paramètres avec valeur par défaut ; le pont
généré `drawProfilePokemon$default` qui permet de les omettre est marqué `@JvmSynthetic`, ce que le
compilateur Java masque explicitement même si la méthode est publique en bytecode — contournement via
réflexion (`PhantasmonPcScreen.drawProfilePokemonDefault()`), sans changer le comportement réel.

**Pour tester** :
1. `/phantasmon login`, puis `/phantasmon pc`.
2. Vérifier que le PC s'ouvre sans mettre le jeu en pause (solo) et sans planter.
3. Vérifier que la grille affiche les Pokémon de la boîte 1 avec un modèle 3D visible dans chaque case
   occupée, et que l'équipe (colonne de droite) affiche les Pokémon en équipe (`/phantasmon pokemon team`
   pour comparer).
4. Cliquer un Pokémon → le panneau de gauche doit afficher espèce/niveau/nature/talent/objet/type
   tera/IVs/EVs/capacités.
5. Glisser-déposer un Pokémon du PC vers un emplacement d'équipe vide → doit se déplacer (vérifier avec
   `/phantasmon pokemon team`) ; vers un emplacement d'équipe occupé → doit **échanger** les deux (pas de
   duplication, comparer avec `/phantasmon pokemon list`) ; PC→PC et équipe→équipe idem.
6. Flèches `<`/`>` en haut de la grille → changent de boîte (1 à 16), la sélection doit se réinitialiser si
   le Pokémon sélectionné n'est plus dans la boîte affichée.
7. Bouton "Supprimer" sur un Pokémon sélectionné → doit disparaître de la grille/équipe après confirmation
   côté backend (comparer avec `/phantasmon pokemon list`).
8. Bouton "Éditer" → doit juste afficher un message "arrivera dans une passe suivante", sans planter.

**Non testé par Claude** (pas d'accès visuel/in-game) : rendu effectif des modèles 3D dans les slots
(taille/position peuvent nécessiter un ajustement après un premier retour visuel), lisibilité du
texte dans le panneau de détail selon la résolution d'écran, comportement du glisser-déposer au clic très
rapide. À valider en jeu avant de considérer cette passe définitivement close.

**Bug réel trouvé et corrigé lors du premier test en jeu (2026-09-27)** : `/phantasmon pc` n'affichait
rigoureusement rien (jeu inchangé), alors que le log confirmait bien l'exécution de la commande et un appel
réseau réussi (`GET /players/.../pokemon -> 200`), et que FancyMenu loggait même l'enregistrement de
l'écran. Cause réelle, confirmée en décompilant `ChatScreen.keyPressed` : après avoir exécuté la commande
tapée dans le chat, Minecraft appelle **inconditionnellement** `minecraft.setScreen(null)` juste après, sans
vérifier si l'écran courant a changé entre-temps — comme le premier code ouvrait l'écran PC de façon
synchrone pendant l'exécution de la commande, il était rouvert puis immédiatement écrasé par cette fermeture
du chat, dans le même appel. Corrigé en différant l'ouverture d'un tick client (`PokemonCommandHandler.tick()`,
appelé depuis `PhantasmonClient`'s `ClientTickEvents.END_CLIENT_TICK`, déjà utilisé pour `GhostSession`) plutôt
que d'appeler `setScreen` directement dans le handler de commande — piège classique Fabric pour toute commande
qui ouvre un écran graphique, à garder en tête pour toute future commande de ce type.

**Premier retour visuel (2026-09-27, écran fonctionnel mais "très moche et brut")** : capture d'écran
en jeu comparée au template a révélé de vrais défauts corrigés dans la foulée, pas juste la limite CSS déjà
actée :
- **Icône 3D qui débordait de la case** — cause réelle trouvée en comparant avec le bytecode décompilé de
  `StorageSlot.renderSlot` de Cobblemon : celui-ci utilise une échelle `4.5f` pour un slot d'environ 28-30px,
  contre `10-24f` dans la première version ici (2 à 5× trop grand). Corrigé (`ICON_SCALE_SMALL = 4.5f`) et le
  point d'ancrage déplacé du centre de la case vers le haut (comme le fait Cobblemon lui-même), le modèle
  s'étendant naturellement vers le bas depuis ce point plutôt que de déborder par le haut.
- **Panneau grille mal aligné** — centré verticalement au lieu d'être aligné en haut comme les deux autres
  panneaux ; corrigé pour un alignement cohérent.
- **Boutons Éditer/Supprimer en largeur fixe (60px)** — ne s'adaptait pas à l'échelle GUI/résolution ; devenus
  proportionnels à la largeur du panneau de détail.
- **Aucune couleur de type** — ajout de vrais badges de type (fond + texte) via l'API Cobblemon
  `Species.getPrimaryType()`/`getSecondaryType()`/`ElementalType.getPrimaryColor()`/`getDisplayName()` (couleur
  et nom traduit réels, pas une table couleur maison), avec un choix automatique texte noir/blanc selon la
  luminosité du fond pour rester lisible. En-têtes de section (IVs/EVs/Capacités) recolorés en cyan clair au
  lieu du blanc plat.
- **Non revérifié visuellement par Claude** (toujours pas d'accès au jeu) — à reconfirmer en jeu.

**Enrichissement du panneau de détail (2026-09-27)**, sur demande : type téra, Hidden Power, nature
avec bonus/malus, et types des capacités colorés.
- **Aucune API externe nécessaire** — Cobblemon expose déjà tout ça localement : `Moves.getByName(id)` →
  `MoveTemplate.getElementalType()` pour le type d'une capacité (Cobblemon doit forcément connaître cette
  donnée pour ses propres combats), et `ElementalTypes.get(id)` pour retrouver un type par son nom (utilisé
  pour le type téra et le Hidden Power). Les badges de type des capacités réutilisent le même rendu que les
  badges de type d'espèce (couleur + nom traduit réels).
- **Hidden Power n'est stocké nulle part** (ni ici, ni dans Cobblemon, ni dans Pokémon Showdown lui-même) : il
  se **calcule** à partir des 6 IVs via la formule standard Gen 2+ (`HiddenPowerCalculator`, nouvelle classe
  pure testée : `IVs 31 partout → Ténèbres`, `IVs 0 partout → Combat`, deux faits de référence bien connus qui
  confirment la formule/l'ordre des types).
- **Nature avec bonus/malus** (`NatureModifiers`, nouvelle classe pure testée) : table standard des 25
  natures, les 5 neutres (Hardy/Docile/Serious/Bashful/Quirky) n'affichent aucun bonus/malus. Affiché comme
  `Adamant (+Atk / -SpA)`.
- 5 nouveaux tests client (`HiddenPowerCalculatorTest`, `NatureModifiersTest`).
- **Pour tester** : le Hidden Power s'affiche toujours (calculé depuis les IVs, jamais absent). Le type téra
  s'affiche aussi toujours — si `data.teraType` n'est pas défini, la ligne retombe sur le type primaire de
  l'espèce (comme dans les vrais jeux, chaque Pokémon a un type téra par défaut avant d'utiliser un Téra-Éclat).
  Chaque capacité affiche son nom à gauche et un badge de couleur correspondant à son type **aligné à droite**
  du panneau. La nature doit toujours afficher son bonus/malus sauf pour les 5 natures neutres.

### 4.7 HUD graphique — éditeur complet + import (2026-09-27, deuxième passe)

**Éditeur** : cliquer "Éditer" sur un Pokémon sélectionné dans le PC ouvre désormais un vrai formulaire
(`PhantasmonPcEditScreen`, premier écran du mod à utiliser de vrais widgets Minecraft — `EditBox`/`Button` —
plutôt que le clic manuel du PC principal, plus adapté ici vu le nombre de petits champs indépendants) :
surnom, niveau, talent, objet tenu, nature (flèches `<`/`>` pour cycler parmi les 25 natures), chromatique
(bouton bascule), type téra (flèches `<`/`>` parmi les 18 types + "Aucun"), IVs et EVs (6 champs numériques
chacun), 4 capacités (id Cobblemon brut, ex. `shadowball`). Bouton "Importer Showdown (presse-papiers)" à
l'intérieur du formulaire : préremplit tous ces champs depuis un export Showdown copié, sans sauvegarder —
l'espèce/forme du Pokémon n'est jamais modifiée par ce biais (c'est une édition, pas un remplacement).
Enregistrer envoie un seul `PATCH /pokemon/{uuid}` avec `data` (ivs/evs/moves/objet/type téra/surnom
reconstruits, le reste de `data` préservé), `level`, `nature`, `ability`, `is_shiny`.

**Nécessitait une extension backend** : `PATCH /pokemon/{uuid}` ne permettait de modifier que `data`/`level`/
l'emplacement — `nature`/`ability`/`is_shiny` ont été ajoutés à `PokemonUpdateRequest`/`PokemonService.update()`
(94 tests backend désormais, `PokemonUpdateRequest`/`PHANTASMON_API_REFERENCE.md` mis à jour côté backend).

**Import (créer un nouveau Pokémon depuis le HUD)** : nouveau bouton "Importer (presse-papiers)" dans le
pied de la grille du PC principal — lit le presse-papiers et crée un ou plusieurs Pokémon (export Showdown
multi-mon supporté, blocs séparés par une ligne vide), exactement comme `/phantasmon pokemon import` (même
parseur/mapper, même auto-attribution du premier emplacement PC libre), juste déclenché depuis le HUD.

**Hidden Power reste non éditable** (volontaire) — toujours calculé depuis les IVs, jamais stocké, comme
dans les vrais jeux et sur Pokémon Showdown lui-même.

**Pour tester** :
1. `/phantasmon pc`, sélectionner un Pokémon, cliquer "Éditer" → le formulaire doit s'ouvrir avec les
   valeurs actuelles préremplies.
2. Changer quelques champs (niveau, nature via les flèches, une capacité) et cliquer "Enregistrer" → retour
   au PC, les changements doivent apparaître immédiatement dans le panneau de détail.
3. "Annuler" (ou Échap) → retour au PC sans rien changer.
4. Copier un export Showdown dans le presse-papiers, cliquer "Importer Showdown" dans le formulaire → tous
   les champs doivent se remplir depuis l'export (espèce du Pokémon inchangée), puis "Enregistrer" pour
   confirmer.
5. Depuis l'écran PC principal (pas dans l'éditeur), copier un ou plusieurs exports Showdown, cliquer
   "Importer (presse-papiers)" en bas de la grille → un ou plusieurs nouveaux Pokémon doivent apparaître
   dans le premier emplacement PC libre.
6. Vérifier qu'un talent vide au moment d'enregistrer affiche bien un message d'erreur sans planter.

**Non testé par Claude** (pas d'accès visuel) : disposition exacte du formulaire (chevauchements possibles
selon la résolution), lisibilité des flèches de cycle nature/téra, ergonomie générale du formulaire à
valider en jeu avant de considérer cette passe close.

**Corrections d'ergonomie suite au premier test (2026-09-27)** : le formulaire débordait sous l'écran
(bouton Enregistrer inaccessible), et les flèches `<`/`>` pour nature/type téra n'étaient pas ergonomiques.
- **Layout repensé en deux colonnes** (identité/comportement à gauche, IVs/EVs/capacités/import à droite)
  au lieu d'une seule colonne empilée — divise à peu près par deux la hauteur totale du formulaire, qui
  devrait désormais tenir dans la quasi-totalité des résolutions/échelles GUI. Le panneau est aussi
  maintenant centré verticalement selon la hauteur réelle de la fenêtre plutôt que positionné en absolu.
- **Nature et type téra sont maintenant de vrais menus déroulants** : cliquer sur le champ affiche une
  liste flottante scrollable (molette) par-dessus tout le reste, cliquer une option la sélectionne et
  referme la liste, cliquer ailleurs referme sans rien changer. Premier widget "menu déroulant" du mod —
  Minecraft n'a pas de widget combo-box natif, implémenté ici comme une petite liste custom dessinée en
  dernier (donc par-dessus) plutôt qu'un vrai widget dans la liste de rendu de l'écran.
- **Non retesté visuellement** — à confirmer en jeu avant de passer réellement aux textures.

### 4.8 Vraies textures pour le menu PC (2026-09-27, premier passage)

**Approche retenue** (après discussion) : `prototype_pc.html` ne contient aucune image exportable — tout son
rendu (dégradés, lueurs, flou) est du CSS procédural, pas des PNG statiques. Solution : extraire les
**valeurs de couleur exactes** du CSS (`.wisp-chassis`, `.grid-slot`, `.btn-spectral`/`-red`) et générer de
vraies textures PNG avec ces couleurs précises (script Python/Pillow, pas d'IA générative d'image), plutôt
que d'improviser une palette.

**Système "nine-slice" natif de Minecraft** (découvert en creusant l'API, pas une réinvention) :
`GuiGraphics.blitSprite(ResourceLocation, x, y, w, h)` étire une texture en respectant une bordure fixe
définie dans un fichier `.png.mcmeta` à côté (`{"gui":{"scaling":{"type":"nine_slice","width":...,"border":...}}}`)
— la bordure cyan reste nette à n'importe quelle taille de panneau au lieu de s'étirer avec le centre. Textures
posées sous `assets/phantasmon/textures/gui/sprites/pc/` : `panel.png` (dégradé diagonal + bordure cyan,
remplace tous les `fill()+renderOutline()` des 3 panneaux), `slot`/`slot_hover`/`slot_selected`/`slot_drag.png`
(les 4 états de case, couleurs exactes de `.grid-slot`), `button`/`button_hover.png` (bouton cyan) et
`button_red`/`button_red_hover.png` (bouton rouge, utilisé pour "Supprimer" — n'existait pas avant, tous les
boutons étaient cyan).

**Périmètre de cette passe** : uniquement l'écran PC principal (`PhantasmonPcScreen`), sur demande
("on commence par le menu PC"). L'écran d'édition (`PhantasmonPcEditScreen`) garde son style plat pour
l'instant — passe suivante si demandé.

**Non fait dans cette passe** (pistes pour la suite) : la police pixel "Press Start 2P" utilisée par le
template (vraie police Google Fonts, embarquable comme police custom Minecraft via un `font provider` dans
le resource pack) — nécessiterait de récupérer le fichier de police ; le halo/glow qui déborde visuellement
hors du panneau (CSS `box-shadow` externe, non reproductible dans une texture nine-slice qui ne peut dessiner
que dans ses propres limites) ; le fond animé "lava lamp" teinté par type.

**Non testé par Claude** (pas d'accès visuel) — à valider en jeu : le rendu réel des dégradés/bordures en
jeu, la lisibilité du texte par-dessus les nouvelles textures, et si `blitSprite` applique bien le nine-slice
comme attendu (comportement vérifié uniquement par lecture de l'API, jamais vu s'exécuter).

### 4.9 Refonte du layout — panneau unique + boîte carrée + sous-boîtes (2026-09-27)

**Retour de test après les textures** : le menu devait tenir dans **un seul panneau englobant**
(au lieu de 3 panneaux séparés) contenant 3 zones (détail à gauche | boîte PC au milieu | équipe à droite) ;
la boîte PC doit garder des **slots toujours carrés** (le ratio grille ne varie jamais) et être centrée ;
en largeur, la grille prend au moins 50% du panneau, le détail 35%, l'équipe le reste ; les slots d'équipe
touchaient les bords de leur boîte (pas de padding) et n'avaient pas la même taille que ceux du PC ; la boîte
équipe devait s'adapter à son contenu au lieu de laisser du vide ; le panneau de détail devait séparer le
rendu du modèle 3D (« écran »), les stats (niveau/nature/talent/objet/téra/P.cachée/IVs/EVs), et les
capacités en 3 sous-boîtes distinctes, sans qu'aucune stat ne déborde/soit tronquée/scrolle, à n'importe
quelle résolution.

**Layout entièrement recalculé** dans `layoutPanels()` :
- Un seul `fillPanel` pour le chassis englobant (`rootX/Y/W/H`) ; les 3 zones sont des secteurs à l'intérieur
  (35% / 50% / reste, calculés sur la largeur de contenu disponible après marges).
- **Taille de slot dynamique** (`slotSize`, remplace l'ancienne constante fixe `SLOT_SIZE`) : calculée comme
  le minimum entre ce qui rentre en largeur dans le secteur du milieu et ce qui rentre en hauteur dans tout
  le contenu — garantit des slots carrés quelle que soit la résolution, jamais étirés. La boîte PC réelle
  (grille + en-tête + pied) est ensuite centrée dans son secteur horizontalement et dans tout le contenu
  verticalement.
- **Boîte équipe recalculée en "shrink-wrap"** : sa hauteur est directement `en-tête + 6×(slotSize+marge)`,
  plus de hauteur fixe qui laissait du vide. Padding de 8px ajouté entre les lignes d'équipe et les bords de
  leur boîte (avant : les lignes touchaient les bords). Les lignes d'équipe utilisent désormais `slotSize`
  (la même valeur que la grille PC) au lieu de leur propre constante `TEAM_ROW_HEIGHT` (supprimée).
- **Panneau de détail découpé en 3 sous-boîtes** (chacune avec son propre `fillPanel`, donc sa propre
  bordure visible) : boîte "écran" (juste le modèle 3D), boîte "stats" (niveau/nature/talent/objet en 2
  mini-colonnes côte à côte, puis téra/P.cachée en 2 mini-colonnes, puis IVs/EVs en pleine largeur — ce
  découpage en mini-colonnes réduit le nombre de lignes nécessaires d'environ moitié, précisément pour
  garantir que ça tienne sans déborder), boîte "capacités" (nom à gauche + badge de type à droite, comme
  avant, juste dans sa propre boîte séparée maintenant). Les hauteurs des 3 sous-boîtes sont calculées comme
  des proportions (34% / 38% / reste) de l'espace vertical réellement disponible dans la colonne de gauche,
  donc s'adaptent à la résolution plutôt que d'être des pixels fixes.

**Non testé par Claude** (pas d'accès visuel) — en particulier si les proportions de sous-boîtes calculées
suffisent réellement à éviter tout débordement de texte à toutes les résolutions/échelles GUI réalistes ; à
confirmer en jeu, avec des ajustements de proportions probables si un débordement persiste quelque part.

### 4.10 Deuxième round de rectifications détaillées (2026-09-27)

- **Boîte PC** : la marge entre la bordure de la boîte et le premier/dernier slot est désormais au moins le
  double de l'espacement entre deux slots (`GRID_EDGE_PAD = SLOT_GAP × 2`), au lieu d'utiliser le même
  espacement pour les deux (bordure et inter-slots confondus, comme avant).
- **Équipe** : chaque slot d'équipe est maintenant un **carré de taille exactement identique** à un slot de
  la boîte PC (`slotSize`, valeur partagée) — avant, le fond/bordure du slot s'étirait sur toute la largeur
  de la ligne (rectangle large, pas carré). Le nom+niveau du Pokémon s'affiche maintenant à côté de ce carré,
  pas dedans. La zone cliquable reste toute la largeur de la ligne (plus facile à cliquer), seul le carré
  visuel a changé de taille. Le libellé "Équipe X/6" est redevenu simplement "Équipe" (plus de compteur).
- **Panneau de présentation** : le cadre autour du modèle 3D a été retiré (zone "écran" sans bordure). Niveau
  affiché en haut à gauche du modèle, objet tenu en bas à droite (juste son nom, ou "Pas d'objet" — plus de
  préfixe "Objet :"). Nom+forme du Pokémon écrit à gauche de son (ou ses) badge(s) de type sur une même
  ligne. Les sous-boîtes "Stats" et "Capacités" ont été fusionnées en une seule. Les IVs s'affichent comme
  "IVs parfaits (31)" si les 6 stats valent 31 ; les EVs omettent silencieusement toute stat à 0 (et
  affichent "Aucun EV investi" si les 6 sont à 0).
- **Non testé par Claude** — à reconfirmer en jeu, notamment le rendu exact du carré d'équipe et le
  positionnement niveau/objet sur le modèle 3D.

### 4.11 Troisième round de rectifications détaillées (2026-09-27)

- **Équipe** : le texte "-- vide --" pour un emplacement libre a été retiré (rien ne s'affiche à la place).
- **Boîte PC** : marge des flèches `<`/`>` et du bouton "Importer" doublée (8px au lieu de 4px) ; le titre
  "Boîte X/16" est maintenant vertically aligné avec les flèches à cette même marge, plutôt que collé en haut.
- **Présentation** :
  - Boutons Éditer/Supprimer masqués tant qu'aucun Pokémon n'est sélectionné (avant : toujours affichés,
    inertes).
  - Le nom + type(s) du Pokémon a été déplacé **au-dessus** de l'affichage 3D (avant : dans la boîte fusionnée,
    en dessous).
  - Modèle 3D réduit de 10% (`ICON_SCALE_DETAIL = 14f × 0.9`).
  - Padding de la boîte de stats augmenté (6px → 9px).
  - **Talent/Nature/Type téra/P.Cachée** repassés d'un agencement 2 colonnes à 4 lignes empilées, dans cet
    ordre précis (avant : Nature+Talent puis Téra+P.Cachée, 2 par ligne).
  - Les libellés "IVs"/"EVs" sont maintenant sur la **même ligne** que leurs valeurs (avant : leur propre
    ligne au-dessus).
- **Non testé par Claude** — à reconfirmer en jeu.

### 4.12 Quatrième round + fond teinté par type + transparence du panneau racine (2026-09-27)

- **Boîte de stats** : marge haut/bas désormais calculée dynamiquement pour être toujours égale, quelle que
  soit l'espèce/le nombre de capacités (`(mergedBoxH - hauteurContenuRéelle) / 2` — la hauteur de contenu
  réelle est recalculée par Pokémon, pas une valeur fixe, donc la symétrie tient même avec 1 seule capacité).
- **Équipe** : titre descendu de 2px ; l'espace entre le carré et le texte du nom est désormais identique à
  l'espace entre le bord gauche de la boîte et le carré (les deux utilisent `teamPad`, avant l'un valait 8px
  et l'autre 6px).
- **Boîte PC** : bouton "Importer" remonté de 2px.
- **Fond teinté par type** (nouveau, demandé après test) : la zone "écran" du modèle 3D est maintenant
  teintée avec la ou les couleurs de type réelles de l'espèce (`Species.getPrimaryType()`/`getSecondaryType()`,
  déjà utilisées pour les badges) — un type unique donne un fond uni, deux types donnent un **dégradé
  diagonal**. Minecraft n'a pas de dégradé diagonal natif (`fillGradient` ne fait que haut→bas) ; contourné en
  tournant le pose stack de 45° autour du centre de la zone (même technique que la rotation déjà utilisée pour
  le rendu du modèle 3D), en dessinant un dégradé vertical surdimensionné dans ce repère tourné, découpé au
  scissor pour rester dans les limites de la zone.
- **Transparence du panneau racine** : nouvelle texture `panel_root.png` (mêmes couleurs/bordure que
  `panel.png` mais opacité de remplissage quasiment divisée par deux) utilisée uniquement pour le grand
  panneau englobant — les sous-boîtes (stats, écran, grille, équipe) gardent la texture plus opaque pour que
  le texte reste lisible.
- **Non testé par Claude** — en particulier la technique de dégradé diagonal (jamais vue s'exécuter, risque
  réel si la rotation du pose stack se comporte différemment de ce qui est attendu) et le niveau de
  transparence du panneau racine (à ajuster si trop/pas assez transparent).

### 4.13 Retrait du dégradé, panneau racine uni, recentrage des modèles 3D (2026-09-27)

- **Fond dégradé par type retiré** — jugé mauvaise idée après coup. `renderTypeTintedBackground`/
  `fillDiagonalGradient` supprimés entièrement, la zone "écran" n'a plus aucun fond propre (transparente sur
  le panneau racine en dessous).
- **"Dallage" sur le panneau racine corrigé** — cause probable : `panel_root.png` contenait un dégradé
  diagonal interne (même sur sa zone centrale), et le nine-slice de Minecraft **étire** cette zone centrale
  (vérifié en décompilant `GuiGraphics.blitSprite` — chaque région, y compris le centre, est bien étirée et
  jamais carrelée) sur toute la largeur/hauteur du panneau ; avec un filtrage au plus proche voisin
  (pixelisé), un dégradé interne à une texture source de seulement 32×32 pixels étiré sur une très grande
  surface produit de larges bandes/blocs visibles ressemblant à un dallage. Remplacé par une texture à
  **couleur de remplissage parfaitement unie** (aucun dégradé interne, juste la bordure cyan), qui reste
  uniforme quel que soit l'étirement. Transparence également augmentée un peu plus au passage.
- **Modèles 3D recentrés** — dans les slots de la grille, les slots d'équipe, et l'écran du panneau de
  présentation, l'ancrage du modèle est repassé du "haut de la zone" (technique reprise du code natif de
  Cobblemon, mais qui laissait le modèle visuellement décentré vers le haut une fois l'échelle corrigée) au
  **centre vertical réel** de la zone. Ajustement fait sans retour visuel — à confirmer, un réglage fin
  reste possible si le centrage n'est pas encore parfait.

### 4.14 Modèles 3D agrandis ×3, refonte visuelle de l'éditeur (2026-09-27)

- **Modèles 3D agrandis** : échelle ×3 partout (grille, équipe, écran de présentation), en gardant le
  centrage du point précédent. Le découpage au scissor (déjà en place sur chaque slot/écran) protège contre
  tout débordement visuel hors de sa case.
- **Éditeur (`PhantasmonPcEditScreen`) reskinné pour matcher la DA du menu PC** : le panneau utilise
  désormais la même texture nine-slice (`SPRITE_PANEL`) que le PC, et tous les boutons (nature, type téra,
  chromatique, importer, enregistrer, annuler) utilisent la même texture cyan (`SPRITE_BUTTON`/`_HOVER`) via
  une nouvelle classe `SpectralButton` (un `Button` vanilla dont le rendu est surchargé — Minecraft n'a pas
  de moyen public de changer la texture d'un bouton natif autrement). Les `EditBox` gardent leur apparence
  vanilla (les reskinner demanderait de réimplémenter le rendu du curseur/de la sélection de texte, hors
  périmètre ici). Ces deux constantes de sprite ont été rendues visibles au niveau du package dans
  `PhantasmonPcScreen` pour être réutilisées ici sans dupliquer les fichiers texture.
- **Libellés en ligne avec leur champ** : Surnom/Niveau/Talent/Objet/Nature/Type téra ont maintenant leur
  intitulé sur la **même ligne** que leur champ (avant : au-dessus). La largeur de la colonne de libellés est
  mesurée dynamiquement à partir du plus long des 6 intitulés traduits, pour que ça reste aligné aussi bien
  en français qu'en anglais.
- **Menus déroulants toujours au-dessus** : déjà garanti par l'ordre de dessin (le rendu du menu déroulant a
  toujours lieu en tout dernier, après `super.render(...)` qui dessine tous les widgets) — vérifié et
  conservé tel quel dans la réécriture.
- **Non testé par Claude** — à confirmer en jeu, en particulier le rendu des boutons reskinnés et
  l'alignement des libellés inline.

### 4.15 Correctifs suite au premier test avec captures (2026-09-27)

- **Modèles 3D décentrés par l'agrandissement ×3** : la cause réelle était d'avoir multiplié directement le
  paramètre `scale` passé à `drawProfilePokemon` — ce paramètre ne se comporte pas de façon purement linéaire
  en interne côté Cobblemon (positionnement non proportionnel à cette valeur), donc l'agrandir décale
  visuellement le modèle. Corrigé en revenant à la valeur de référence de Cobblemon pour `scale`
  (4.5f/12.6f, déjà bien centrée) et en appliquant l'agrandissement ×3 **après coup**, via
  `PoseStack.scale(3,3,1)` autour du point déjà centré — un simple zoom visuel qui ne peut pas introduire de
  décalage, contrairement à un paramètre interne dont on ne maîtrise pas la géométrie exacte.
- **Chevauchement "EVs"/"Capacités" sous les champs au-dessus** (visible sur la capture de test) : la
  cause était un calcul d'espacement qui ne correspondait pas à la vraie hauteur des champs (16px) — l'ancien
  code avançait d'une quantité fixe (`ROW_H`) au lieu de dériver la position du label suivant de la position
  et hauteur réelles du champ précédent. Corrigé en calculant chaque étape à partir de la précédente
  (label → +10px → champ → +hauteur du champ → +6px → label suivant), ce qui élimine tout chevauchement peu
  importe les valeurs exactes.
- **Bonus/malus de nature affiché** : le bouton de nature et chaque ligne de la liste déroulante affichent
  maintenant "Adamant (+Atk / -SpA)" (même format que le panneau de détail en lecture seule), pas juste le
  nom brut. La liste déroulante de nature est aussi élargie (190px) pour laisser la place à ce texte plus
  long.
- **Liste déroulante qui passait derrière les boutons** : cause probable — `GuiGraphics` regroupe ses
  dessins par type de rendu (remplissages unis vs textures des boutons) et peut soumettre ces lots dans un
  ordre différent de l'ordre d'appel si rien ne force une frontière entre eux ; les boutons (texturés) et le
  fond du menu déroulant (couleur unie) utilisaient deux pipelines différents. Corrigé en appelant
  `graphics.flush()` juste avant de dessiner le menu déroulant, forçant tout ce qui précède à être
  réellement soumis avant.
- **Non testé par Claude** — à reconfirmer en jeu, en particulier si `flush()` résout bien le problème
  d'ordre d'affichage (technique jamais vue s'exécuter).

### 4.16 Vraie cause du décentrage 3D trouvée, chevauchement IVs corrigé (2026-09-27)

- **Chevauchement "IVs"/"HP"** (capture de test) : le titre "IVs (0-31)" et le libellé "HP" de la première
  colonne étaient dessinés strictement à la même position (`y` identique, `x` identique pour HP puisque
  index 0) — collision totale, DEF/SPA/SPD/SPE apparaissant ensuite sur la même ligne que le titre au lieu
  d'une ligne en dessous. Corrigé en mettant les libellés de colonnes (HP/ATK/DEF/SPA/SPD/SPE) sur leur
  propre ligne, sous le titre "IVs".
- **Cause réelle du décentrage 3D, trouvée après deux échecs précédents** : les tentatives précédentes
  (ancrage en haut, puis centré, puis multiplier le paramètre `scale`) corrigeaient le symptôme sans traiter
  la cause. En recomparant plus précisément avec le bytecode décompilé de `StorageSlot.renderSlot`, il
  manquait deux choses que Cobblemon fait toujours avant d'appeler `drawProfilePokemon` : une translation en
  **z=0** (on utilisait z=100) et surtout un **`pose.scale(2.5f, 2.5f, 1f)` externe** appliqué juste avant —
  jamais reproduit jusqu'ici. Sans cet encadrement exact, le modèle rendait avec un décalage réel et
  reproductible, amplifié à chaque tentative d'agrandissement. Corrigé en reproduisant exactement cette
  chaîne (translate z=0 → scale externe 2.5 → même rotation qu'avant → `drawProfilePokemon` avec le même
  paramètre interne 4.5f qu'avant, jamais modifié) ; la taille finale se règle uniquement via un multiplicateur
  appliqué à ce 2.5f externe (`SLOT_ENLARGE=4`, `DETAIL_ENLARGE=10` — remontés par rapport au round précédent,
  "encore un peu plus grand").
- **Non testé par Claude** — cette fois la correction est motivée par une réplication fidèle du code source
  réel de Cobblemon (pas une nouvelle supposition), donc la confiance sur le centrage est plus élevée qu'avant,
  mais reste à confirmer ; la taille absolue (`SLOT_ENLARGE`/`DETAIL_ENLARGE`) est un réglage arbitraire à
  ajuster selon les retours.

### 4.17 Deux bugs persistants, corrigés différemment (2026-09-27)

- **Modèles 3D en bas au lieu d'être centrés** : information précieuse du test ("ils sont bien en bas
  maintenant") — ça confirme que le modèle s'étend **vers le bas** depuis son point d'ancrage, pas
  symétriquement. Ancrer au centre vertical de la case pousse donc mécaniquement le modèle sous le centre.
  Remplacé par un ratio ajustable `ICON_ANCHOR_RATIO` (0.2 = 20% depuis le haut de la case, au lieu de 0.5 =
  centre) — une seule constante à ajuster si le prochain retour dit encore "trop bas"/"trop haut", plutôt que
  de redériver toute la géométrie à chaque fois.
- **Menu déroulant toujours derrière le texte des boutons/champs, même après `flush()`** : le `flush()`
  n'a pas suffi (confirmé par le test en jeu), signe que le système de lots de rendu de `GuiGraphics` ne
  respecte pas un simple ordre d'appel + flush pour le texte dans ce cas précis. Solution plus robuste :
  les widgets (`EditBox`/boutons) sont maintenant enregistrés via `addWidget` (saisie/focus uniquement, pas de
  rendu automatique) au lieu de `addRenderableWidget`, et rendus **manuellement** dans une seule boucle
  Java, immédiatement suivie du dessin du menu déroulant — ça élimine toute dépendance au comportement interne
  de traitement par lots de Minecraft, l'ordre est garanti par une seule boucle séquentielle plutôt que par
  des hypothèses sur le pipeline de rendu.
- **Non testé par Claude** — ces deux corrections sont les plus robustes tentées jusqu'ici (l'une basée sur
  un retour de test très informatif sur la direction du décalage, l'autre en éliminant complètement la
  dépendance au pipeline de rendu interne plutôt que d'essayer de le contraindre), mais restent à confirmer.

### 4.18 Diagnostic précis grâce aux captures du jeu (2026-09-27)

Deux captures très utiles (grille du PC avec modèles visibles, menu déroulant Nature ouvert) ont permis un
diagnostic exact au lieu de deviner :
- **Modèles 3D** : la capture montre les modèles positionnés trop haut dans leurs slots (espace vide visible
  en dessous) — direction inverse de ce qu'on pensait au round précédent. `ICON_ANCHOR_RATIO` remonté de 0.2
  à 0.3. Zoom aussi réduit (`SLOT_ENLARGE` 4→3, `DETAIL_ENLARGE` 10→7).
- **Menu déroulant** : la capture a permis d'isoler le bug précisément — le **fond** des boutons recouverts
  disparaît bien derrière le menu déroulant (la texture est correctement masquée), mais leur **texte**
  ("Chromatique : Non", "Enregistrer") continuait de s'afficher par-dessus le texte du menu déroulant. Ça
  confirme que le texte suit un pipeline de rendu différé séparé des remplissages/textures, qui ne respecte
  pas un simple ordre d'appel. Cette fois, double protection : (1) tout widget dont la zone chevauche le menu
  déroulant ouvert n'est **plus rendu du tout** (ni fond ni texte, impossible qu'il apparaisse par-dessus,
  quelle que soit la cause exacte du pipeline de texte), et (2) un `flush()` explicite après la boucle de
  rendu des widgets, avant de dessiner le menu déroulant.
- **Non testé par Claude** — la protection (1) ci-dessus élimine complètement la possibilité du bug par
  construction (le widget concerné n'est simplement plus dessiné), donc la confiance est nettement plus
  élevée cette fois pour le menu déroulant ; le centrage 3D reste un réglage empirique à confirmer.

### 4.19 Menu déroulant confirmé résolu ; vraie direction du ratio d'ancrage trouvée (2026-09-27)

- **Menu déroulant** : confirmé résolu en jeu.
- **Ratio d'ancrage 3D** : à 1.0 (suivant une suggestion), les modèles disparaissent complètement du
  cadre — donnée précieuse qui confirme sans ambiguïté le sens de la relation : **augmenter** le ratio
  déplace le modèle **vers le bas** (cohérent avec 0.5 qui donnait déjà "tout en bas"). Le ratio 0.2 allait
  donc dans le bon sens mais pas assez loin. Recalé sur la vraie référence Cobblemon décompilée plutôt que de
  continuer à deviner : `StorageSlot.renderSlot` ancre à `y+1` sur un slot dont le scissor fait ~29px de haut,
  soit un ratio d'environ 1/29 ≈ **0.03** (quasiment le bord haut) — nouvelle valeur appliquée.
- **Nom du Pokémon retiré du menu Équipe** : n'affiche plus que le modèle 3D dans son slot carré, plus de
  texte "espèce Nv.X" à droite.
- **Non testé par Claude** — la nouvelle valeur du ratio est motivée par la référence réelle de Cobblemon
  (pas une nouvelle supposition arbitraire), donc plus fiable a priori, mais reste à confirmer en jeu.

### 4.20 Boîte équipe redimensionnée, panneau racine compacté, nouvel ajustement 3D (2026-09-27)

- **Boîte équipe redimensionnée** : elle réservait toute une portion de largeur (~15% du panneau) alors
  qu'elle n'a plus besoin que de la place pour un carré (le nom du Pokémon ayant été retiré) — ce qui laissait
  un grand vide asymétrique à droite du slot. Elle s'ajuste maintenant exactement à la taille du carré
  (padding égal des deux côtés). Comme elle ne réclame plus une portion fixe de largeur, **tout le panneau
  racine est désormais dimensionné à la taille réelle de son contenu** (colonne détail + grille + boîte
  équipe empaquetées) plutôt qu'étiré à la largeur de l'écran — le panneau entier est donc plus compact,
  comme demandé.
- **Modèles 3D toujours pas centrés au ratio 0.03** : retour de test très informatif — à ce ratio (quasiment
  le bord haut), le **haut du modèle est rogné par le bord du slot**, et la partie visible restante paraît
  quand même basse. Ça révèle que le modèle s'étend à la fois au-dessus et en dessous de son point d'ancrage
  (pas uniquement vers le bas comme supposé), donc ancrer pile au bord le fait déborder. Ratio remonté à
  0.25 (entre les deux extrêmes testés), combiné à une **réduction de la taille** des modèles
  (`SLOT_ENLARGE` 3→2, `DETAIL_ENLARGE` 7→5) pour laisser plus de marge avant qu'un bord ne rogne quoi que ce
  soit.
- **Non testé par Claude** — à confirmer en jeu.

### 4.21 Commande de debug temporaire pour le ratio d'ancrage 3D (2026-09-27)

Plusieurs rounds de devinette à l'aveugle sur le centrage vertical des modèles 3D n'ont pas convergé. Une
commande in-game a été demandée pour régler la valeur en direct plutôt que de continuer les
allers-retours capture d'écran/ajustement de code.

- **`/phantasmon debug iconanchor <ratio>`** (nombre décimal, ex. `0.4`) — modifie en direct le ratio
  d'ancrage vertical des modèles 3D du menu PC. S'applique **immédiatement** à un écran PC déjà ouvert (pas
  besoin de le refermer/rouvrir), puisque le rendu relit ce champ à chaque frame.
- **`/phantasmon debug iconanchor`** (sans argument) — affiche la valeur actuelle.
- `PhantasmonPcScreen.ICON_ANCHOR_RATIO` (constante `final`) est devenu `iconAnchorRatio` (champ statique
  modifiable), avec `setIconAnchorRatio(float)`/`getIconAnchorRatio()` publics.
- **Cette commande est temporaire** — dès que la valeur idéale est trouvée en jeu, elle sera
  supprimée (`PhantasmonCommands`) et le champ redeviendra une constante `final` avec cette valeur.

### 4.22 Ratio final trouvé, commande retirée, finitions du panneau de présentation (2026-09-27)

- **Ratio d'ancrage final** : `-0.1`, trouvé en jeu via la commande de debug. Champ
  redevenu une constante `final` (`ICON_ANCHOR_RATIO`), commande `/phantasmon debug iconanchor` supprimée.
- **Le modèle 3D peut désormais déborder de sa boîte** dans le panneau de présentation (plus de `scissor`
  autour de lui) — contrairement aux slots de la grille/équipe qui gardent le leur pour ne pas déborder sur
  les slots voisins.
- **Nom du Pokémon** : mis en majuscule automatiquement (les identifiants Cobblemon sont en minuscules, ex.
  "dialga" → "Dialga") et affiché en gras.
- **Indicateur chromatique** : le suffixe "*" dans le nom est retiré, remplacé par une **petite icône étoile**
  (nouvelle texture `star.png`, un pentagone doré généré en pixel art) affichée dans le coin supérieur droit
  de la zone du modèle 3D.
- **Non testé par Claude** — à confirmer en jeu.

### 4.23 Badges à droite, ratio 3D indépendant pour l'écran, icône d'objet réelle (2026-09-27)

- **Badges de type** : déplacés à l'extrémité droite de la ligne nom+type (avant : juste après le nom).
  Empaquetés depuis le bord droit vers l'intérieur (type secondaire collé au bord, primaire juste à gauche).
- **Ratio d'ancrage 3D désormais indépendant par contexte** : la grille/l'équipe gardent `-0.1`
  (`SLOT_ICON_ANCHOR_RATIO`), l'écran de présentation a sa propre valeur `-0.15`
  (`DETAIL_ICON_ANCHOR_RATIO`) — les proportions très différentes entre un petit slot et le grand écran de
  présentation justifient des réglages séparés plutôt qu'une seule constante partagée.
- **Icône réelle de l'objet tenu** : en plus du nom, une vraie icône d'objet Cobblemon s'affiche maintenant à
  côté (résolue via `BuiltInRegistries.ITEM` avec le namespace `cobblemon:`, exactement comme les
  espèces/capacités sont déjà résolues ailleurs dans ce fichier — pas une icône générique). Les icônes
  d'objets Minecraft se rendent toujours en 16×16 fixe ; mise à l'échelle ici via le pose stack pour
  correspondre à la hauteur de la police du nom de l'objet, comme demandé.
- **Non testé par Claude** — à confirmer en jeu, en particulier si les objets tenus utilisent bien le
  namespace `cobblemon:` (sinon l'icône restera absente, silencieusement, pour ces objets-là).

---

### 4.24 Talent/Objet/Capacités : sélecteurs au lieu de texte libre (2026-09-27)

- **Problème adressé** : un joueur ne connaît pas forcément l'id Cobblemon exact d'un talent, d'un objet ou
  d'une capacité — les champs `Talent`/`Objet tenu`/`Capacités ×4` de l'écran d'édition étaient de simples
  `EditBox` en texte libre. Ils deviennent des menus déroulants (même mécanisme que Nature/Type téra déjà en
  place).
- **Talent** : liste simple (pas de recherche, un Pokémon a au plus ~4 talents), chargée depuis les vraies
  données Cobblemon de l'espèce (`Species.getAbilities()` → `AbilityPool`, dédupliquée — le même talent peut
  apparaître à plusieurs priorités, ex. normal + caché). La valeur actuelle du Pokémon reste toujours
  sélectionnable même si elle n'apparaît pas dans la liste de l'espèce (mismatch de données).
- **Objet tenu** : menu déroulant avec **champ de recherche**, liste tous les objets `cobblemon:*` du
  registre d'objets (`BuiltInRegistries.ITEM`, filtré par namespace — mêmes conventions que la résolution
  d'icône d'objet du §4.23). Volontairement limité aux objets Cobblemon : le reste du code (stockage,
  résolution d'icône) suppose déjà qu'un id nu est toujours dans ce namespace.
- **Capacités (×4)** : menu déroulant avec **champ de recherche** par emplacement, liste toutes les capacités
  du jeu (`Moves.names()`). Une capacité déjà choisie dans un *autre* des 4 emplacements est automatiquement
  exclue de la liste de celui en cours d'édition — impossible d'avoir deux fois la même capacité.
- **Recherche** : pas un vrai `EditBox` — un simple buffer de texte (`searchQuery`) géré via
  `charTyped`/`keyPressed` (Retour arrière, Échap) pendant qu'un menu ITEM/MOVE est ouvert, pour rester
  cohérent avec le fait que le menu déroulant est déjà un overlay entièrement dessiné à la main plutôt qu'un
  vrai widget. Une ligne de recherche supplémentaire s'affiche au-dessus de la liste pour ces deux menus
  seulement (Talent/Nature/Type téra n'en ont pas besoin).
- **Changement de build.gradle** : ajout de `compileOnly "org.jetbrains.kotlin:kotlin-stdlib:2.0.21"`. Sans
  ça, `javac` refuse de compiler `for (PotentialAbility p : species.getAbilities())` avec
  `cannot access KMappedMarker` — l'API Cobblemon `AbilityPool` implémente `Iterable<T>` via une interface
  marqueur Kotlin, et `kotlin-stdlib` n'était présent qu'à l'exécution (fourni par `fabric-language-kotlin`,
  une dépendance de Cobblemon), jamais sur le classpath de compilation de ce projet. Aucun impact runtime :
  c'est une dépendance de compilation uniquement, `fabric-language-kotlin` reste la seule copie chargée en
  jeu.
- **Non testé par Claude** — `./gradlew build` passe (compilation + tests unitaires), mais tout le flux visuel
  (ouverture des menus, recherche, exclusion des doublons de capacités, sauvegarde) reste à valider en jeu.

---

### 4.25 Filtrage des objets « stratégiques » et noms localisés (2026-09-29)

- **Problème 1 — trop d'objets listés** : le menu déroulant « Objet tenu » listait tout objet
  `cobblemon:*`, y compris des blocs/objets utilitaires du mod (pas des objets de combat). Corrigé en
  filtrant sur la présence du data component `HeldItemEffectComponent` de Cobblemon
  (`CobblemonItemComponents.HELD_ITEM_EFFECT`, lu via `Item.components()`) — c'est exactement le
  composant que le moteur de combat de Cobblemon lit pour savoir qu'un objet a un effet en combat
  (Leftovers, Choice Band, Vive-Poteau, baies, etc.) ; un bloc/objet utilitaire ne le porte jamais. Cette
  logique vit dans une nouvelle classe partagée, `CobblemonHeldItems` (paquet `pokemon`, côté client),
  utilisée à la fois par le sélecteur d'édition et par l'affichage en lecture seule
  (`PhantasmonPcScreen.resolveHeldItemStack`, qui utilisait auparavant `BuiltInRegistries.ITEM` +
  namespace `cobblemon:` directement).
  - Clé de stockage changée : l'id **Showdown** de l'objet (`HeldItemEffectComponent.showdownId`, ex.
    `leftovers`) plutôt que le chemin d'id d'enregistrement Minecraft de l'objet (qui peut différer, ex.
    `choice_band` avec underscore) — cohérent avec le format déjà produit par l'import Showdown pour
    `data.heldItem`.
- **Problème 2 — ids en anglais peu lisibles** : les menus Talent/Objet/Capacités affichaient l'id brut
  Cobblemon (ex. `stance-change`, `leftovers`). Ils affichent maintenant le **nom localisé réel** — pour
  les talents, `AbilityTemplate.getDisplayName()` (capturé une fois par espèce dans `init()` avec l'id,
  car le talent lui-même n'est pas conservé) ; pour les objets, le nom d'objet vanilla localisé
  (`Item.getDescription()`, la même API que pour n'importe quel objet Minecraft) ; pour les capacités,
  `MoveTemplate.getDisplayName()`. Ces trois-là respectent automatiquement la langue du client (repli sur
  l'anglais si aucune traduction FR n'existe pour cette clé côté Cobblemon) — l'id brut reste stocké/utilisé
  en interne, seul l'affichage change. La recherche (Objet/Capacités) filtre maintenant sur l'id **ou** le
  nom affiché, pour retrouver un objet aussi bien en tapant son id anglais que son nom localisé.
- **Non testé par Claude** — à confirmer en jeu : que le filtre `HeldItemEffectComponent` exclut bien
  les objets non-stratégiques attendus sans exclure un vrai objet de combat par erreur, et que les noms
  affichés sont corrects en jeu.
- **⚠️ Correction** : les deux points ci-dessus se sont révélés faux à l'usage — voir §4.26.

---

### 4.26 Correctifs suite au test en jeu : plus aucun objet trouvé, talents non traduits (2026-09-29)

- **Objets — le filtre `HeldItemEffectComponent` du §4.25 ne renvoyait rien du tout** (testé en jeu, en
  français comme en anglais). Ce composant n'est en fait pas posé comme composant par défaut sur les
  `Item` (`Item.components()` renvoyait toujours `null` pour lui) — mauvaise piste. La vraie source de
  vérité, trouvée en décompilant le jar Cobblemon : le tag d'objet vanilla **`#cobblemon:held/is_held_item`**
  — c'est la liste que Cobblemon lui-même maintient pour distinguer un objet de combat réel (Leftovers,
  Choice Band, baies, etc.) d'un objet utilitaire. `CobblemonHeldItems` (paquet `pokemon`) a été réécrite
  pour lire ce tag via `Registry.getTagOrEmpty(TagKey<Item>)` plutôt que le data component. Au passage, la
  clé de stockage revient au chemin d'id Minecraft de l'objet (ex. `choice_band`, avec underscore) — pas un
  id "Showdown" séparé comme tenté au §4.25, qui n'existait nulle part ailleurs dans le code : c'est
  exactement le format que `CobblemonIdentifiers.slugUnderscore` produit déjà pour `data.heldItem` à
  l'import Showdown, donc les deux chemins (import Showdown / sélection manuelle dans l'éditeur) restent
  cohérents entre eux.
- **Talents affichés sous forme `cobblemon.ability.<id>`** : `AbilityTemplate.getDisplayName()` ne renvoie
  pas un nom résolu mais la **clé de traduction brute** (confirmé par décompilation + par ce qui s'affichait
  à l'écran). Corrigé en enveloppant cette clé dans `Component.translatable(...).getString()` avant de
  l'afficher — exactement ce que Minecraft fait pour n'importe quelle traduction. Les capacités
  (`MoveTemplate.getDisplayName()`) n'avaient pas ce problème : cette méthode-là renvoie directement un
  `Component` déjà traduit, pas une clé brute — d'où le test en jeu confirmant que les capacités
  fonctionnaient bien dès le premier essai.
- **Non testé par Claude** — à confirmer en jeu : la liste d'objets n'est plus vide et ne contient
  que des objets de combat réels, et les talents s'affichent maintenant en toutes lettres.

---

### 4.27 Couverture de la liste d'objets + traduction des talents oubliée dans le panneau de détail (2026-09-29)

- **Objets manquants signalés (Énergie Basique, Méga-Gemmes/pierres Méga, Cristaux Z)** : vérifié par
  décompilation du registre d'objets Cobblemon 1.8.1 — **aucun de ces trois n'existe comme objet dans cette
  version de Cobblemon** (pas de Méga-Évolution, pas de capacités Z implémentées). Ce n'est donc pas un bug
  de filtrage de notre côté : le tag `#cobblemon:held/is_held_item` utilisé depuis le §4.26 est la liste
  exhaustive que Cobblemon lui-même expose. En revanche, les **Gemmes de type** (Gemme Feu, Gemme Eau, etc. —
  18 objets, `cobblemon:fire_gem` et consorts) existent bel et bien et sont bien listées dans ce tag via une
  référence imbriquée (`#cobblemon:type_gems`), tout comme les graines de terrain (`#cobblemon:held/terrain_seeds`
  — Graine Électrique, etc.). Comme le picker était entièrement vide au moment du test précédent (§4.26, avant
  correction), elles n'ont pas pu être vues non plus — elles devraient maintenant apparaître avec le reste. Si
  jamais Cobblemon ajoute la Méga-Évolution/les capacités Z dans une future version, il suffira de mettre à
  jour la version de Cobblemon utilisée : `CobblemonHeldItems` suit automatiquement ce tag, aucun changement de
  code nécessaire.
- **Talent toujours en `cobblemon.ability.<id>` dans le panneau de détail (lecture seule)** : le §4.26 n'avait
  corrigé la traduction que dans le formulaire d'édition. Le panneau d'affichage du Pokémon sélectionné
  (`PhantasmonPcScreen`) construisait encore la ligne Talent directement depuis `dto.ability()` brut. Même
  correctif appliqué ici : nouvelle méthode `abilityLabel(String)` qui résout l'`AbilityTemplate` via
  `Abilities.get(id)` puis traduit sa clé brute avec `Component.translatable(...)`, à l'identique de ce qui se
  fait déjà pour les capacités dans ce même panneau (`Moves.INSTANCE.getByName` + `MoveTemplate.getDisplayName()`,
  qui lui renvoie directement un `Component` déjà traduit).
- **Non testé par Claude** — à confirmer en jeu : le talent s'affiche bien traduit sur l'écran de détail, et
  les Gemmes/graines apparaissent désormais dans le sélecteur d'objet.

---

### 4.28 Recherche Objet/Capacité moins stricte : mots-clés dans n'importe quel ordre (2026-09-29)

- **Problème** : la recherche des menus Objet/Capacités utilisait un simple `String.contains(query)` sur la
  chaîne entière — il fallait donc taper le nom exact dans le bon ordre. Exemple concret : l'objet
  s'appelle « Energy Booster » (l'ordre réel du nom anglais), donc taper « Booster Energy » (l'ordre le plus
  naturel en français) ne trouvait rien.
- **Correctif** : nouvelle méthode `matchesSearch(id, displayName)` — la requête est découpée en mots
  (séparés par des espaces), et chaque mot doit apparaître *quelque part* dans « id + nom affiché », dans
  n'importe quel ordre. Donc « Booster Energy », « Energy Booster » ou juste « Boo » trouvent tous le même
  objet. S'applique aux deux seuls menus qui ont une recherche (Objet, Capacités) — Talent/Nature/Type téra
  n'en ont pas besoin (listes courtes).
- **Non testé par Claude** — à confirmer en jeu.

---

### 4.29 Nature/nom/objet non traduits dans le panneau de détail ; confirmation objets manquants (2026-09-29)

- **Nature non traduite** : même bug que les talents (§4.26/§4.27) — `Nature.getDisplayName()` (Cobblemon)
  renvoie aussi la clé de traduction brute, pas le texte résolu. Corrigé une fois pour toutes dans
  `NatureModifiers.displayName(String)` (nouvelle méthode partagée, paquet `pokemon`), qui résout la
  `Nature` via `Natures.getNature(id)` puis traduit sa clé — utilisée à la fois par le panneau de détail
  (`natureLabel`) et par le menu déroulant Nature de l'éditeur (`natureOptionLabel`), qui avaient chacun leur
  propre `capitalize(natureId)` avant.
- **Nom du Pokémon non traduit dans le panneau de détail** : affichait l'id brut capitalisé (ex. "Dialga" ça
  tombait bien en anglais, mais un nom moins évident resterait faux). Utilise maintenant
  `Species.getTranslatedName()` (Cobblemon) quand l'espèce se résout, avec repli sur l'id capitalisé sinon.
  Le suffixe de forme entre parenthèses (ex. « (mega-x) ») reste tel quel — Cobblemon n'expose pas de nom
  traduit par forme aussi simplement que par espèce.
- **Nom de l'objet tenu non traduit dans le panneau de détail** : l'icône à côté était déjà la bonne (réelle,
  résolue), mais le texte à côté restait l'id brut. Corrigé en utilisant `ItemStack.getHoverName()` une fois
  l'objet résolu (repli sur l'id brut si l'objet ne résout pas).
- **Méga-Gemmes / Cristaux Z / Energy Booster toujours absents — confirmé, ce n'est pas un bug** : nouvelle
  vérification par décompilation, cette fois sur la totalité des ~750 champs statiques de `CobblemonItems`
  (pas seulement ceux de type `CobblemonItem`) : aucune trace de Méga-Pierre, Cristal Z ou Energy Booster,
  sous quelque nom que ce soit. Point notable : le talent Vigueur (Protosynthesis) existe et sa description
  mentionne bien l'Energy Booster comme déclencheur possible (texte copié depuis les jeux officiels), mais
  l'objet lui-même n'a jamais été implémenté dans cette version de Cobblemon (1.8.1, id Modrinth `gBW3vLC7`
  épinglé dans `gradle.properties`) — c'est une limite connue de Cobblemon (pas de Méga-Évolution ni de
  capacités Z à ce jour), pas quelque chose que `CobblemonHeldItems`/le tag `is_held_item` filtrerait par
  erreur. Si une version plus récente de Cobblemon les ajoute un jour, ils apparaîtront automatiquement dans
  le sélecteur sans changement de code (le tag est suivi dynamiquement) — seule une mise à jour de
  `cobblemon_version` dans `gradle.properties` serait nécessaire, à décider le moment venu (ça
  touche la compatibilité de version Minecraft/Cobblemon globale du mod, pas juste ce menu).
- **Non testé par Claude** — à confirmer en jeu pour les 3 traductions.

---

### 4.30 Premier test multijoueur réel : URL du backend pointée sur la machine dev (2026-09-29)

- **Contexte** : premier vrai test à deux clients. Setup actuel (temporaire, pas propre — assumé) :
  machine dev (`192.0.2.10` en IP Tailscale) fait tourner le backend + Postgres + un client
  Minecraft (`MystAria_`) ; machine "production-server" (`192.0.2.30`, tunnel SSH/Tailscale, voir
  `Phantasmon-Backend/Documentation/SERVER_AGENT_BRIEFING.md`) fait tourner un 2e client Minecraft
  (`TestPlayer2`) et possède elle aussi les repos + un service NSSM pour le backend, **mais ce backend-là
  n'est volontairement pas utilisé pour l'instant** — les deux clients doivent parler au même backend
  (celui de la machine dev) pour partager les mêmes joueurs/échanges/présence.
- **`BackendConfig.BASE_URL`** changé de `http://localhost:8080` vers `http://192.0.2.10:8080` —
  sinon le client tournant sur la machine serveur aurait tenté de parler à *son propre* localhost (donc
  au backend NSSM, avec une base Postgres complètement séparée), rendant tout partage de données
  impossible entre les deux joueurs. Toujours une seule constante en dur (pas encore configurable côté
  utilisateur — noté comme limitation connue dans le fichier lui-même), donc à réviser avant tout vrai
  déploiement.
- **Connexion entre les deux clients** : pas de serveur dédié buildé exprès (inutile et long à
  maintenir en synchro avec les ~230 mods du modpack) — un simple **"Ouvrir au LAN"** depuis une partie
  solo sur le modpack `Cobblemon Academy 2.0` suffit, le serveur intégré tournant déjà avec tous les
  mods nécessaires. L'autre client se connecte en direct via l'IP Tailscale de l'hôte + le port annoncé
  dans le chat (la découverte automatique "Parties locales" ne fonctionne **pas** à travers Tailscale,
  qui ne relaie pas le broadcast UDP du LAN — connexion directe uniquement).
- **Déploiement** : `scripts/deploy-to-prod-server.sh` build une seule fois puis copie le jar dans les
  deux dossiers `mods/` (local `Cobblemon Academy 2.0`, serveur `Cobblemon Academy 2.0 - Copie`),
  nettoyant l'ancien jar à chaque fois. Un redémarrage du jeu déjà lancé est nécessaire pour charger le
  nouveau jar.
- **Non testé par Claude** — à confirmer en jeu : connexion effective entre les deux comptes,
  visibilité mutuelle des Ghost Pokémon, échanges.

---

### 4.31 Bug réel trouvé au 1er test : le sendout ne se propage pas à l'autre joueur (2026-09-29)

- **Symptôme observé en jeu** : après `/phantasmon sendout`, le log backend affiche
  `broadcasting to 0 group member(s) + self` — l'autre joueur, pourtant dans le même monde, ne voit rien.
- **Cause réelle, confirmée par les logs** : les deux joueurs rejoignent avec un `server_fingerprint`
  différent. Celui qui héberge la partie (`Minecraft.isLocalServer() == true`, c'est lui qui a fait
  "Ouvrir au LAN") calcule toujours `"singleplayer"` ; celui qui se connecte en tant qu'invité calcule un
  hash de l'adresse tapée pour se connecter (`Minecraft.getCurrentServer().ip`, ici l'IP Tailscale de
  l'hôte). Ces deux valeurs ne peuvent **jamais** coïncider, même si les deux joueurs sont bel et bien
  dans la même session — `PresenceService` les place donc dans deux groupes différents.
- **Ce n'est pas un bug de "vraie prod"** : sur un vrai serveur dédié, personne n'est "l'hôte local" —
  tous les joueurs se connectent de la même façon et calculent donc le même hash. Ce problème est
  spécifiquement un artefact de la méthode de test choisie ("Ouvrir au LAN" pour éviter de monter un
  serveur dédié avec les ~230 mods du modpack, jugé trop long).
- **Solution temporaire de test** : nouvelle commande `/phantasmon debug fingerprint <valeur>` — force
  manuellement le `server_fingerprint` envoyé au backend à une valeur choisie, identique sur les deux
  clients, au lieu de la valeur calculée automatiquement. `/phantasmon debug fingerprint` sans argument
  retire l'override. **Même logique que l'ancienne commande de debug `iconanchor`** (§4.21/§4.22) : un
  hook temporaire pour débloquer un test, pas une vraie fonctionnalité, à retirer une fois les tests
  multijoueur terminés.
- **⚠️ Important pour la suite du test** : l'override ne s'applique qu'au **prochain** envoi de
  `JoinServerGroup`, qui n'a lieu qu'une fois par connexion. Comme les deux joueurs étaient déjà connectés
  avec le mauvais fingerprint au moment où ce correctif arrive, il faut, dans l'ordre : 1) chaque joueur
  tape `/phantasmon debug fingerprint memetest` (la **même** valeur des deux côtés), 2) **quitter le monde
  et le rejoindre** (pas juste re-taper `/phantasmon login`, qui ne fait rien si déjà connecté) pour
  déclencher un nouveau cycle de connexion qui enverra le fingerprint forcé.
- **Non testé par Claude** — correctif écrit et déployé (build+tests verts) suite au retour de test, mais
  pas encore confirmé en jeu.
- **Mise à jour (2026-09-29) — override persisté sur disque** : il a été demandé que la valeur forcée
  s'applique automatiquement après chaque login, sans avoir à retaper la commande à chaque reconnexion.
  L'override est maintenant écrit dans un simple fichier texte du dossier de config du mod
  (`config/phantasmon-fingerprint-override.txt`, une valeur brute, pas de JSON — c'est un réglage de test
  jetable, pas un vrai paramètre utilisateur) et relu au lancement du jeu. Reste **entièrement opt-in** :
  rien n'est jamais écrit tant que la commande n'a pas été tapée au moins une fois, et
  `/phantasmon debug fingerprint` sans argument efface à la fois la valeur en mémoire et le fichier,
  remettant le calcul normal en place pour de bon. Il faut donc toujours taper la commande une première
  fois sur chaque client (avec la même valeur des deux côtés) — c'est seulement les fois *suivantes*
  (relance du jeu, reconnexion) qui deviennent automatiques.

---

### 4.32 Raccourcis clavier PC/sendout, et sendout simplifié (2026-09-29)

- **Contexte** : suite au retour sur la lourdeur des UUID en trade, deux améliorations
  d'ergonomie indépendantes du sujet trade lui-même.
- **`/phantasmon sendout` ne prend plus d'UUID** — il sort systématiquement le Pokémon actuellement à
  l'**emplacement 1 de l'équipe** (`PokemonCommandHandler.sendOutTeamLead`). Pour sortir un autre
  Pokémon, il faut d'abord `/phantasmon pokemon team set <uuid> 1`. Message dédié
  (`phantasmon.ghost.error.no_team_lead`) si l'emplacement 1 est vide.
- **Deux nouveaux raccourcis clavier** (`PhantasmonKeybinds`, nouvelle classe) : un pour ouvrir le PC
  (touche P par défaut), un pour le sendout équipe (touche O par défaut) — les deux apparaissent dans
  Options > Contrôles sous la catégorie "Phantasmon" et sont librement rebindables. Réutilisent le même
  code que les commandes chat correspondantes (`PokemonCommandHandler.openPc()`/`sendOutTeamLead(...)`,
  nouvelles surcharges sans `FabricClientCommandSource` puisqu'un raccourci clavier n'a pas de contexte
  de commande — le retour se fait directement dans le chat).
- **Persistance des touches assignées entre sessions et mises à jour du mod** : c'est du comportement
  Minecraft natif, rien codé spécifiquement — tant que les identifiants (`key.phantasmon.open_pc`,
  `key.phantasmon.sendout`) ne changent pas d'une version à l'autre, Minecraft retrouve et réapplique
  tout seul la touche choisie par le joueur via `options.txt`, exactement comme pour n'importe quel autre
  mod avec des raccourcis.
- **Piste explorée puis écartée pour le "Ghost Trade" dans la roue Cobblemon (touche R)** : Cobblemon
  n'expose aucune API pour ajouter une option à sa roue d'interaction joueur — c'est un enum Java fermé
  (`PlayerInteractOptionsPacket.Options`) rempli côté serveur Cobblemon, jamais extensible par un autre
  mod. L'ajouter de force nécessiterait un Mixin dans les classes internes de Cobblemon
  (`InteractWheelGuiFactoryKt`/`InteractWheelGUI`) — techniquement possible (vérifié par décompilation)
  mais fragile (peut casser silencieusement à chaque mise à jour de Cobblemon) et ce serait le tout
  premier Mixin de ce mod. **Idée mise de côté, intéressante, mais pas implémentée** — le
  raccourci clavier dédié ci-dessus est le choix retenu pour l'instant à la place d'une option dans la
  roue Cobblemon. Le vrai menu "Ghost Trade" (interface où les deux joueurs choisissent leurs Pokémon et
  valident ensemble) reste à concevoir — c'est une fonctionnalité bien plus grosse qu'un raccourci
  (négociation en temps réel entre deux clients via WebSocket), pas encore commencée.
- Build + tests verts, déployé sur les deux machines.
- **Non testé par Claude** — à confirmer en jeu.
- **Mise à jour (2026-09-29) — sendout devient un toggle** : après test, il a été demandé que
  `/phantasmon sendout` (commande **et** touche) bascule entre sortir et rappeler, plutôt que de
  toujours sortir. Nouveau `PhantasmonCommands.toggleSendOut(...)` (public static, partagé par la
  commande et la touche) : si un Ghost est déjà dehors (`GhostSession.hasActiveGhost()`), rappelle ;
  sinon, sort le Pokémon de l'emplacement 1 comme avant. Aucun changement côté `/phantasmon recall`
  (reste disponible séparément).
- **Touche "trade" absente — clarification** : ce n'est pas un oubli/bug, elle n'a jamais été
  implémentée. Le message précédent mentionnait vouloir « un raccourci clavier indépendant » pour
  Ghost Trade à la place d'une option dans la roue Cobblemon, mais seuls les raccourcis PC et sendout
  ont été codés à ce stade — le vrai menu Ghost Trade (choix des Pokémon + validation à deux) n'existe
  pas encore, donc une touche pour l'ouvrir n'aurait rien à ouvrir pour l'instant.

### 4.33 Écran d'échange en direct (2026-10-02)

Recréation de la maquette fournie (`Documentation/ecran_echange/` : `SPEC_ECRAN_ECHANGE.md`,
`phantasmon_trade_ui.html`, captures de référence et `measures.json`), rendue fonctionnelle de bout en
bout. Les deux joueurs voient l'équipe de l'autre, choisissent chacun leur offre, se déclarent prêts, et
l'échange s'exécute quand les deux le sont.

**Lancer un échange** (choix : invitation + touche) :
- `/phantasmon trade invite <pseudo>` — les pseudos sont auto-complétés depuis la liste des joueurs du
  serveur (plus aucun UUID à taper, c'était le point « très chiant » du test du 2026-09-29) ;
- ou la touche **G** (« Échanger avec le joueur visé », modifiable dans Options → Commandes → Phantasmon)
  en visant l'autre joueur ;
- l'invité reçoit un message avec **[Accepter]** / **[Refuser]** cliquables (équivalents :
  `/phantasmon trade join` / `/phantasmon trade decline`). L'invitation expire après 60 s.
- L'écran s'ouvre chez les deux joueurs dès l'acceptation. Le premier Pokémon de l'équipe est proposé
  par défaut (spec §7.1).

**Dans l'écran** :
- clic sur un slot du rail **gauche** = changer son offre ; le rail **droit** est en lecture seule
  (choix retenu) — la fiche droite montre toujours l'offre actuelle du partenaire, mise à jour en
  direct, et son slot passe en style « sélectionné » ;
- **⇄ ÉCHANGER** → « PRÊT ✓ » (re-cliquer retire l'accord). Tout changement d'offre, d'un côté ou de
  l'autre, remet les deux joueurs à « non prêt » (règle appliquée par le backend) ;
- quand les deux sont prêts, le backend exécute l'échange puis la fenêtre « ÉCHANGE EN COURS » s'ouvre
  (sur confirmation du serveur, pas en simulation comme dans la maquette) ; **FERMER** ferme l'écran ;
- **QUITTER** ou **Échap** ouvrent la confirmation « QUITTER L'ÉCHANGE ? » ; confirmer annule l'échange
  pour les deux (l'autre joueur voit son écran se fermer avec un message dans le chat).
- Le Pokémon reçu prend **l'emplacement d'équipe** du Pokémon donné (choix retenu, comme un échange
  Cobblemon). Si l'un des deux était sorti en Ghost, il est rappelé automatiquement.

**Écarts assumés par rapport à la maquette** (fonctionnellement nécessaires dans un vrai échange) :
- un « PRÊT ✓ » vert apparaît à gauche du nom du partenaire quand il est prêt (la maquette simule le
  partenaire et n'en a pas besoin) ;
- le pied de page affiche à gauche, seulement quand c'est utile, une ligne d'état (« En attente de X… »,
  « X est prêt. », ou l'erreur traduite renvoyée par le backend) ;
- textes des pieds de rail : « Cliquez sur un Pokémon pour le proposer » à gauche, « Offre de X en
  surbrillance » à droite (le texte « pour l'examiner » de la maquette ne correspond plus au
  comportement, le rail droit n'étant pas cliquable) ;
- la Poké Ball de la fenêtre d'échange fait son aller-retour de 180 px **centré** sur la bande (dans la
  maquette elle partait du centre et chevauchait le nom de droite).

**Implémentation** :
- `gui/PhantasmonTradeScreen` dessine tout dans l'espace **1600×900 px de la maquette**, avec les cotes
  Z01–Z29 de la spec utilisées telles quelles, puis applique une seule échelle `s/2`
  (`s = min(1, largeur/800, hauteur/450)`, spec §2) : à 1080p en échelle GUI 2, 1 px maquette = 1 pixel
  écran. Textes en échelle entière (×2 pour les titres 16 px, ×1 sinon) pour rester nets.
- Textures générées par `scripts/generate_trade_textures.py` (Pillow, valeurs CSS exactes de la maquette)
  dans `textures/gui/trade/` : fond, rails, fiches, en-têtes joueur, viewport (halo + vignettage +
  disque quadrillé), fenêtre modale, ombre sous le modèle. Les dégradés sont générés en demi-résolution
  avec `"blur": true` (filtrage bilinéaire, pas de « dallage » — cf. §4.13). Relancer le script après
  toute retouche de couleur.
- **Piège de rendu évité** : en 1.21.1, `fill`/`drawString` sont différés alors que `blit` dessine
  immédiatement — une texture dessinée après un remplissage finissait *sous* lui. Chaque blit de l'écran
  fait d'abord un `flush()`, ce qui garantit que l'ordre du code = l'ordre visuel. Les fenêtres modales
  sont dessinées à z=2000, au-dessus des icônes d'objet et des modèles 3D.
- Le rendu des modèles 3D (`drawProfilePokemon` par réflexion) et des icônes d'objet a été extrait de
  `PhantasmonPcScreen` dans `gui/PokemonGuiRendering`, partagé par les deux écrans (aucun changement de
  comportement pour le PC).
- `trade/LiveTradeController` (commandes, touche, messages WebSocket, ouverture différée de l'écran au
  tick suivant — même piège de fermeture du chat que pour le PC, §4.6) et `trade/LiveTradeState`
  (miroir de l'état envoyé par le serveur, logique pure testée par `LiveTradeStateTest`). Tout passe par
  le WebSocket de présence existant (`GhostSession`), aucune seconde connexion. Le client n'applique
  **jamais** un changement d'offre/prêt localement : il attend l'écho du serveur.
- Sexe affiché : `data.gender` (`M`/`F`, écrit par l'import Showdown), sinon déduit du ratio de l'espèce
  (espèces asexuées / mono-genre) — jamais deviné pour une espèce mixte (`pokemon/PokemonGender`, testé).
  Il n'existe pas encore de champ « sexe » dans l'éditeur du PC.
- Backend : protocole WebSocket `Trade*` documenté dans `PHANTASMON_API_REFERENCE.md` (section
  « Échange en direct ») ; correction au passage du bug qui rendait impossible la suppression d'un
  Pokémon déjà échangé (migration `V7`, voir `PHANTASMON_DB_SCHEMA.md` §5.5).
- Le flux par commandes `/phantasmon trade propose|accept|cancel|view|list` reste disponible tel quel.

**Test manuel (2 comptes, comme le 2026-09-29)** :
1. Relancer le backend (applique la migration `V7`), déployer le nouveau jar sur les deux machines.
2. Les deux joueurs se connectent (auto-login) et ont au moins un Pokémon dans l'équipe.
3. Joueur A : `/phantasmon trade invite <B>` (ou G en visant B) → B clique **[Accepter]**.
4. Vérifier : les deux écrans s'ouvrent, chaque fiche gauche montre son propre 1er Pokémon, chaque fiche
   droite celui de l'autre ; changer d'offre côté A met à jour la fiche droite de B.
5. A clique ÉCHANGER → « PRÊT ✓ » chez A, « PRÊT ✓ » vert à côté du nom de A chez B ; A change d'offre →
   les deux repassent à « ⇄ ÉCHANGER ».
6. Les deux prêts → fenêtre « ÉCHANGE EN COURS » chez les deux, puis `/phantasmon pc` : le Pokémon reçu
   est au même emplacement d'équipe que celui donné.
7. Nouvel échange puis QUITTER (ou Échap) → confirmation → QUITTER : l'écran de l'autre se ferme avec
   « A a quitté l'échange ».
8. Critères visuels de la spec §10 : comparer une capture 1080p / échelle GUI 2 avec
   `Documentation/ecran_echange/reference/ref_01_ecran.png`, puis essayer les échelles GUI 1 à 4 et une
   fenêtre 1280×720.

- Build + tests verts (client 40 tests dont 11 nouveaux, backend 110 dont 16 nouveaux).
- **Non testé visuellement par Claude** (aucun affichage du jeu ici) — à confirmer en jeu. Points
  les plus incertains : taille/ancrage des modèles 3D dans les slots et la fiche
  (`SLOT_MODEL_SCALE`/`CARD_MODEL_SCALE`/`*_MODEL_ANCHOR` en tête de `PhantasmonTradeScreen`, réglages
  empiriques comme pour le PC), rendu des glyphes ⇄ ♂ ♀ ★ ✓ (police de secours Unicode de Minecraft),
  et la Poké Ball animée.

### 4.34 Écran d'échange — retours du premier test à deux comptes (2026-10-02)

Échange réussi entre les deux comptes de test. Corrections demandées :
- **Fenêtre « ÉCHANGE EN COURS » infinie** : la Poké Ball fait maintenant 2 allers-retours (3,6 s), la
  fenêtre passe en « ÉCHANGE TERMINÉ » (« X a été échangé contre Y ! »), puis l'écran se ferme tout seul
  ~1,8 s plus tard. FERMER / Échap ferment immédiatement.
- **Menu réduit à 80 %** de sa taille précédente (`MENU_SCALE`), toujours centré ; le jeu (flouté) est
  visible autour au lieu du fond opaque plein écran.
- **Lisibilité** : toutes les valeurs de la fiche (objet, nature, talent, capacités, IV/EV, total) passent
  en taille ×2 (`VALUE_SCALE`), ainsi que le niveau, le bouton ÉCHANGER, la ligne d'état du pied de page
  et les textes des fenêtres. Les cases sont redistribuées sur toute la hauteur pour occuper l'espace vide
  sous capacités et IV/EV (lignes de capacités de 68 px, lignes de stats de 36 px).
- **Type à côté de chaque capacité** (badge Cobblemon à droite du nom). Seuls autres ajouts, jugés utiles
  et non superflus : le bonus/malus de la nature à côté de son nom (« +Atk / -SpA »), et le libellé de la
  stat augmentée en rouge / diminuée en bleu dans IV/EV.
- **Modèles 3D de l'équipe ×1,5** ; nom du Pokémon descendu dans le slot pour leur laisser la place.
- **Modèles trop hauts** : l'ancre est maintenant calculée depuis le centre de la zone
  (`modelAnchorY`, reste centré si l'échelle change) + un décalage vers le bas (20 px équipe, 40 px fiche).
  La capture annoncée n'est pas arrivée dans la conversation, donc ce décalage est estimé :
  **commande temporaire** `/phantasmon debug tradeoffset slot <px>` / `card <px>` pour l'ajuster en direct
  (valeurs plus grandes = plus bas), à retirer une fois les bonnes valeurs figées dans le code.
- **Non testé visuellement par Claude.**

### 4.35 PC refait avec la DA de l'écran d'échange (2026-10-02)

Retour : le PC était bien organisé mais « cheap » à côté de l'écran d'échange. Il est reconstruit sur la
même base graphique :
- **Socle commun** `gui/PhantasmonCanvasScreen` : tout ce qui était générique dans l'écran d'échange
  (canevas 1600×900 à 80 % centré, textures, couleurs, textes à échelle entière, rails, slots, fiche
  Pokémon complète, boutons, pied de page, fenêtres modales, piège `flush()` avant chaque blit) en a été
  extrait tel quel. `PhantasmonTradeScreen` en hérite **sans changement de rendu ni de comportement**.
- **Disposition du PC** : rail **Équipe** à gauche (identique au rail d'échange), **fiche Pokémon** au
  centre (identique à celle de l'échange, plus le type de Puissance Cachée à côté du Téracristal, déjà
  présent dans l'ancien PC), **grille 6×5 de la boîte** à droite avec ◀ BOÎTE n / 16 ▶. En-tête : « PC ·
  joueur » à gauche, **IMPORTER** au centre (à la place d'ÉCHANGER — import Showdown depuis le
  presse-papiers), compteurs PC/équipe à droite. Pied de page : ligne d'état (chargement, erreurs,
  confirmation d'import, sinon aide) et **ÉDITER / SUPPRIMER** quand un Pokémon est sélectionné.
- **Comportement conservé** : clic = sélection, glisser-déposer entre n'importe quels slots (équipe ou PC)
  = déplacement ou échange de place (règle backend inchangée), ÉDITER ouvre l'éditeur existant.
- **Ajouts** : la sélection suit le Pokémon (plus le slot) quand on change de boîte ; le modèle 3D suit la
  souris pendant un glisser-déposer ; molette / flèches ← → / ◀ ▶ changent de boîte, **y compris pendant un
  glisser-déposer** (on peut donc déposer un Pokémon dans une autre boîte) ; **SUPPRIMER demande
  confirmation** (fenêtre identique à « Quitter l'échange ? », touche Suppr aussi).
- Taille des modèles dans la grille : même réglage que les slots d'équipe (centrage confirmé), réduit au
  prorata de la zone plus petite (`GRID_SLOT`).
- L'éditeur (`PhantasmonPcEditScreen`) n'a **pas** encore été refait dans cette DA — prochaine étape
  possible.
- Build vert. **Non testé visuellement par Claude.**
- **Retours sur capture (2026-10-02), corrigés dans le socle commun (profite aussi à l'écran d'échange)** :
  - *Arêtes manquantes / slots mal délimités* : le canevas est rendu à ~0,8-1 pixel écran par pixel de
    maquette, donc un trait de 1 px tombait parfois entre deux pixels et disparaissait. Tous les traits
    (cadres, séparateurs, bordures de slots et de badges, lueurs) passent par `outline()`/`hairline()`,
    qui garantit au moins 1 pixel écran.
  - *Textes pixelisés* : la taille de police est maintenant calée sur un nombre entier de pixels écran et
    la position sur la grille de pixels (`snapTextScale`, `drawText`) — les petits textes restent nets.
  - *Boutons ÉDITER / SUPPRIMER* (et ceux de la confirmation) agrandis, libellés en taille ×2.
  - *Nature* : « +Spe » (rouge) / « -SpA » (bleu) à la même taille que la valeur.
  - *Types* : palette **officielle** des jeux actuels (Écarlate/Violet, Pokémon HOME, reprise par
    Bulbapedia) au lieu des couleurs de Cobblemon, pour les types du Pokémon, des capacités, Téracristal
    et P. cachée (`OFFICIAL_TYPE_COLORS`). Badges de types du Pokémon et des capacités en taille ×2 ; le
    type de chaque capacité est sous son nom.

### 4.36 Finitions PC + éditeur refait dans la même DA (2026-10-02)

- **Texte gras qui débordait** (niveau « Nv. 100 » hors de la fiche, texte des badges de type hors de
  leur cadre) : la police du modpack dessine le gras plus large que ce que Minecraft mesure. Niveau et
  badges passent en non-gras, et la mesure de tout texte gras garde une marge d'un pixel de police par
  caractère.
- **Modèles de la grille PC ×2.**
- **Éditeur (`PhantasmonPcEditScreen`) reconstruit sur `PhantasmonCanvasScreen`** :
  - à gauche, **la même fiche Pokémon que le PC, en aperçu en direct** (recalculée à chaque image depuis
    le formulaire : types, nature colorée, capacités et leurs types, IV/EV, P. cachée) ;
  - à droite, le formulaire en grandes cases : Surnom, Niveau, Chromatique (clic = bascule), Talent,
    Objet tenu, Nature (avec +/- colorés), Téracristal (« Type d'origine » = aucun type forcé), tableau
    IV / EV (un champ par stat, libellés colorés selon la nature, total EV en direct en rouge au-delà de
    510, Puissance Cachée recalculée en direct) et les 4 capacités (nom + badge de type) ;
  - listes déroulantes dans le même style (texte ×2, icônes d'objets, badges de types, recherche par
    mots pour objets et capacités, barre de défilement), dessinées au-dessus de tout ;
  - en-tête : IMPORTER (export Showdown du presse-papiers → remplit le formulaire, rien n'est enregistré)
    et indicateur « ● Modifications non enregistrées » ; pied de page : aide/erreurs + ANNULER /
    ENREGISTRER (vert quand il y a des modifications) ; au retour dans le PC, « Modifications
    enregistrées. » ;
  - clavier/souris : Tab / Maj+Tab entre les champs, Entrée = enregistrer, Ctrl+V, Ctrl+Retour arrière,
    flèches ↑↓ ou molette sur un nombre = ±1 (Maj : ±10), Échap ferme la liste / le champ / l'éditeur,
    avec **confirmation « Quitter sans enregistrer ? »** s'il y a des modifications ;
  - plus aucun widget vanilla (ils ne peuvent pas s'afficher dans le canevas mis à l'échelle) : champs et
    listes sont dessinés par l'écran lui-même. Règles métier inchangées (talents de l'espèce seulement,
    objets de combat seulement, pas de capacité en double, un seul PATCH à l'enregistrement).
- Build vert. **Non testé visuellement par Claude.**

### 4.37 Bouton ✕ du PC, modèles 3D des formes (2026-10-03)

- **Bouton ✕ rouge** en haut à droite du PC (bout de la plaque d'en-tête droite) pour le fermer.
- **Formes alternatives rendues avec le modèle de base** (Arceus Fée affiché en Arceus Normal, Ogerpon
  sans son masque, Motisma…) : Cobblemon choisit le modèle d'une forme via ses **aspects** (`fairy-plate`,
  `wellspring-mask`…), pas via son nom. On envoyait le nom de forme brut (`fairy`) — inconnu, donc forme
  de base. Corrigé dans `PokemonGuiRendering.resolveForm/formAspects` (correspondance tolérante nom /
  identifiant Showdown, ex. `wellspringtera` ↔ `Wellspring-Tera`), utilisé par les écrans (slots, fiche,
  types de la forme) **et** par le Ghost en jeu (`setForm` + aspects forcés). L'ancien
  `species.getFormByName` du Ghost renvoyait silencieusement la forme de base pour un nom inconnu.
- Build vert. **Non testé visuellement par Claude.**

### 4.38 Phase 9 — prototype du moteur de combat local (2026-10-03)

**Choix retenu** : interface de combat **native de Cobblemon** ; équipe active telle quelle (niveaux
stockés, règles Gen 9 de Cobblemon) ; lancement comme l'échange (commande + touche + [Accepter] dans le
chat) ; chrono **désactivé par défaut**, activable par l'un ou l'autre joueur pour les deux, puis plus
désactivable (comme Showdown) — 90 s, puis action par défaut automatique.

**Architecture retenue (CAD Partie 2 §9.1)** : le client hôte fait tourner **la pile de combat serveur de
Cobblemon elle-même** (`PokemonBattle` + Showdown via GraalJS + son interpréteur), sans rien réécrire :
- `battle/BattleThread` : tout le combat s'exécute sur un seul thread — le thread du serveur intégré s'il
  existe (solo / hôte LAN : Showdown y est déjà démarré et `BattleRegistry` déjà « tické »), sinon un thread
  privé qui démarre Showdown une fois (données d'espèces synchronisées + scripts JS du jar Cobblemon) et
  tick `BattleRegistry` toutes les 50 ms ;
- `battle/GhostBattlePokemonFactory` : un `Pokemon` Cobblemon jetable construit depuis les données du Ghost
  (forme et aspects, niveau, nature, talent, IV/EV, capacités, objet, sexe, Téra, surnom) — l'état de combat
  vit sur cette copie, le Ghost n'est jamais modifié (CAD Partie 1 §25) ;
- `battle/GhostBattleActor` : un joueur du combat ; son uuid = uuid Mojang (c'est ainsi que l'UI Cobblemon
  reconnaît « mon camp »), mais sans « joueur serveur », pour que le moteur n'envoie jamais rien par le
  serveur Minecraft ; tous ses paquets vont à un « puits » : l'UI Cobblemon locale ou (étape suivante) le
  relais backend vers l'autre joueur ;
- `battle/CobblemonPackets` : remet un paquet au gestionnaire client enregistré par Cobblemon pour ce
  paquet, comme s'il venait du serveur ; encode/décode avec le codec Cobblemon pour le relais ;
- `mixin/ClientCommonPacketListenerImplMixin` (premier Mixin du mod, sur une méthode vanilla ; un second,
  `DistributionUtilsMixin`, est arrivé au §4.39) :
  intercepte `BattleSelectActionsPacket` (le seul paquet que l'UI de combat renvoie : capacité, changement,
  abandon) pour un combat Ghost et le donne au moteur au lieu du serveur.

**Prototype à tester** : `/phantasmon debug battle` — ton équipe active contre une copie pilotée par l'IA
aléatoire de Cobblemon, entièrement en local, avec l'interface de combat Cobblemon. Chaque paquet passe par
un aller-retour encodage/décodage avant d'arriver à l'UI (valide d'avance le relais vers l'autre joueur).
À tester dans les deux cas : **monde solo** (chemin « serveur intégré ») et **en invité** sur une partie
LAN ou un serveur (chemin « client pur » : le premier lancement démarre Showdown, quelques secondes).
Commande temporaire, retirée quand les vrais combats seront livrés.

**Retours de test du prototype (2026-10-03)** — trois correctifs, puis combat complet validé
(attaques, changements, K.O., objets activés, dégâts cohérents, fin de combat, aucun bug vu) :
1. l'écran ne s'ouvrait pas : Cobblemon n'envoie `BattleInitializePacket` qu'à sa classe `PlayerBattleActor`
   (finale) — `GhostBattleActor` l'envoie lui-même juste avant l'équipe ;
2. aucun Pokémon actif : au départ Cobblemon ne remplit les emplacements actifs qu'à travers l'entité qu'il
   fait sortir dans le monde — `placeStartingPokemon` les remplit depuis la requête Showdown, ou à défaut avec
   les premiers de l'équipe (ordre Showdown sans aperçu d'équipe) ;
3. côté client pur, les délais d'animation tournent sur les `ServerTaskTracker` de Cobblemon — avancés par
   `BattleThread`.

**Mise en scène (sur demande)** : `battle/BattleVisuals` fait apparaître le Pokémon actif de chaque camp
devant son dresseur (entité client-only, orientée vers l'adversaire, à 3 blocs max sur la ligne entre les
deux joueurs), le remplace lors d'un changement, le retire au K.O. et en fin de combat. Piloté uniquement par
les paquets de combat reçus par ce client : l'hôte et l'autre joueur construisent la même scène, sans trafic
réseau en plus.

**Animations de sortie / rappel identiques à Cobblemon (2026-10-03)** : le rendu Cobblemon dessine ces effets
côté client à partir de données d'entité synchronisées (`BEAM_MODE` 1 = sortie, 3 = rappel ;
`PHASING_TARGET_ID` = dresseur d'où part / où revient la balle ; `SPAWN_DIRECTION`). `BattleVisuals` pose ces
mêmes valeurs sur nos entités locales avec les durées exactes de Cobblemon (lancer 0,5 s, sortie 1,5 s) : geste
du dresseur + son de lancer, rayon de sortie, puis cri et éclat chromatique (paquets Cobblemon remis à ses
propres gestionnaires) ; au changement et au K.O., rayon de rappel vers le dresseur puis sortie du suivant
une fois le rappel fini (ordre de Cobblemon pour un dresseur). Ordre décidé : animations
d'attaques en étape dédiée **après** le combat à deux joueurs (il faut réécrire côté client le lecteur de
chorégraphies d'attaque de Cobblemon, qui ne tourne que sur serveur).

- Build vert. **Non testé par Claude** (aucun jeu ici).

### 4.39 Phase 9 — combat à deux joueurs (2026-10-03)

Le moteur validé au §4.38 est maintenant branché sur le backend (voir la section « Combat en direct » de
`PHANTASMON_API_REFERENCE.md`).

**Côté joueur :**
- `/phantasmon battle invite <joueur>` (suggestions = joueurs du serveur), ou la touche **B** en visant un
  joueur (rebindable, « Combattre le joueur visé »).
- Le joueur invité reçoit [Accepter]/[Refuser] dans le chat → `/phantasmon battle join` / `decline`.
- Au démarrage, un bouton [Activer le chrono] dans le chat → `/phantasmon battle timer`. Une fois activé
  par l'un des deux, il l'est pour les deux jusqu'à la fin du combat (90 s par tour, compte à rebours dans
  la barre d'action, rouge sous 10 s). À expiration, une action automatique est jouée (IA aléatoire de
  Cobblemon, comme le joueur IA du prototype).
- L'interface est celle de Cobblemon, avec les mêmes animations de lancer/rappel qu'au §4.38.

**Architecture (`client/battle/LiveBattleController`) :**
- Le backend désigne l'**hôte** (alternance entre les deux joueurs). L'hôte lance
  `GhostBattles.startHostedBattle` avec les deux équipes reçues dans `BattleSessionStarted`.
- L'acteur de l'hôte alimente son UI Cobblemon locale. L'acteur de l'invité a pour « sink » un encodeur :
  chaque paquet Cobblemon part en `BattlePacket` (id + payload base64, codec Cobblemon via
  `CobblemonPackets.encode`).
- L'invité décode ces paquets et les joue dans sa propre UI Cobblemon (`CobblemonPackets.dispatchLocally`),
  ce qui déclenche aussi les mêmes visuels (`BattleVisuals`). Ses choix (`BattleSelectActionsPacket`,
  interceptés par le mixin) repartent en `BattleChoice` ; l'hôte les applique via `GhostBattles.applyChoice`.
- Chrono : l'hôte applique les délais pour les deux joueurs (`GhostBattles.whenMustChoose` +
  `forceAutomaticChoice`), avec 3 s de marge réseau pour l'invité. Chaque client affiche son propre
  compte à rebours : `CobblemonPackets.addDeliveryListener` détecte les demandes d'action et
  `GhostBattles.setLocalChoiceListener` détecte le choix envoyé.
- Fin : l'hôte envoie `BattleResult` (vainqueur ou nul) ; quitter = abandon (`BattleLeave`) ; une
  déconnexion annule le combat sans vainqueur. Les messages `Battle*` passent par le WebSocket de
  `GhostSession`, qui les transmet sur le thread client (`LiveBattleListener`).
- Le backend accepte des messages WebSocket jusqu'à 1 Mio (les paquets d'équipe Cobblemon dépassent la
  limite de 8 Kio par défaut).

**Retours du premier test à deux comptes (2026-10-03)**, partie LAN ouverte par MystAria_ (serveur
intégré), TestPlayer2 connecté en client pur :
1. *Combat 1, MystAria_ hôte* : le combat se déroule, mais TestPlayer2 (invité) ne voit aucun Pokémon sorti.
   Log : `Unknown MovesetBuilder id: cobblemon:wild` dans `BattleVisuals.sendOut`.
   `PokemonProperties.create()` initialise un moveset par défaut via les « moveset builders » de
   Cobblemon, un registre de datapack **serveur**, vide chez un client pur. Correctif :
   `new Pokemon()` + `properties.apply(pokemon)` (seulement les propriétés visuelles, comme les Ghosts).
2. *Combat 2, TestPlayer2 hôte* : Showdown démarre et le combat est créé, puis plus rien des deux côtés.
   Cause : Cobblemon passe chaque message Showdown par `runOnServer` (`ShowdownInterpreter.interpretMessage`),
   qui échoue **en silence** sans `MinecraftServer`. Le chemin « client pur » n'avait jamais été testé.
   Correctif : `mixin/DistributionUtilsMixin` intercepte `DistributionUtilsKt.runOnServer`, mais
   **uniquement** quand l'appel vient de notre thread `phantasmon-battle`, et y remet le bloc en file
   (équivalent de `server.execute`). Les autres appels gardent le comportement de Cobblemon.
3. « Aucun combat en cours » affiché au vainqueur juste après « Victoire ! » : les derniers paquets du
   moteur arrivaient au backend après la fin du combat. `ERROR_BATTLE_NOT_IN_BATTLE` venant du backend est
   maintenant ignoré : les commandes vérifient déjà localement qu'un combat est en cours.

Bruit connu dans le log de l'hôte : `NoSuchElementException: List is empty` dans
`EntityParticlesActionEffectKeyframe`. Les animations d'attaque côté serveur cherchent des entités qui
n'existent pas. C'est sans effet sur le combat, et ce sera traité par l'étape des animations d'attaque.

`/phantasmon debug battle` (combat contre l'IA, §4.38) a été retiré le 2026-10-03, après validation des
animations d'attaque (« c'est vraiment propre »). `GhostAiBattleActor` et l'aller-retour
encode/decode de test ont été supprimés avec lui. `/phantasmon debug fingerprint` reste.

### 4.40 Phase 9 — animations d'attaque identiques à Cobblemon (2026-10-03)

Les deux sens du combat à deux joueurs (hôte LAN et hôte client pur). Étape suivante :
les animations d'attaque.

**Comment Cobblemon fait :** chaque attaque (et boost, statut, dégâts de statut...) a une « action
effect » : une timeline JSON (`data/<ns>/action_effects/**.json`, ~150 fichiers dans Cobblemon) de
keyframes `animation`, `entity_particles`, `entity_sound`, `entity_molang`, `pause`, `add_holds`/
`remove_holds`, `sequence`, `parallel`... Le **serveur** la joue contre les entités serveur des Pokémon
et envoie des paquets aux joueurs proches. Un combat Ghost n'a pas d'entités serveur : chaque client a
les siennes (`BattleVisuals`). C'est la cause des erreurs `List is empty` vues dans le log de l'hôte.

**Ce qu'on fait (`client/battle/`) :**
- `mixin/ActionEffectTimelineMixin` : sur l'hôte, pour un combat Ghost hébergé ici
  (`GhostBattles.effectRoute`), `ActionEffectTimeline.run` ne joue plus côté serveur et confie l'effet
  à `GhostActionEffects.intercept`. Un combat Cobblemon normal sur le serveur intégré n'est pas touché.
- `mixin/ActionEffectInstructionsMixin` : les 7 instructions qui lancent un effet (Move, Damage, Boost,
  Activate, Cant, Prepare, Start) font toutes `this.future = effect.run(context)`. L'injection sur
  `setFuture` relie l'effet à son instruction : qui attaque, qui est visé, cibles ratées/touchées, nombre
  de coups.
- `ActionEffectEvent` : id de la timeline + positions Showdown (`p1a`, `p2a`) + ces infos. Il est relayé
  à l'invité dans un `BattlePacket` d'id `phantasmon:action_effect`, sur le même canal que les paquets
  Cobblemon, donc dans le bon ordre.
- `ActionEffectPlayer` : un lecteur de timeline côté client, qui joue les mêmes fichiers JSON (parsés par
  Cobblemon) avec la même sémantique et les mêmes requêtes MoLang (`q.move.*`, `q.missed(q.entity.uuid)`,
  `q.entity.is_user`...). Au lieu d'envoyer des paquets aux joueurs, il les joue directement dans le
  client contre les entités de `BattleVisuals`. `move_to_target`/`return_to_position` deviennent un
  glissement en ligne droite, puisque les entités client n'ont pas d'IA.
- Rythme du combat : comme dans Cobblemon, le moteur attend le hold `effects` (les PV ne bougent qu'à
  l'impact) et la fin de l'effet (l'attaque suivante attend l'animation précédente). Ces deux signaux
  suivent maintenant la lecture **sur le client hôte**, recopiée dans le contexte du moteur. Une sécurité
  libère le combat au bout de 20 s si une lecture ne se termine jamais.
- `ClientActionEffects` : les action effects sont des données de datapack serveur, jamais synchronisées.
  Sur un client pur, le registre est rempli depuis les jars des mods (Cobblemon et addons), avec le parser
  de Cobblemon et les mêmes ids (namespace + nom de fichier). C'est nécessaire au lecteur, mais aussi au
  moteur de l'hôte : `BoostInstruction` déréférence `boost` avec `!!`, ce qui aurait planté au premier boost
  dans un combat hébergé par un client pur.

**Retour du premier test (2026-10-03)** : boosts, statuts et rythme OK, mais aucune animation d'attaque.
`MoveInstruction` (classe Kotlin finale) écrit `future = effect.run(context)` directement dans son champ,
sans passer par `setFuture`. L'effet n'était donc jamais relié à son instruction et se jouait sans
attaquant ni cible. `mixin/MoveInstructionMixin` redirige cette écriture (le `PUTFIELD` dans
`invoke$lambda$1`, nom propre à Cobblemon 1.8.1) vers `setFuture`. Un effet non relié laisse désormais un
`WARN` dans le log (« was not claimed by any instruction »).

Limite connue : les datapacks du monde (pas ceux des mods) ne sont pas lus sur un client pur. Chez un hôte
LAN, le vrai registre du serveur intégré est utilisé.

---

### 4.41 Ghost : suivi fluide du propriétaire (2026-10-03)

Remplace la téléportation sur la position du joueur toutes les secondes (niveau « simple »
retenu ; la balade aléatoire et le vrai pathfinding Cobblemon restent des pistes non faites).

- `GhostEntityManager.tick()` (appelé à chaque tick client depuis `GhostSession.onClientTick()`) déplace
  chaque Ghost vers un point **derrière et à droite** de son propriétaire (1,5 bloc derrière, 1,2 de côté).
- **Position du propriétaire** : lue sur son entité `Player` côté client (`level.getPlayerByUUID`) quand elle
  est chargée — position et orientation en direct, sans latence réseau, aussi pour les autres joueurs. Sinon
  repli sur la dernière position relayée par le backend (`GhostEntityMove`, ~1 s).
- **Mouvement** : vitesse adoucie (0,06 à 0,40 bloc/tick selon la distance), `Entity.move` avec collisions,
  gravité maison, saut d'un bloc quand il est bloqué, hystérésis (repart à 1,3 bloc, s'arrête à 0,4) pour
  éviter le tremblement. Se téléporte si > 20 blocs, ou s'il reste bloqué ~3 s à plus de 3 blocs.
- **Orientation** : regarde sa direction de marche, ou son propriétaire à l'arrêt (rotation limitée à
  25°/tick).
- **Animations** : l'entité n'a pas de delegate serveur Cobblemon, donc les drapeaux synchronisés
  `PokemonEntity.MOVING` et `POSE_TYPE` sont posés à la main (WALK/STAND ; FLY/HOVER pour les espèces qui
  `getCanFly()`, qui flottent 1,2 bloc au-dessus de leur point).
- Non testé par Claude (aucun écran). À vérifier en jeu : marche fluide, bonne animation de marche, saut
  des marches, comportement des volants (ex. Rayquaza), Ghost de l'autre joueur, pas de décalage visible à
  la sortie.

---

### 4.42 Ghost : roaming, caméra sans effet, animations de sortie/rappel, formes et shiny (2026-10-03)

Suite au premier test du suivi fluide (§4.41), tout dans `GhostEntityManager`.

- **Caméra** : le point de suivi n'est plus calculé sur l'orientation de la caméra du joueur mais sur son
  **cap de déplacement** (déduit de sa position), figé quand il s'arrête. Tourner la caméra sur place ne
  bouge donc plus le Ghost. « Le joueur ne bouge pas » = déplacement horizontal < 0,02 bloc/tick et
  vertical < 0,08 ; seule la position compte.
- **Roaming** : après 5 s (100 ticks) sans mouvement du propriétaire, le Ghost se promène : de temps en
  temps (pause de 3 à 10 s, 1 à 4 s la première fois) il choisit un point au hasard dans un cercle de
  **10 blocs** autour du propriétaire, y va au pas (0,12 bloc/tick, animation de marche), puis s'arrête et
  regarde son propriétaire. Dès que le propriétaire rebouge, il revient à son point de suivi. Un obstacle
  qui le bloque pendant ~3 s abandonne simplement la destination de balade (pas de téléportation).
- **Sortie / rappel** : mêmes animations que le combat — lancer de la Poké Ball (le propriétaire fait le
  geste), faisceau de sortie, cri, anneau chromatique ; faisceau de rappel vers le propriétaire. Mêmes
  mécanismes et durées que `BattleVisuals` (`BEAM_MODE` 1/3, `PHASING_TARGET_ID`, 0,5 s / 1,5 s), avec un
  minuteur propre au Ghost. Le Ghost reste immobile pendant le faisceau de sortie. Rappel instantané si le
  propriétaire n'est pas chargé chez nous, ou à la déconnexion / changement de dimension. Le rattrapage à
  l'arrivée dans un groupe rejoue la sortie des Ghost déjà dehors (même message `GhostEntitySpawn`).
- **Bug formes spéciales (Arceus Fée, Rotom Lavage, Ogerpon Fontaine…) et shiny** : le moteur de rendu lit
  les `ASPECTS` **synchronisés** de l'entité, que le delegate serveur de Cobblemon remplit normalement ;
  une entité côté client seule n'en a pas, d'où le modèle de base non chromatique. Les aspects (ceux de la
  forme + `shiny`) sont maintenant écrits à la main dans la donnée synchronisée (`PokemonEntity.ASPECTS`).
  Au passage, `setShiny` n'est plus appelé *après* le forçage des aspects de la forme (il retombait sur
  les aspects forcés, sans `shiny`).
- Non testé par Claude. À vérifier : les formes et le shiny sur les Ghost sortis (les cas cités), la
  balade, l'immobilité à la rotation de caméra, les animations de sortie/rappel (pour soi et pour l'autre
  joueur).
- **Retour de test (2026-10-03)** : tout est correct, sauf que les gros Pokémon (Arceus, Rayquaza…)
  **poussaient le joueur** en le suivant (OK pour les petits/moyens : Ogerpon, Lucario, Aegislash,
  Mimikyu…). Cause : poussée entre entités (`Entity.push`) quand les hitbox se chevauchent, dans les deux
  sens. Solution sans toucher aux hitbox : le Ghost est en **`noPhysics = true`** en permanence —
  `Entity.push` ne fait rien si l'un des deux a `noPhysics`, donc il ne pousse ni n'est poussé. Comme
  `noPhysics` désactive aussi les collisions avec les blocs dans `Entity.move`, il n'est remis à `false`
  que le temps de **notre propre appel** `entity.move(...)` dans `tickGhost` (même tick client, rien ne
  peut le pousser pendant ce temps), puis à `true`. Pour l'aspect visuel, le point de suivi est écarté en
  fonction de la largeur de la hitbox (`followScaleFor` : demi-largeur du Ghost + 0,3 du joueur + 0,5 de
  marge ; les petits/moyens gardent le point d'origine), pour qu'un gros Ghost au repos ne se tienne pas
  dans son propriétaire. Conséquence assumée : le Ghost traverse le joueur s'il marche dessus.
- Non testé par Claude : à vérifier avec Arceus/Rayquaza en marchant, en sprintant et en faisant demi-tour.
- **Confirmé en jeu** : plus de poussée, comportement parfait.

---

### 4.43 Éditeur : champ sexe (2026-10-03)

Dans `PhantasmonPcEditScreen`, ligne 1 : le surnom passe à 320 px de large et une case **SEXE** occupe la
place libérée jusqu'au bord de la colonne (la case Chromatique et le niveau ne bougent pas).

- **Valeurs possibles dictées par l'espèce** (même règle que `Look.of` : ratio de la forme si elle en a un,
  sinon celui de l'espèce, via `PokemonGender.resolve`) :
  - espèce **mixte** (ex. Pikachu) : la case est cliquable et fait tourner **Aléatoire → ♂ Mâle → ♀
    Femelle → Aléatoire** ;
  - espèce **à sexe fixe** (100 % mâle, 100 % femelle) ou **asexuée** : valeur affichée en grisé, case non
    cliquable, et la sauvegarde ne touche pas à `data.gender`.
- **Stockage** : `data.gender` = `"M"` ou `"F"` (le format que l'import Showdown écrit déjà et que
  `GhostBattlePokemonFactory` lit pour le combat) ; « Aléatoire » supprime la clé, comme Showdown quand le
  sexe n'est pas précisé. Aucun changement backend (`data` est un JSONB libre).
- L'import Showdown depuis l'éditeur remplit aussi le sexe (si l'espèce le permet) ; l'aperçu de la carte à
  gauche affiche le ♂/♀ en direct.
- **Limite connue** : le sexe n'influence pas encore le modèle 3D (Meowstic, Pikachu femelle…) ni côté PC
  ni côté Ghost sorti — le message `GhostEntitySpawn` ne transporte pas le sexe, seul le combat l'utilise.
- Non testé par Claude : à vérifier en jeu (espèce mixte, sexe fixe, asexuée, import Showdown avec `(M)`/`(F)`).
- **Confirmé en jeu** : le champ sexe fonctionne.

---

### 4.44 Le sexe change le modèle 3D (2026-10-03)

Les modèles qui diffèrent selon le sexe (Meowstic, Pikachu…) lisent l'aspect Cobblemon `male` / `female` /
`genderless`. Les rendus qui passent leurs aspects à la main (GUI, entité Ghost) n'ont pas le fournisseur
d'aspects de Cobblemon : l'aspect est donc ajouté explicitement.

- `PokemonGuiRendering.genderAspect(species, form, storedGender)` : le sexe stocké (`data.gender`), sinon ce
  que le ratio de l'espèce impose (mâle seul, femelle seule, asexué) ; `null` pour une espèce mixte sans sexe
  stocké (modèle de base). Utilisé par `renderModel` (cartes PC / échange / éditeur, slot glissé) et par
  `GhostEntityManager.spawn` (aspects forcés de la forme + aspects synchronisés de l'entité + `setGender`).
- **Backend** : `GhostEntitySpawn` transporte maintenant `"gender": "M" | "F" | null` (`data.gender` tel que
  stocké). Test d'intégration ajouté en premier (`ghostSpawnCarriesTheStoredGenderSoTheModelCanBeGenderSpecific`,
  vu en échec puis au vert), suite complète au vert, `PHANTASMON_API_REFERENCE.md` à jour. **Le backend doit
  être redémarré** pour que le Ghost d'un autre joueur reçoive le sexe ; sans cela le client retombe
  simplement sur le ratio de l'espèce (aucune erreur).
- Le combat n'est pas concerné : il utilisait déjà le sexe (`GhostBattlePokemonFactory`).
- Non testé par Claude : à vérifier avec un Meowstic ♂ puis ♀ (carte du PC et Ghost sorti, chez soi et chez
  l'autre joueur).
- **Confirmé en jeu** : le sexe sur le modèle fonctionne.

---

### 4.45 « Échange Ghost » et « Combat Ghost » dans la roue Cobblemon (2026-10-03)

La roue qui s'ouvre avec **R** sur un autre joueur gagne deux entrées, en plus des touches G (échange) et B
(combat), qui visent au réticule. Ici l'invitation part vers **le joueur sur lequel la roue est ouverte**.

- **Pourquoi un Mixin** (idée gardée de côté au §4.32) : Cobblemon construit cette roue à partir d'un enum
  fermé rempli par son serveur, sans point d'extension. L'écran terminé est donc complété après coup.
- **Comment, deux Mixins minces** (`remap = false`, comme les autres Mixins visant Cobblemon) :
  - `InteractWheelGuiFactoryMixin` : `@Inject` en `RETURN` sur `InteractWheelGuiFactoryKt.createPlayerInteractGui`
    (méthode statique publique, signature vérifiée par décompilation sur 1.8.1) ;
  - `InteractWheelGuiAccessor` : `@Accessor` sur le champ privé `options` de `InteractWheelGUI`. C'est une
    `Multimap<Orientation, InteractWheelOption>` modifiable que `init()` transforme en boutons à l'ouverture
    de l'écran : les options ajoutées juste après la création apparaissent comme celles de Cobblemon.
  Le Mixin ne contient aucune logique : tout est dans `wheel/GhostWheelOptions`.
- **Entrées** : Échange Ghost en **Est** (teinte cyan), Combat Ghost en **Nord-Ouest** (teinte rose-rouge) ;
  Cobblemon n'utilise que le Nord (combat/spectateur) et le Nord-Est (échange). Icônes : celles de Cobblemon
  (blanches, teintées par la couleur fournie). Clic : ferme la roue puis appelle
  `LiveTradeController.invitePlayer(uuid)` / `LiveBattleController.invitePlayer(uuid)` (nouvelles méthodes
  publiques, mêmes invitations que les touches). Textes : `phantasmon.wheel.trade` / `phantasmon.wheel.battle`.
- Les entrées de Cobblemon (échange/combat de vrais Pokémon Cobblemon) restent intactes.
- **Fragilité assumée, à revalider à chaque mise à jour de Cobblemon** : `defaultRequire = 1` dans la config
  des Mixins fait échouer le lancement du jeu avec une erreur Mixin explicite si `createPlayerInteractGui` ou
  le champ `options` changent — jamais un comportement silencieusement faux. Une erreur pendant l'ajout des
  entrées est attrapée et loguée sans casser la roue de Cobblemon.
- Non testé par Claude : seule la compilation est vérifiée, l'application des Mixins n'a lieu qu'au lancement.
  À vérifier : le jeu démarre, R sur un joueur affiche bien trois sortes d'entrées (Cobblemon + les deux
  Ghost), chaque clic envoie l'invitation, et les textes sont lisibles.

### 4.46 Corrections BUG-1 à BUG-5 (2026-10-03)

- **BUG-1** : `fabric.mod.json` déclare `"license": "GPL-3.0-only"` (au lieu de `CC0-1.0`), aligné sur `LICENSE`.
- **BUG-2** : `"cobblemon": ">=1.8.1"` ajouté dans `depends` : sans Cobblemon, Fabric Loader affiche un message
  clair au lieu d'un plantage.
- **BUG-3, indicateur `[Ghost]`** (CAD Partie 1 §5, §22.1) :
  - **Backend** : `GhostEntitySpawn` transporte `"nickname"` (`data.nickname`, `null` sans surnom). Test
    `ghostSpawnCarriesTheNicknameForTheGhostIndicator`.
  - **Client** : `GhostEntityManager.spawn` donne au `Pokemon` le surnom `[Ghost] <surnom ou nom traduit de
    l'espèce>` (`phantasmon.ghost.nameplate`). Cobblemon affiche déjà, au-dessus d'un Pokémon regardé, une
    étiquette nom + niveau tirée du surnom : le Ghost garde donc exactement le comportement d'un Pokémon normal,
    avec l'indicateur en plus. Aucun Mixin.
  - Un backend non redémarré n'envoie pas `nickname` : l'étiquette affiche alors `[Ghost] <espèce>`.
- Non testé en jeu par Claude : compilation et tests backend seulement. À vérifier : en regardant un Ghost sorti
  (le sien et celui d'un autre joueur), l'étiquette affiche `[Ghost] <nom> Niv. <niveau>`.
- **BUG-4 (backend)**, confirmé par un test rouge (`PresenceTtlSweepIntegrationTest`) : le Ghost d'un joueur expiré
  par le TTL restait affiché chez les autres. `PresenceService.findExpired` ne retire plus la présence ;
  `PhantasmonWebSocketHandler.expire` quitte le groupe comme un `LeaveServerGroup`, puis ferme la session.
- **BUG-5 (backend)**, confirmé par un test rouge, cause différente du soupçon : pas d'échange partiel, mais une
  erreur 500 (`UnexpectedRollbackException`) au lieu de `ERROR_POKEMON_PC_FULL`, car le `@Transactional` de
  `transferOwnership` rendait la transaction rollback-only. `TradeService.requirePcRoom` vérifie la place des deux
  PC avant tout transfert ; l'échange reste `PENDING`. Suite backend complète : 129 tests verts.
- Le backend doit être redémarré pour que BUG-3 (`nickname`), BUG-4 et BUG-5 prennent effet.

### 4.47 URL du backend configurable — TODO-1 (2026-10-03)

- `config/phantasmon.json`, clé `backend_url`, créé au premier lancement avec l'ancienne constante
  (`http://192.0.2.10:8080`) : l'installation de test actuelle continue de marcher sans rien toucher.
- `BackendConfig.BASE_URL` reste la seule source (aucun appelant modifié) ; la lecture est dans `BackendUrlFile`,
  sans dépendance Minecraft, testée par `BackendUrlFileTest` (fichier absent, valeur valide, JSON invalide, schéma
  autre que http(s), chemin ou paramètres refusés car `resolve("/…")` et le WebSocket les ignoreraient).
- Lu une seule fois au lancement : `BackendHealthPinger` et les clients REST capturent l'URL dès le démarrage.
- Pas d'écran ni de commande pour la modifier : le fichier suffit pour l'instant.

### 4.48 Version unique 0.1.0 — TODO-4 (2026-10-03)

- Choix retenu : **0.1.0 partout** tant que le projet n'est pas publié (1.0.0 réservé à la première publication
  Modrinth/CurseForge). Client `1.0.0` → `0.1.0` (`gradle.properties`), jar backend `0.0.1-SNAPSHOT` → `0.1.0`
  (`build.gradle`) ; `phantasmon.version.current` et `min-supported` étaient déjà à `0.1.0`.
- Aucun risque de refus de connexion : le client 0.1.0 est égal au minimum accepté par le backend.
- Règle notée dans `application.properties` : `current` suit la version des deux dépôts ; `min-supported` ne monte
  que pour refuser d'anciens clients.
- Le jar backend s'appelle maintenant `phantasmon-backend-0.1.0.jar` (guides et README mis à jour).

### 4.49 Sauvegardes PostgreSQL — TODO-5 (2026-10-03, backend)

- Question posée : la base sera aussi dans Docker. `scripts/backup-database.ps1` détecte la source : conteneur
  `phantasmon-postgres` en marche → `pg_dump` dans le conteneur (fichier écrit dedans puis `docker cp`, car un
  binaire passé par un pipe PowerShell 5.1 serait corrompu) ; sinon `pg_dump.exe` natif avec les `BDD_*` de
  l'environnement ou du `.env` (mot de passe via `PGPASSWORD`, jamais affiché).
- Rotation du CAD : `backups\daily\` 14 jours, copie du dimanche dans `backups\weekly\` 92 jours. Écriture en
  `.partial` puis renommage. `backups/` et `*.dump` ajoutés au `.gitignore`.
- `scripts/test-restore.ps1` : restauration dans un conteneur `postgres:18` jetable (sans port publié), puis
  contrôle de l'historique Flyway et des tables principales.
- Testé : dump de la base native (24 Kio) restauré (8 migrations, 2 joueurs, 26 Pokémon, 4 échanges, 14 combats) ;
  même chose depuis un conteneur configuré comme `docker-compose.yml` ; rotation ; échec propre (code 1) si le
  conteneur demandé ne tourne pas.
- Non fait : planification Windows (TODO-16, commande dans `guides/deployment.md` §3.2), archivage WAL (LIM-8).

### 4.50 PostgreSQL natif limité à localhost — TODO-6 (2026-10-03, machine de dev)

- Avant : `listen_addresses = '*'` (écoute sur `0.0.0.0` et `::`). `pg_hba.conf` n'autorisait déjà que `127.0.0.1` /
  `::1`, donc une connexion distante était refusée à l'authentification, mais le port restait joignable.
- Réglage système fait à la main (pas par Claude) : `listen_addresses = 'localhost'`, redémarrage du service
  `postgresql-x64-18`, copie `postgresql.conf.bak-2026-10-03`.
- Vérifié : écoute sur `127.0.0.1:5432` et `[::1]:5432` seulement ; `192.0.2.10:5432` (Tailscale) injoignable ;
  backend `192.0.2.10:8080` toujours joignable ; `/health` → `database: UP`.
- Le conteneur Docker n'est pas concerné (publié sur `127.0.0.1:5433` uniquement).

### 4.51 Commentaires de code vers les nouveaux noms de documentation — TODO-8 (2026-10-03)

- 19 références mises à jour (commentaires uniquement, aucun comportement modifié), avec les numéros de section des
  nouveaux documents : backend `JwtService`, `BattleSession`, `CreateBattleRequest`, `ApiException`,
  `IdempotencyKey`, `Player`, `PlayerService`, `Pokemon`, `PokemonLegalityService` (×2), `PlayerPresence`,
  `LiveTradeService`, `ProposeTradeRequest`, `application.properties`, `docker-compose.yml`, `.env.template`,
  `.gitignore` ; client `PhantasmonCanvasScreen`, `scripts/deploy-to-prod-server.sh`.
- `PHANTASMON_DB_SCHEMA.md §4.3` (légalité de `ability`) → `database-schema.md §4` (la sous-section n'existe plus).
- **Non modifié, volontairement** : `V7__trades_pokemon_history_without_fk.sql` (migration appliquée : changer même un
  commentaire casserait la somme de contrôle Flyway).

### 4.52 Javadocs obsolètes — TODO-9 (2026-10-03)

- Client : `ClientCommonPacketListenerImplMixin` (« seul Mixin » → premier des 7, liste dans
  `phantasmon.client.mixins.json`) ; `PhantasmonKeybinds` (décrit les 4 touches P, O, G, B) ; `BackendHealthPinger`
  (n'est plus « en dur », suit `config/phantasmon.json`).
- Backend : `RequestLoggingFilter` et `LogRetentionService` renvoient à `SessionLogFileEnvironmentPostProcessor`
  (il n'y a pas de `logback-spring.xml`) ; `RequestLoggingFilter` ne dit plus que le WebSocket n'existe pas ;
  `PhantasmonWebSocketHandler` : les messages `Battle*` sont routés vers `LiveBattleService`.
- Trouvé en vérifiant : `./gradlew javadoc` échouait sur un `&` brut (« drag&drop ») dans `PokemonUpdateRequest` ;
  remplacé par « drag-and-drop », la javadoc se génère sans erreur.
- Commentaires uniquement : backend compilé, client compilé et déployé.

### 4.53 Textures inutilisées du PC — TODO-10 (2026-10-03)

- Supprimés : `button`, `button_hover`, `button_red`, `button_red_hover`, `panel`, `panel_root`, `slot`,
  `slot_drag`, `slot_hover`, `slot_selected` (`.png` + `.png.mcmeta`), inutilisés depuis la refonte du PC du
  2026-10-02. Vérifié avant : aucune référence, ni littérale ni construite (`"pc/" + …`).
- Gardé : `star.png` (`PhantasmonCanvasScreen.SPRITE_STAR`). Jar : 372 Kio au lieu de 380.
- `design/trade-screen/SPEC_ECRAN_ECHANGE.md` cite encore ce dossier : document de maquette historique, laissé tel quel.

### 4.54 Export Showdown vers le presse-papiers — TODO-11 (2026-10-03)

- **Côté client seulement** (cohérent avec D-09 pour l'import) : pas d'endpoint `GET /pokemon/{uuid}/export`, le
  backend n'a ni les noms anglais ni les données Cobblemon.
- `ShowdownExporter` (pur, testé) + `ShowdownNames` (identifiant → nom anglais) ; en jeu `CobblemonShowdownNames`
  charge exprès les traductions `en_us` de Cobblemon (`ClientLanguage.loadFrom`), même si le jeu est en français.
- Points d'entrée : EXPORTER dans l'en-tête du PC (équipe active) et de l'éditeur (Pokémon tel qu'affiché),
  `/phantasmon pokemon export [uuid]`. 6 nouvelles clés de traduction (fr/en).
- Import corrigé au passage : `Hidden Power [Fire]` donnait l'identifiant inexistant `hiddenpowerfire` ; il devient
  `hiddenpower` (le type vient des IV).
- Tests : 6 nouveaux dont l'aller-retour export → import (50 tests client verts). Non testé en jeu par Claude : à
  vérifier, boutons EXPORTER (placement, libellé, glyphe `⇪`), texte collé dans Showdown, et noms anglais avec le jeu
  en français.
- Retour (2026-10-04) : fonctionnel, mais IMPORTER / EXPORTER décentrés (la paire partait de x = 715, place
  prévue pour un seul bouton). Paire centrée sur x = 800 (625-795 et 805-975), bandeaux d'en-tête du PC et de
  l'éditeur raccourcis à 598 px de chaque côté ; l'écran d'échange garde ses bandeaux de 688 px.

### 4.55 Formes spéciales en combat — TODO-12 (2026-10-04)

- Symptôme : en combat Ghost, les Pokémon apparaissent avec le modèle de base (pas de plaque d'Arceus, de
  masque d'Ogerpon, de forme régionale…).
- Cause : le moteur de rendu de Cobblemon choisit le modèle d'après les **aspects synchronisés** de l'entité
  (`PokemonEntity.ASPECTS`), remplis normalement par le serveur. `GhostEntityManager` les écrivait déjà à la main pour
  les Ghost dans le monde ; `BattleVisuals.sendOut` ne le faisait pas.
- Correction : `BattleVisuals.sendOut` écrit les aspects du paquet dans `ASPECTS`. Et `GhostBattlePokemonFactory`
  force désormais les aspects de forme **après** chromatique et sexe, en les incluant (même règle que les Ghost :
  forcer remplace les aspects calculés).
- Non testé en jeu par Claude (compilation seulement). À vérifier : combat avec Arceus à plaque, Ogerpon masqué,
  forme régionale ; côté hôte **et** invité ; chromatique toujours correct.

### 4.56 Ghost rappelés et bloqués pendant un combat — TODO-14 (2026-10-04)

- Demande : au lancement d'un combat, les Ghost sortis des deux joueurs rentrent ; tant que le combat dure,
  aucun ne peut sortir.
- **Backend (autorité)** : `LiveBattleService.respond` rappelle les deux Ghost juste après `BattleSessionStarted` ;
  `SendOutGhost` passe par `LiveBattleService.ifNotInBattle` (même verrou que le démarrage) et répond
  `ERROR_GHOST_IN_BATTLE` pendant un combat. Fin du combat (résultat, abandon, déconnexion) : la sortie redevient
  possible, rien n'est ressorti automatiquement.
- Le rappel existait en deux copies (handler, échange en direct) : factorisé dans `websocket/GhostRecall`
  (`recall`, `recallIf`), utilisé aussi pour le combat. `LiveTradeService` n'a plus besoin de `PresenceService`.
- **Client** : seulement la traduction de `ERROR_GHOST_IN_BATTLE` (`phantasmon.ghost.error.in_battle`) ; le rappel
  arrive par le `GhostEntityDespawn` habituel (message « rappelé » et touche O remise à zéro).
- Tests d'abord (rouges, puis verts) : 131 tests backend verts. Non testé en jeu par Claude ; **le backend doit être
  redémarré**.

### 4.57 Nom des Ghost toujours affiché — TODO-13 (2026-10-04)

- Demande : les Ghost doivent être connus d'office ; Cobblemon affiche « ??? » au-dessus d'un Pokémon dont
  l'espèce n'est pas au Pokédex du joueur.
- Seul endroit concerné : l'étiquette dans le monde (`PokemonRenderer.resolveBaseLabel`). En combat, Cobblemon ne
  consulte le Pokédex que pour un Pokémon **sauvage**, jamais dans un combat Ghost entre joueurs.
- Écarté : marquer les espèces comme vues dans le Pokédex du client (synchronisé par le serveur, et cela aurait aussi
  dévoilé les vrais Pokémon non scannés).
- Retenu : `PhantasmonEntities` (ensemble faible des entités créées par le mod, alimenté par `GhostEntityManager` et
  `BattleVisuals`) + `PokemonRendererMixin` (8e Mixin, `@Inject` HEAD sur la méthode privée `resolveBaseLabel`,
  `remap = false`) qui renvoie le nom réel pour ces entités, si le serveur autorise l'affichage des noms.
- Non testé en jeu par Claude (un Mixin ne s'applique qu'au lancement) : vérifier que le jeu démarre, qu'un Ghost
  d'une espèce non scannée affiche `[Ghost] <nom>`, et qu'un vrai Pokémon non scanné affiche toujours « ??? ».
- **Premier essai raté (retour de test, capture)** : toujours « ??? ♀ N. 1 ». Le Mixin s'appliquait bien, mais renvoyait
  `entity.getTitledName()` ; le mod **catchindicator** du modpack se branche sur `PokemonEntity.getName()` /
  `getTitledName()` (et `Entity.getDisplayName()`) et y remet « ??? » + ses suffixes (sexe, chromatique) pour une
  espèce absente du Pokédex. Trouvé en cherchant dans les jars du modpack les références à `PokemonRenderer`, au
  Pokédex client et au caractère « ♀ ». Correction : le nom est construit depuis le `Pokemon` (surnom `[Ghost] …`,
  sinon nom traduit de l'espèce), sans passer par ces méthodes.
- **« N. 1 »** : le niveau de l'étiquette vient de la donnée synchronisée `PokemonEntity.LABEL_LEVEL` (1 par défaut,
  remplie par le serveur normalement) ; écrite à la main dans `GhostEntityManager` et `BattleVisuals`, comme les
  aspects (TODO-12).
- Validé (nom et niveau corrects).
- « Appuyez sur R pour lancer le combat » sous l'étiquette des Ghost : Cobblemon les prend pour des Pokémon
  sauvages (pas de propriétaire côté serveur). Masqué sur demande par `PokemonEntityMixin` (9e Mixin) :
  `canBattle` renvoie `false` pour les entités Phantasmon. Ce test pilote aussi la touche R (`PartySendBinding`) :
  R ne tente plus de défier un Ghost (entité inexistante côté serveur) ; les combats Ghost passent par l'invitation
  (B, roue, commande). Non testé en jeu par Claude.

### 4.58 Audit de sécurité — TODO-15 (2026-10-04)

- Lecture du code des deux dépôts, sans correction : rapport dans `project/security-audit.md` (identique dans les
  deux dépôts), points suivis en `SEC-1` à `SEC-9` dans `known-issues.md`.
- Deux points hauts : authentification usurpable par un serveur Minecraft tiers (`serverId` choisi par le client) ;
  l'invité d'un combat exécute tout paquet Cobblemon relayé par l'hôte.
- Non couvert : CVE des dépendances, tests d'intrusion, machine serveur.

### 4.59 Corrections de sécurité (2026-10-04)

Accord pour tout corriger ; chaque correction a son test écrit d'abord (rouge, puis vert). Détail dans
`project/security-audit.md`.

- **SEC-1** (backend + client) : `POST /auth/challenge` ; le client utilise ce défi comme `serverId` de
  `joinServer` ; `/auth/session` refuse tout autre `server_id` sans appeler Mojang. Les anciens clients ne peuvent
  plus se connecter (normal : ils tiraient leur `serverId` au hasard).
- **SEC-2** (client) : `RelayedPacketPolicy`, liste blanche `cobblemon:battle_*` + `phantasmon:action_effect` avant
  décodage. Vérifié dans Cobblemon que tout ce que le moteur envoie à un acteur est un `Battle*Packet`.
- **SEC-3** (backend) : routes REST `POST /battles` et `POST /battles/{uuid}/result` retirées, ainsi que leurs DTO ;
  D-08 caduque.
- **SEC-4** (backend) : validation de l'empreinte et de la dimension ; `Objects.equals` dans `groupMembers`.
- **SEC-5** (backend) : bornes `data` / surnom / chaînes ; `MessageRateLimiter` par connexion.
- **SEC-7** (backend) : idempotence cloisonnée par joueur et route.
- **SEC-8** (backend) : une connexion par joueur, l'ancienne est fermée ; `afterConnectionClosed` ne nettoie que la
  connexion encore enregistrée ; `expire()` fait le nettoyage complet (la fermeture retire d'abord la session).
- **SEC-9** (backend) : `ERROR_LEGALITY_INVALID_DATA`.
- Client : traductions des nouveaux codes ; pas de reconnexion automatique, donc pas de ping-pong entre deux jeux
  ouverts sur le même compte.
- Résultat : 144 tests backend verts, tests client verts. **SEC-6** (positions visibles par tout membre du groupe)
  reste ouvert : décision de conception. **Le backend doit être redémarré et les deux clients mis à jour ensemble.**
- **SEC-6** : option 3 retenue (limite assumée et documentée, serveurs entre joueurs de confiance) :
  décision D-21, limite LIM-9, note dans `websocket-protocol.md` §3. D-20 mis à jour (débit WebSocket désormais
  limité). Aucun changement de code.

### 4.60 Analyse des logs : coupure en combat, reconnexion (2026-10-04)

Retour de test : pics de lag, déconnexion en plein combat, pas de reconnexion possible après relance du backend.

- **Chronologie** (logs backend, deux clients, journal Système Windows) : combat lancé à 16h31:00 ; Showdown
  démarré chez l'hôte en 4,6 s ; à 16h31:25 les deux WebSocket tombent ensemble et le log du backend s'arrête net
  (ni fermeture, ni arrêt, ni `hs_err`) ; Windows remonte le volume D: à 16h31:41.
- **Cause de la coupure : matériel.** D: est un disque externe **USB** (« URBAN 1TB ») qui porte les dépôts, le
  backend et ses logs ; erreurs de contrôleur (12h22), erreurs de pagination et écritures NTFS perdues au réveil de
  veille (15h35), remontages à 15h36 et 16h31. Le backend a perdu son disque. → TODO-17.
- **Bug client 1** : un WebSocket perdu n'était jamais rouvert (`connected = false` et plus rien) ; `/phantasmon
  login` répondait « Déjà connecté » (jeton toujours valide). Désormais `GhostSession` se reconnecte seule tant
  qu'elle tourne et que la session est authentifiée (2 s, puis doublé jusqu'à 30 s), avec un numéro de génération
  qui ignore les rappels d'une ancienne socket ; à la perte : Ghost des autres retirés, échange / combat terminés,
  message « reconnexion automatique » ; à la reprise : « Reconnecté au backend ». `/phantasmon login` relance un
  essai immédiat (`reconnectNow`).
- **Bug client 2** : `JoinServerGroup` pouvait partir quelques millisecondes avant l'ouverture de la socket ; il était
  jeté (« not connected yet ») mais marqué comme envoyé : joueur connecté mais hors de tout groupe. Désormais
  envoyé dans `onConnected` (et par le tick seulement si la socket est ouverte), une fois par connexion.
- **Backend** : `UserDetailsServiceAutoConfiguration` exclue (utilisateur en mémoire inutile, mot de passe généré
  écrit dans le log à chaque démarrage). 144 tests verts.
- Limite : si le jeton expire pendant une longue coupure (échec du renouvellement), il faut `/phantasmon login`.
- **Validé en jeu (2026-10-04)** : la reconnexion fonctionne, et tous ses tests en jeu passent (corrections
  de sécurité SEC-1 à SEC-9 et TODO-11 à TODO-14 compris).

### 4.61 Dette technique : DEBT-2, DEBT-4, DEBT-5 (2026-10-04)

Choix retenu parmi les pistes proposées. Tests écrits d'abord (rouges, puis verts) : 149 tests backend, 54 client.

- **DEBT-2** (backend) : `ApiExceptionHandler` traite aussi les erreurs que Spring lève avant le contrôleur —
  validation (`ERROR_VALIDATION_FAILED`, champs fautifs en snake_case), corps illisible, UUID de chemin invalide,
  paramètre manquant (`ERROR_MALFORMED_REQUEST`). Client : deux traductions.
- **DEBT-4** (backend) : `IdempotencyKeyRepository.claim` (`INSERT … ON CONFLICT DO NOTHING`) réserve la clé avant
  l'action, dans la même transaction. PostgreSQL fait attendre le doublon simultané jusqu'à la fin du premier, qui
  relit alors la réponse ; une action en échec annule aussi la réservation. Avant : la seconde requête exécutait
  l'action une deuxième fois puis échouait en 500 (clé dupliquée). Pas de migration (`response_snapshot` nullable).
- **DEBT-5** (les deux) : `CobblemonDataVersion` lit la version installée via Fabric (`1.8.1+1.21.1` → `1.8.1`) au
  lieu de la constante ; `PATCH /pokemon` accepte `cobblemon_data_version`, envoyé par l'éditeur. `PokemonRecognition`
  vérifie espèce, forme et attaques : Pokémon non reconnu signalé à la sélection dans le PC (barre d'état), refusé à
  la sortie (touche O / commande) et écarté des combats (l'hôte est prévenu), sans rien modifier en base
  (CAD Partie 2 §6.1).
- DEBT-1 (renommage des clés camelCase de `data`) reste ouvert : il demande une migration des données.
- Non testé en jeu par Claude.

### 4.62 Clés de `data` en snake_case — DEBT-1 (2026-10-04)

- `heldItem` → `held_item`, `teraType` → `tera_type` (`friendship` est déjà en un mot). Les stratégies de nommage
  (Jackson, Gson) ne renomment pas les clés d'une `Map`, d'où l'écart historique.
- **Backend** : migration `V9__pokemon_data_snake_case_keys.sql`, rejouable (chaque requête ne touche que les lignes qui
  ont encore l'ancienne clé) ; elle traite aussi `idempotency_keys.response_snapshot` (réponses de `POST /pokemon`
  rejouées). Le code backend n'utilisait pas ces clés (`data` est opaque).
- **Test** : `SnakeCaseDataKeysMigrationTest` rejoue le script sur des lignes insérées à l'ancien format.
- **Validation sur les vraies données, sans toucher la base** : sauvegarde, restauration dans un conteneur jetable,
  V9 jouée : 25 `heldItem` et 10 `teraType` renommés, empreintes du reste des données et des valeurs identiques avant /
  après, seconde exécution sans effet.
- **Client** : 7 fichiers (lecture, écriture, import / export Showdown, combat, PC, éditeur) et leurs tests. Le
  littéral `"heldItem"` de `BattleThread` est un nom de registre Showdown, sans rapport : inchangé.
- **Déploiement** : backend (Flyway applique V9 au démarrage) et clients **ensemble** ; un ancien client ne verrait
  plus objets tenus ni Téracristaux. 151 tests backend, 54 client verts. Non testé en jeu par Claude.

### 4.63 Puissance Cachée et combat hébergé par un client pur (2026-10-04)

Retour : « chaque type de Puissance Cachée est une capacité à part dans Cobblemon, seule Eau semble
implémentée » (liste de l'éditeur, et attaque inutilisable en combat).

- **Cause (Cobblemon / Showdown)** : les 16 variantes `hiddenpower<type>` des données Showdown ont `realMove: "Hidden
  Power"`, donc toutes l'identifiant `hiddenpower`. Cobblemon indexe son registre par identifiant : les 17 entrées
  s'écrasent et `hiddenpower` garde le type de la dernière, **Eau**. Il n'existe donc **qu'une** Puissance Cachée
  dans Cobblemon, et aucune `hiddenpowerice`. En combat, rien de faux : Showdown calcule le type depuis les IV, et
  l'interface de combat de Cobblemon aussi (`getEffectiveElementalType`).
- **Chez nous** : la fiche du PC et l'éditeur lisaient le type du registre (Eau) → `moveType(...)` calcule celui de
  Puissance Cachée depuis les IV (en direct dans l'éditeur). Démétéros importé avant la correction de l'import gardait
  `hiddenpowerice` : « non reconnu » (DEBT-5), donc exclu des combats → migration **V10**, rejouable, testée
  (`HiddenPowerMigrationTest`) ; un seul Pokémon concerné dans les données réelles. Son type devient celui de ses IV.
- **Bug trouvé dans les mêmes logs** : quand TestPlayer2 (client pur, invité LAN) héberge le combat — un sur deux avec
  l'alternance —, « Hosted Ghost battle failed to start » : `Pokemon.swapHeldItem` publie `HeldItemEvent`, dont le
  contexte MoLang fait `server()!!`. `GhostBattlePokemonFactory` pose désormais l'objet par le setter interne
  (`setHeldItem$common`), sans événement.
- 152 tests backend verts ; client compilé et déployé. **Validé en jeu (2026-10-04)**, ainsi que DEBT-1, 2, 4 et 5.

### 4.64 Match nul si le backend est perdu en combat (2026-10-04)

CAD Partie 1 §44 : backend perdu → combat interrompu, aucun vainqueur, match nul, Ghost intacts, états nettoyés.

- Déjà en place : à la perte de connexion, le client arrête le moteur (hôte), ferme l'interface de combat et nettoie
  visuels et chronos ; les Ghost ne sont jamais modifiés (copies jetables).
- **Manquait 1 — résultat en base** : le combat ne vit qu'en mémoire du backend ; s'il s'arrêtait, la ligne
  `battle_sessions` restait `ACTIVE` pour toujours.
  - Arrêt propre : `LiveBattleService.onBackendStopping` (sur `ContextClosedEvent`, publié **avant** que Tomcat ferme
    les WebSocket) conclut chaque combat en nul — `FINISHED`, sans vainqueur, motif `BACKEND_LOST` — et envoie
    `BattleEnded` aux deux joueurs. Sinon les fermetures de connexion l'auraient classé en simple déconnexion.
  - Plantage : `closeOrphanedBattles` (sur `ApplicationReadyEvent`) conclut de même toute session encore `ACTIVE` qui
    n'est pas un combat réellement en cours.
- **Manquait 2 — le mot « nul »** : messages client « Le backend s'arrête — match nul, aucun vainqueur » (`BACKEND_LOST`)
  et « Connexion au backend perdue — combat interrompu : match nul, aucun vainqueur ».
- La déconnexion d'un seul joueur reste un combat annulé (`ABORTED`, `PARTNER_DISCONNECTED`).
- 154 tests backend verts (2 nouveaux). **Validé en jeu (2026-10-04)** : arrêt propre et arrêt brutal.

### 4.65 Ghost contre Pokémon normal (2026-10-04)

Choix retenu parmi les formes possibles (décision D-22) : chaque joueur combat avec ses Ghost **ou une copie** de sa
vraie équipe Cobblemon. La Partie 3 §A (prioritaire) exclut le Pokémon sauvage réel ; une copie ne touche à rien côté
serveur.

- **Client** : `CobblemonPartySnapshot` lit l'équipe que Cobblemon garde côté client (son codec client transporte
  espèce, forme, niveau, IV/EV, nature et nature de menthe, talent, capacités, objet, Tera, chromatique, sexe, surnom,
  bonheur) et la met au format d'un Ghost. `/phantasmon battle invite <joueur> [ghost|cobblemon]`,
  `/phantasmon battle join [ghost|cobblemon]`, boutons [Accepter avec mes Ghost] / [Accepter avec mon équipe
  Cobblemon] ; message de début « (Ghost contre équipe Cobblemon) ». Touche B et roue : Ghost.
- **Backend** : `BattleInvite` / `BattleInviteResponse` acceptent `team` + `party` ; `CobblemonPartyParser` valide
  (1 à 6 membres, UUID distincts, champs bornés, légalité de `PokemonLegalityService`) → `ERROR_BATTLE_INVALID_PARTY`.
  `BattleInviteReceived.from_team`, `BattleSessionStarted.own_team_source` / `opponent_team_source`. Le reste
  (hôte, relais, garde-fous, nul, rappel des Ghost) est inchangé : la copie suit exactement le chemin d'un Ghost.
- **Limite** : la copie vient du client (LIM-10).
- Tests d'abord (3 nouveaux, rouges puis verts) : 157 tests backend verts ; client compilé et déployé. Non testé en jeu
  par Claude.

### 4.66 Lobby de combat : aperçu d'équipe et lead caché (2026-10-04)

Demande (décision D-23) : un écran de préparation façon « Team Preview » de Showdown entre l'invitation et
le combat, dans la DA de l'écran d'échange. L'animation de lancement et la musique viendront plus tard.

- **Backend** (`LiveBattleService`) : une invitation acceptée crée un `Lobby` en mémoire (un côté par joueur : choix
  d'équipe, équipe résolue en ordre d'équipe, lead, prêt). Messages `BattleLobbySetTeam` / `SetLead` / `SetReady` /
  `TimerEnable` / `Leave` → `BattleLobbyUpdated` (vue propre à chaque joueur : équipe adverse réduite à espèce,
  forme, chromatique, sexe ; lead adverse jamais envoyé ; changer de lead ne prévient que l'auteur) et
  `BattleLobbyCancelled`. Prêt = équipe et lead verrouillés (`ERROR_BATTLE_LOBBY_LOCKED`) ; changer d'équipe retire le
  « prêt » adverse. Les deux prêts → `startBattle` : Ghost relus, lead mis en tête, `team_slot` renumérotés, puis le
  démarrage habituel. Timer du lobby (`phantasmon.battle.lobby-timer`, 150 s, `@Scheduled` chaque seconde) : à
  expiration, premier Pokémon pour qui n'est pas prêt, et le chrono de combat est activé d'office. Ghost rappelés dès
  l'ouverture du lobby ; lobby = occupé pour les invitations et les sorties de Ghost ; déconnexion et arrêt du
  backend annulent le lobby. Le refus « équipe vide » se fait maintenant au moment de se déclarer prêt.
- **Client** : `BattleLobbyState`, `PhantasmonBattleLobbyScreen` (rails : son équipe cliquable / aperçu adverse via
  `renderSlot(..., details = false)` ; cartes centrales avec le modèle 3D de chaque joueur, tête de skin s'il n'est
  pas chargé ; bouton Ghost ⇄ Cobblemon ; PRÊT ; Timer ; QUITTER + confirmation). L'invitation redevient
  [Accepter] / [Refuser]. Fermer l'écran autrement = quitter le lobby. `/phantasmon battle timer` agit sur le lobby
  quand on y est.
- Tests d'abord : 7 nouveaux tests de lobby + tests existants adaptés (passage par le lobby) — 164 tests backend
  verts ; client compilé, 54 tests verts, déployé (instance locale + repli « Cobblemon 2 », serveur injoignable en
  SSH). Non testé en jeu par Claude.

### 4.67 Cinématique de lancement de combat (2026-10-04)

Demande, d'après une vidéo de l'intro des combats de dresseurs de Pokémon X/Y (images extraites avec OpenCV
dans un environnement temporaire pour l'analyser).

- `BattleCinematic` : horloge de l'intro (5,5 s) et des sorties ; pose de caméra par plan, appliquée par `CameraMixin`
  (injection en fin de `Camera.setup`, priorité haute pour passer après ShoulderSurfing ; `detached` pour voir son
  propre corps) ; « ! » dessiné dans le monde (`WorldRenderEvents.AFTER_ENTITIES`) ; flash blanc dans le HUD ; HUD
  masqué (`hideGui`) pendant les plans, rétabli ensuite.
- `PhantasmonBattleIntroScreen` : bulle « regards croisés » tapée à la machine, balayage en losanges, panneau du
  challenger (dégradés et traînées procédurales, adversaire en `RemotePlayer` jamais ajouté au monde : son skin, son
  équipement, une Poké Ball en main, animation de course puis silhouette → couleurs via la couleur de shader),
  balles de son équipe (taille connue par l'aperçu du lobby), flash. Quelques sons vanilla en attendant la musique.
- Synchronisation : l'hôte diffère `startHostedBattle` à la fin de l'intro ; l'invité met en attente les
  `BattlePacket` jusque-là. `BattleVisuals` échelonne les premières sorties (adverse à 0,3 s, la nôtre à 2,1 s).
- Client compilé et déployé. Non testé en jeu par Claude.

### 4.68 Overlay de l'équipe Ghost (2026-10-04)

Demande : l'équivalent de l'overlay d'équipe de Cobblemon, dans la DA Phantasmon, pour l'équipe Ghost.

- `GhostPartyHud` (HUD, à gauche, centré verticalement) : jusqu'à 6 cases avec nom (★ si chromatique), niveau, sexe,
  objet tenu et modèle 3D ; le Ghost sorti est en surbrillance (« SORTI »). Équipe lue sur le backend à l'ouverture
  puis toutes les 10 s tant que l'overlay est affiché ; masqué en combat et avec F1.
- `HidePartyBindingMixin` : la touche « Cacher l'équipe » de Cobblemon fait défiler Cobblemon → Ghost → rien →
  Cobblemon (l'overlay Cobblemon est piloté par son `shouldHide`).
- `GhostSession.activeGhostPokemonUuid()` exposé. Client compilé et déployé. Non testé en jeu par Claude.

### 4.69 Overlay de l'équipe Ghost repris sur celui de Cobblemon — TODO-18 (2026-10-05)

Retour : le premier overlay était laid ; il faut le design de Cobblemon avec les couleurs Phantasmon.

- Géométrie relevée dans `PartyOverlay` (bytecode) et mesurée sur une capture : cases 62×30 tous les 34 px, six
  positions (vides = case repliée), même placement vertical que Cobblemon (rien ne bouge quand on passe de l'un à
  l'autre), textes à l'échelle 0,5 (« Nv. » / niveau, nom, sexe), objet dans sa case, portrait dans sa fenêtre, barre
  verticale, Poké Ball au bout de la case. La case mise en avant (Ghost sorti) décale son contenu de 6 px, comme chez
  Cobblemon.
- Cadres : les textures de Cobblemon, lues dans son jar au premier affichage, leurs niveaux de gris remplacés par la
  palette Phantasmon (navy / cyan, blanc pour la case active) dans une `DynamicTexture`. Rien de Cobblemon n'est
  copié dans le mod ; un resource pack qui modifie ces textures est suivi.
- Ghost sans PV hors combat : barre toujours pleine, en cyan. Petit libellé « ÉQUIPE GHOST » au-dessus.
- Client compilé et déployé. Non testé en jeu par Claude.

### 4.70 PC : double-clic équipe ⇄ PC — TODO-19 (2026-10-05)

- Double-clic (350 ms, même Pokémon) dans `PhantasmonPcScreen` : un Pokémon d'une boîte va dans le premier emplacement
  libre de l'équipe ; un membre de l'équipe va dans le premier emplacement libre du PC (boîte 1 → 16, emplacement 1 →
  fin). Même requête que le glisser-déposer (`movingToTeamSlot` / `movingToPcSlot`), liste rechargée ensuite. Équipe
  pleine ou PC plein : message dans le pied de page.
- TODO-18 clos (validé en jeu) ; TODO-23 ajouté (choisir le Ghost à sortir avec les touches d'équipe de
  Cobblemon). Client compilé et déployé. Non testé en jeu par Claude.

### 4.71 Choisir le Ghost à sortir avec les touches de Cobblemon — TODO-23 (2026-10-05)

- `PartyShiftBindingMixin` (haut / bas) et `PartySendBindingMixin` (R, au relâchement comme Cobblemon) : actifs
  seulement quand l'overlay Ghost est affiché, sans écran ouvert ni combat. Haut / bas déplacent la sélection
  (emplacements vides sautés, bouclage) ; R sort le Ghost sélectionné (rappel de celui qui est dehors d'abord) ou le
  rappelle. En visant une vraie entité à moins de 10 blocs (joueur, vrai Pokémon ; les Ghost ne comptent pas) ou en
  monture, R est laissé à Cobblemon.
- Overlay : la case mise en avant suit maintenant la sélection (comme chez Cobblemon) ; le Ghost sorti a sa Poké Ball
  ouverte (2e image de la texture de balle de Cobblemon).
- TODO-19 clos (validé en jeu). Client compilé et déployé. Non testé en jeu par Claude.
- Correctif (retour de test) : après la sortie d'un Ghost, R ne faisait plus rien jusqu'à sortir / rentrer un vrai
  Pokémon. Le mixin appelait `actioned()` de Cobblemon, qui ferme son verrou `canApplyChange` ; seul le
  `onRelease` de Cobblemon le rouvre, et c'est justement la méthode annulée pour un Ghost (un vrai Pokémon passait par
  elle, d'où le déblocage). R sur un Ghost ne lit ni ne
  ferme plus ce verrou ; seul l'état « touche enfoncée » est remis à zéro.

### 4.72 Cinématique : couche supérieure du skin et cape (2026-10-05)

Retour : le dresseur du panneau de la cinématique n'avait ni la couche supérieure de son skin (chapeau,
veste, manches, jambes) ni sa cape. Ces parties visibles sont une donnée synchronisée de l'entité joueur
(`DATA_PLAYER_MODE_CUSTOMISATION`), toutes masquées sur une entité neuve : la copie (`IntroTrainer`, sous-classe de
`RemotePlayer`) reprend celle du vrai joueur s'il est chargé, sinon les affiche toutes. La cape vient de son
`PlayerInfo` (onglet joueurs). Client compilé et déployé. Non testé en jeu par Claude.

### 4.73 Plus de commandes pour le PC, les échanges et les combats — TODO-22 (2026-10-05)

Demande (décision D-24) : échanges et combats uniquement par la roue de Cobblemon, PC uniquement par sa touche.

- Retirés : `/phantasmon pc`, `/phantasmon trade invite|propose|accept|cancel|view|list`,
  `/phantasmon battle invite`, touches G (`key.phantasmon.trade`) et B (`key.phantasmon.battle`), et les méthodes
  d'invitation par pseudo ou par réticule des contrôleurs. Gardés pour les boutons du chat (choix retenu) :
  `trade join|decline`, `battle join [ghost|cobblemon]|decline|timer`.
- La notification d'un échange asynchrone reçu ne renvoie plus vers des commandes. L'API REST `/trades` est inchangée.
- TODO-23 clos (validé en jeu). Client compilé, tests verts, déployé. Non testé en jeu par Claude.
- Complément : `/phantasmon sendout` et `/phantasmon recall` retirés aussi ; les Ghost sortent et rentrent
  avec la touche H ou les touches d'équipe de Cobblemon sur l'overlay Ghost.

### 4.74 Overlay Ghost à jour en sortant du PC ; Méga-Gemmes reconnues (2026-10-05)

Deux bugs remontés en jeu.

- **Overlay pas à jour** après avoir mis un Pokémon dans l'équipe depuis le PC : l'overlay ne relisait l'équipe que
  toutes les 10 s. `GhostPartyHud.teamChanged()` force une relecture au tick suivant ; appelé à la fermeture du PC
  (`PhantasmonPcScreen.removed`) et à la fin d'un échange en direct.
- **Méga-Gemmes importées de Showdown non reconnues** : elles ne viennent pas de Cobblemon 1.8.1 mais de DeltaClient
  (le client de Cobblemon Delta, présent dans le modpack), qui les enregistre dans l'espace `cobblemon:` sous
  l'identifiant Showdown collé (`cobblemon:charizarditex`) et hors du tag `cobblemon:held/is_held_item`. L'import
  stockait `charizardite_x`. `CobblemonHeldItems.resolve` : chemin exact, sinon comparaison à la Showdown (minuscules,
  lettres et chiffres seulement, `slugConcat`) avec les objets proposés puis tout objet `cobblemon:`. Les Méga-Gemmes
  (classe `MegaStoneItem` de Delta, détectée par son nom) sont aussi proposées dans l'éditeur. Utilisé pour l'icône,
  le nom et l'objet posé sur le Pokémon de combat. Non vérifié : que la Méga-Évolution elle-même fonctionne dans un
  combat Ghost (dépend du support de Delta côté moteur).
- 1 test ajouté (55 tests client verts). Client compilé et déployé. Non testé en jeu par Claude.

### 4.75 Méga-Évolution et Retour primal visibles en combat (2026-10-05)

Étude (demande : pas de dépendance de plus) : les modèles / textures / animations Méga et
primaux viennent du pack de ressources **CCC_2.2** du modpack (déjà activé), qui choisit le modèle d'après les aspects
`mega`, `mega_x`, `mega_y`, `primal` ; les Méga-Gemmes viennent de DeltaClient. Cobblemon 1.8.1 gère la Méga-Évolution
dans le moteur mais ne fait que l'annoncer (`MegaInstruction` → `CobblemonEvents.MEGA_EVOLUTION`,
`FormeChangeInstruction` → `FORME_CHANGE`, dont le nom de forme ne garde que le dernier segment : `x`, `mega`,
`primal`) ; sur un serveur Delta, c'est son mod serveur qui pose l'aspect.

- Hôte (`GhostBattles`, abonnement aux deux événements, combats hébergés ici seulement) : aspect Méga d'après la gemme
  tenue (`FormeChangeVisual.megaAspect` : `…ite x` → `mega_x`, `…ite y` → `mega_y`, sinon `mega`, Méga-Rayquaza
  compris), `primal` pour le Retour primal ; ajouté aux aspects forcés du Pokémon de combat (gardé s'il est rappelé
  puis renvoyé), puis relayé à l'invité (`phantasmon:forme_change`, accepté par `RelayedPacketPolicy`).
- Effet (`BattleVisuals.transform`, chaque client) : son, double hélice de particules 1,2 s (arc-en-ciel ; rouge pour
  Groudon, bleu pour Kyogre), flash et gerbe au moment où le modèle change, puis cri.
- Tests : politique de relais et choix de l'aspect (56 tests client verts). Client compilé et déployé. Non testé en
  jeu par Claude.

### 4.76 Caméra de combat mise en scène — TODO-20 (2026-10-05)

Demande : des matchs mis en scène, avec une caméra qui change selon le moment du combat, et un bouton pour
reprendre sa caméra.

- `BattleCameraDirector` (appliqué par `CameraMixin` après les plans d'intro et de sortie de `BattleCinematic`) :
  - choix des attaques (`BattleMakeChoicePacket`) : plans tirés au hasard toutes les 4,5 à 8 s, jamais deux fois le
    même type de suite — orbite lente autour du milieu des deux Pokémon actifs, travelling bas le long du terrain,
    grue qui descend, par-dessus l'épaule d'un camp, gros plan trois-quarts face ; 30 % en coupe, sinon fondu 1,1 s ;
  - attaque (`ActionEffectPlayer.play`, hôte et invité) : derrière l'attaquant, panoramique vers la cible (3,2 s) ;
    gros plan si l'attaque vise le lanceur ; gros plan aux entrées en cours de combat et aux K.O. ;
  - la caméra est glissée hors des blocs vers ce qu'elle regarde.
- Touche **K** (`key.phantasmon.battle_camera`) : caméra libre ⇄ mise en scène, message dans la barre d'action ;
  captée aussi par-dessus l'écran de combat de Cobblemon (`ScreenKeyboardEvents`), qui reçoit les touches pendant les
  choix. Seuls les combats Ghost sont concernés (paquets passés par `CobblemonPackets.dispatchLocally`).
- Client compilé et déployé. Non testé en jeu par Claude.
- Retours (2026-10-05) : plans de 5 à 10 s ; fondus de 2 s ; plan « épaule » plus décalé (4,4 en arrière,
  2,5 sur le côté, 2,3 de haut) ; rayons et hauteurs proportionnels à l'écart entre les deux Pokémon (orbite
  3,5 + 0,75 × écart, travelling, grue) ; trois travellings ajoutés : passage en diagonale du terrain, contre-plongée
  au ras du sol à côté d'un Pokémon, spirale qui se resserre en montant.

### 4.77 Musiques de combat par pack de ressources — TODO-21 (2026-10-05)

Demande (sans expérience des packs de ressources) : déposer des fichiers dans un dossier, et les musiques
sont jouées au hasard. TODO-20 validé en jeu.

- `PhantasmonMusic` : aucun `sounds.json` à écrire — tout `.ogg` trouvé dans
  `assets/phantasmon/sounds/music/<dossier>/` d'un pack actif est un candidat (`ResourceManager.listResources`) ; le
  fichier est joué directement (`resolve` d'une `AbstractTickableSoundInstance` qui fabrique son `Sound`, en flux,
  non positionnel, curseur « Musique »). Dossiers : `lobby` (boucle tant que le lobby est ouvert), `intro` (la
  cinématique, puis `battle` à sa fin, ou tout de suite sans intro), `battle` (boucle, jamais deux fois le même
  morceau de suite), `victory` / `defeat` (une fois). Fondu de sortie de 1,5 s. Dossier vide = silence.
- `MusicManagerMixin` : la musique de Minecraft attend tant qu'une musique Phantasmon joue.
- `resourcepack-template/Phantasmon Music/` (pack_format 34, dossiers vides, `LISEZ-MOI.txt`), copié aussi dans
  l'instance de test. Effets sonores : reportés (TODO-21 réduit).
- Client compilé et déployé. Non testé en jeu par Claude (aucun fichier .ogg fourni).
- Complément (beaucoup de morceaux, goûts différents) : touche **N** (`key.phantasmon.music_skip`, aussi par
  -dessus le lobby, l'écran des musiques et l'écran de combat de Cobblemon) pour passer au morceau suivant, titre dans
  la barre d'action ; écran `PhantasmonMusicScreen` (onglets lobby / intro / combat / victoire / défaite, case à cocher
  et écoute par morceau), ouvert par le bouton **♪ Musiques** du lobby et par Mod Menu (« Configurer », entrypoint
  `modmenu`, Mod Menu en `modCompileOnly` : facultatif). Morceaux décochés enregistrés dans
  `config/phantasmon-music.json` (par joueur) et jamais tirés. Une vraie lecture (combat qui démarre...) coupe
  l'écoute en cours. Cause du silence du lobby : fichier `mt battle.ogg` (espace refusé par Minecraft).

### 4.78 Boutons Phantasmon sur l'écran de combat de Cobblemon (2026-10-05)

Demande : skip de musique, caméra cinéma / libre et chrono accessibles dans le menu de combat.

- `BattleScreenButtons` : trois boutons (« ♪ Musique suivante », « Caméra : cinéma / libre », « Activer le chrono » /
  « Chrono activé ») à droite sous la vignette adverse de `BattleGUI`, en combat Ghost seulement. Dessinés par
  `ScreenEvents.afterRender` et cliqués par `ScreenMouseEvents.allowMouseClick` (le clic ne va pas à Cobblemon), pas
  ajoutés comme widgets : Cobblemon reconstruit les siens à chaque sous-écran.
- `LiveBattleController.timerOn()` pour l'état du chrono. Client compilé et déployé. Non testé en jeu par Claude.

### 4.79 Musique d'intro, compte à rebours, jingles de fin (2026-10-05)

Retours de test.

- La musique d'intro s'arrêtait à la fin de son fichier, et la musique de combat attendait ce moment : elle part
  maintenant à la fin de l'animation d'intro (`BattleCinematic.tick`, `INTRO_END`), l'intro s'éteint en fondu.
- Le bouton du chrono, une fois activé, devient le compte à rebours du joueur (« ⏱ 42 s », rouge sous 10 s ; « Tour
  adverse » quand il n'a rien à choisir) — `LiveBattleController.timerSecondsLeft()`.
- Victoire / défaite : 10 s au plus, fondu compris (`Track.maxSeconds`). Plus tard, ces jingles deviendront
  probablement des effets sonores intégrés au mod (TODO-21).

### 4.80 Touches : plus que P et N (2026-10-05)

Demande : N ouvre maintenant le menu des musiques (`key.phantasmon.music_menu`) au lieu de passer au morceau
suivant ; retirées : la caméra de combat (K, remplacée par le bouton de l'écran de combat) et « sortir / rappeler »
(H, remplacée par R sur l'overlay Ghost). `PhantasmonCommands.toggleSendOut` et `PokemonCommandHandler.sendOutTeamLead`
supprimés (plus utilisés) ; l'écoute des touches par-dessus les écrans aussi. Textes d'aide mis à jour. Client
compilé, tests verts, déployé (avec les corrections du §4.79).

### 4.81 Plus de délai entre l'intro et le combat (2026-10-05)

Retour : 0 à 10 s d'attente variable entre la fin de l'intro et le début du combat. Cause : l'hôte ne
démarrait son moteur qu'à la fin de l'intro — premier démarrage de Showdown dans la session (espèces, objets chargés
dans GraalJS : plusieurs secondes), puis création du combat, puis relais vers l'invité.

- Showdown est préchauffé en arrière-plan dès l'ouverture du lobby, chez les deux joueurs (l'hôte n'est connu qu'au
  début du combat) — `BattleThread.ensureShowdown`.
- L'hôte démarre le combat dès le début de l'intro ; ce que le moteur envoie à sa propre interface est retenu
  (`hostHeld`, rempli sur le thread de combat, vidé au premier tick après `INTRO_END`) comme l'invité retient les
  paquets relayés. `GhostBattles.startHostedBattle` reçoit la destination de l'acteur hôte.
- Chrono : le délai de l'invité part de la fin de l'intro (il ne voit la demande qu'à ce moment-là).
- Client compilé, tests verts, déployé. Non testé en jeu par Claude.

### 4.82 Étude TODO-24 : régulations Smogon et clauses (2026-10-06)

Étude seule, voir `research/smogon-regulations.md` : pas d'API Smogon officielle, mais Pokémon Showdown publie ses
formats (`ruleset`, `banlist`) et ses tiers en JavaScript public, à jour ; Cobblemon en embarque une copie de mi-2024.
Deux familles de clauses : celles du moteur (Sleep Clause Mod, Endless Battle…) s'ajoutent au `ruleSet` du
`BattleFormat` ; celles d'équipe (Species, OHKO, Evasion, banlists, tiers) relèvent du validateur, jamais lancé par
Cobblemon — recommandation : validation par le backend au « Prêt » du lobby, données Showdown téléchargées et mises en
cache. Décisions attendues : formats proposés, niveau forcé ou non.

### 4.83 Formats de combat Smogon dans le lobby — TODO-24 (2026-10-06)

Choix retenu (décision D-25) : 20 formats en simple, choisis en commun dans le lobby, National Dex en premier ;
mise à jour des règles à chaque relance du backend ; Pokémon hors format entourés en rouge.

- **Backend** (`battle/format`) : `ShowdownDataSource` télécharge au démarrage `formats.js`, `formats-data.js`,
  `pokedex.js`, `items.js`, `moves.js`, `abilities.js` (play.pokemonshowdown.com) et `rulesets.ts` (dépôt Showdown),
  compare avec `phantasmon.showdown.cache-dir`, écrit et journalise ce qui a changé ; repli sur le cache puis sur la
  copie livrée (`resources/showdown/`, utilisée aussi par les tests, `update-on-start=false`). `ShowdownData` lit ces
  littéraux JavaScript avec Jackson en mode tolérant ; `BattleFormats` résout chaque format comme la table de règles
  de Showdown (règles composées, format parent, `!`, `+`/`-`, `= n`) ; `TeamValidator` : non-standard (Past en Gen 9…),
  bannissements (espèces, tiers dont ND, objets, talents, attaques), clauses Species / Nickname / OHKO / Evasion /
  Sleep Moves / Accuracy Moves / Same Type, Little Cup, taille d'équipe.
- **Lobby** : `BattleLobbySetFormat` (l'un ou l'autre, les deux plus prêts), `format_id`, `formats`,
  `own_team_issues`, `opponent_team_flags` ; « Prêt » refusé (`ERROR_BATTLE_TEAM_NOT_ALLOWED`) ; revérification au
  démarrage (Ghost relus) et à l'expiration du timer (`TEAM_NOT_ALLOWED`). `BattleSessionStarted.format` : règles de
  moteur et niveau ; 1v1 : le lead seul.
- **Client** : liste déroulante du format en bas à gauche du lobby (ouverte vers le haut, séparateurs Libre / National
  Dex / Gen 9), cases entourées en rouge (les siennes et celles de l'adversaire), raisons au survol de ses propres
  Pokémon, compteur dans le pied de page ; l'hôte ajoute les règles de moteur au `BattleFormat` et impose le niveau.
- Tests d'abord : 7 tests du validateur, 3 tests d'intégration du lobby (174 tests backend verts) ; client compilé,
  tests verts, déployé. Non testé en jeu par Claude ; le backend doit être relancé.
- Correctif (test en National Dex Gen 9) : les Méga-Gemmes n'étaient pas interdites. Showdown bannit une
  gemme à travers la forme Méga qu'elle donne (Gengarite : Méga-Ectoplasma est ND AG ; Lucarionite : Méga-Lucario est
  ND Uber) ; `TeamValidator.checkMegaStone` vérifie la forme Méga (champ `megaStone` des objets) contre les
  bannissements du format. Test ajouté (175 tests backend verts). Backend à relancer.

### 4.84 Cristaux Z — TODO-28 (2026-10-06)

Constat : aucun mod du modpack ne fournit de cristaux Z (ni Cobblemon 1.8.1, ni DeltaClient, qui a les Méga-Gemmes),
et un mod purement client ne peut pas ajouter d'objets. Le moteur de Cobblemon gère pourtant les capacités Z
(`ZPOWER_USED`, bouton Z de son écran de combat) et laisse d'autres fournisseurs déclarer l'objet tenu
(`HeldItemProvider`, premier fournisseur qui répond).

- `ZCrystals` : les 35 cristaux de Showdown (18 de type, 17 d'espèce), reconnus sous l'id Showdown (`firiumz`) comme
  sous la forme d'un import (`firium_z`).
- `GhostZCrystals` (fournisseur en priorité la plus haute) : un Ghost qui tient un cristal Z le tient « virtuellement »
  — `GhostBattlePokemonFactory` l'enregistre pour la copie de combat, le moteur reçoit son id Showdown ; les autres
  Pokémon restent à Cobblemon.
- Effet en combat : à `ZPOWER_USED`, hélice dorée, flash et cri sur les deux clients (même relais que la
  Méga-Évolution, sans changement de modèle).
- Affichage : icône Z de Cobblemon et nom (« Firium Z ») dans le PC, l'éditeur (cristaux ajoutés à la liste des
  objets), le lobby et l'overlay Ghost. Formats : les cristaux Z sont « Past » en Gen 9 (refusés), permis en National
  Dex — déjà couvert par la validation de TODO-24.
- TODO-24 clos (validé en jeu). Test client ajouté (58 tests verts) ; client compilé et déployé. Non testé en jeu.

### 4.85 Rôle administrateur — TODO-25 (2026-10-06)

Demande (décision D-26) : des admins listés dans un fichier, comme les ops ; des commandes en plus, pas de
touche.

- **Backend** (`admin/`) : `AdminService` lit `admins.txt` (`phantasmon.admin.file`, créé vide avec son mode
  d'emploi ; un pseudo par ligne, insensible à la casse ; relu dès que sa date change) et compare au pseudo de
  dernière connexion. `AdminController` : `GET /admin/me`, `GET /admin/players/{name}`, `POST /admin/battles/stop`
  (`LiveBattleService.adminStop` : combat en match nul `ADMIN_STOPPED` ou lobby annulé), `POST /admin/reboot`
  (`BackendRestarter` : fermeture puis relance du contexte Spring dans le même processus, arguments d'origine
  conservés par `PhantasmonBackendApplication`). `PokemonController` : les routes du PC acceptent un admin, les
  modifications passent au nom du propriétaire (`PokemonService.ownerOf`), `POST /pokemon?owner=` pour importer
  dans le PC d'un autre. Actions d'admin journalisées.
- **Client** : `AdminSession` (statut demandé après chaque connexion), `AdminClient`, `AdminCommands`
  (`/phantasmon admin pc|stopbattle|reboot [confirm]|ping|debug fingerprint`, `requires` admin, pseudos suggérés) ;
  `PhantasmonPcScreen` sur le PC d'un autre joueur (titre « PC de X (admin) », import dans son PC) ; `toggle-ping`
  et `debug` retirés des commandes des joueurs ; messages d'arrêt par un admin.
- `admins.txt` ignoré par git ; `MystAria_` ajouté au fichier du dépôt backend.
- Tests d'abord : 5 tests REST d'administration + 1 test WebSocket (181 tests backend verts) ; client compilé, tests
  verts, déployé. Non testé en jeu par Claude ; le backend doit être relancé.

### 4.86 Cinq intros de combat — TODO-26 (2026-10-06)

Demande, avec quatre vidéos de référence : plusieurs cinématiques d'intro inspirées des jeux Pokémon, jouées
au hasard, la même pour les deux joueurs, cinq en tout.

- **Backend** : `LiveBattleService` tire l'intro (`INTRO_COUNT` = 5) et l'ajoute aux deux `BattleSessionStarted`
  (`intro`). Test d'abord : `bothPlayersGetTheSameRandomIntro` (182 tests backend verts).
- **Client** : `BattleCinematic.Intro` (XY, SWORD_SHIELD, DIAMOND_PEARL, EMERALD, BLACK_WHITE), `startIntro` reçoit
  l'intro et la taille de sa propre équipe. Toutes gardent la même durée (5,5 s) : les retenues de paquets de l'hôte et
  de l'invité ne changent pas. Toutes partagent le plan « regards croisés » des 2 premières secondes et le flash final ;
  Noir/Blanc y ajoute une poussée de la caméra du monde vers le visage de l'adversaire (`zoomShot`).
- `PhantasmonBattleIntroScreen` : une scène par intro (voir `architecture/battle-engine.md`), avec ses sons ; notre
  propre dresseur en 3D (dos ou face à l'adversaire) dans Épée/Bouclier, Diamant/Perle et Émeraude ; aides communes
  (plateformes en ellipses, rayons, barres de balles, texte tapé). Ce qui suit les modèles 3D est avancé en z pour
  passer devant eux.
- `/phantasmon admin debug intro <nom>` : aperçu d'une intro seule (musique arrêtée à la fin).
- Client compilé, tests verts, déployé. Non vérifié en jeu par Claude ; le backend doit être relancé pour le tirage.

### 4.87 Premiers effets sonores — TODO-21 (2026-10-06)

Demande, avec trois fichiers .ogg : un son à l'ouverture du PC, un à sa fermeture, un sur les boutons qui
confirment (Prêt dans le lobby de combat et dans l'échange, Importer, Exporter, Éditer, Supprimer).

- `PhantasmonSounds` joue `assets/phantasmon/sounds/sfx/<nom>.ogg`, sans fichier à déclarer, rien si le fichier
  manque ; volume général, comme les clics de Minecraft. D'abord livrés par le pack de ressources comme la musique,
  puis, sur demande, **embarqués dans le mod** (`src/main/resources/assets/phantasmon/sounds/sfx/`, ~53 Ko) ;
  retirés du pack modèle et du pack installé.
- `pc_login` : première ouverture de `PhantasmonPcScreen` (pas au retour de l'éditeur) ; `pc_logout` : `onClose`
  (Échap, bouton fermer ; l'ouverture de l'éditeur ne le joue pas) ; `pressing_a` : Prêt (lobby, échange), Importer,
  Exporter, Éditer, Supprimer (bouton du bas et confirmation, à la souris ou avec Entrée).
- Les trois fichiers fournis sont renommés sans `_sound_effect`.
- Client compilé, tests verts, déployé. Non vérifié en jeu par Claude.
- Pack « Phantasmon Music » : icône Phantasmon (`pack.png`, copie de `assets/phantasmon/icon.png`, 128×128) dans le
  modèle et dans le pack installé.
- Libellé « Équipe Ghost » renommé « Équipe Phantasm » (« Phantasm team » en anglais) sur demande : titre de
  l'overlay d'équipe et choix d'équipe du lobby ; guides utilisateur et touches mis à jour.

### 4.88 Méga-Évolution, capacités Z et Téracristallisation mises en scène (2026-10-06)

Demande, avec une vidéo de la Méga-Évolution de X/Y : refaire ces animations pour un effet « whoua »,
avec particules et effets de caméra ; Méga comme dans le jeu, Téra avec un halo et des particules de la couleur du
type, Z au choix. TODO-17 (disque USB) retiré de la liste à sa demande.

- `BattleShowtime` (monde : particules, sons, caméra, halo Téra) et `ShowtimeOverlay` (calque 2D en triangles
  colorés, mélange additif pour la lumière ; le Pokémon reste au centre de l'écran, les effets sont dessinés autour).
  Méga 5,2 s, Primo 5,2 s, Z 3,8 s, Téra 4 s (déroulé dans `architecture/battle-engine.md`).
- Caméra : plans propres à chaque effet (orbite, plongée / contre-plongée, tremblement aux moments forts, travelling
  compensé pour le Z), fondus depuis et vers le plan du réalisateur de combat ; `GameRendererShowtimeMixin` pour le
  champ de vision (vertigo, « coups » au moment de l'éclatement) et pour dessiner le calque après tout le reste.
- `BattleGuiShowtimeMixin` cache l'écran de combat de Cobblemon (et nos boutons) pendant l'effet ; le HUD aussi.
- Téra : nouvel événement `TERASTALLIZATION` côté hôte, relayé comme les autres (`tera:<type>`) ; halo via le contour
  lumineux de Minecraft (`EntityGlowMixin` : `isCurrentlyGlowing` / `getTeamColor`), couleur du type qui scintille ;
  particules (poussière colorée, éclats de verre teinté, étincelles) ; gardé par Pokémon de combat, réappliqué à
  chaque entrée (`onSentOut`).
- L'hôte met le combat en pause pendant l'effet (`dispatchWaitingToFront`) : la suite du tour n'arrive qu'après,
  chez les deux joueurs.
- Ancienne hélice (`BattleVisuals.helix`) retirée ; le changement de modèle se fait au moment de l'éclatement.
- `/phantasmon admin debug spectacle <mega|primal|zmove|tera> [type]` : aperçu sur le Pokémon le plus proche (un
  Ghost sorti suffit), sans le modifier ; le halo d'aperçu s'éteint après 12 s.
- Cibles des mixins vérifiées dans les classes Minecraft / Cobblemon mappées ; client compilé, tests verts, déployé.
  Non vérifié en jeu par Claude.


### 4.89 Relecture des docs et icônes (2026-10-06)

La phase 9 est déclarée terminée ; TODO-2, 3, 7, 16 (machine de production), 21 (polissage) et 27 (lore) mis en
suspens (`status.md`, `known-issues.md`, plan CAD 4).

- Docs devenues fausses corrigées : LIM-3 (Méga-Gemmes de DeltaClient reconnues, Cristaux Z virtuels), LIM-7
  (échanges uniquement en direct depuis TODO-22), `/phantasmon admin debug fingerprint` partout où l'ancienne
  commande était citée (TODO-2, guides, configuration, CAD 2, D-18), notes du CAD 1 sur le PC (touche seule) et la
  sortie des Ghost (overlay de l'équipe Phantasm, R), rappel par la touche H retiré de `ghost-entities.md`.
- `openapi.yaml` : routes `/admin/*` (tag Administration, schéma `AdminPlayer`), paramètre `owner` de
  `POST /pokemon`, accès admin aux PC des autres joueurs ; YAML vérifié (références résolues). Toutes les routes
  des contrôleurs y figurent.
- Icônes : `assets/phantasmon/icon.png` était resté l'image du modèle Fabric (« cobblemon-addon-ghost-pvp-client »),
  et avait été copiée telle quelle en `pack.png`. Les deux viennent maintenant de `src/assets/logo/Phantasm_full_logo.png`
  (rognée au carré, 256×256) : icône du mod (Mod Menu) et du pack « Phantasmon Music » (modèle et pack installé).
  Client recompilé et déployé.

### 4.90 Phantasmon Network, étape N3 : Anchors et Hub côté client (2026-10-07)

Après le cahier des charges Network (`specifications/network-cahier-des-charges.md`) et les étapes backend N1
(Anchors, `V11`) et N2 (Global Hub en WebSocket), le client sait poser, voir et utiliser un Anchor. Nouveau paquet
`hub` :

- `HubCoordinates` (logique pure, 6 tests) : conversion locale ⇄ Hub par rotation exacte d'un quart de tour,
  appartenance au cube (centré en `x` / `z`, posé à `origin.y`), bornage au carré accepté par le backend. Test clé :
  deux Anchors orientés différemment donnent la même position Hub pour « deux blocs devant, un à gauche ».
- `HubClient` + DTO : `GET/POST /hub/anchors`, `/mine`, `DELETE`.
- `HubController` : liste des Anchors du serveur et de la dimension (rechargée toutes les 30 s, et à chaque
  changement de serveur ou de dimension), détection d'entrée / sortie à chaque tick, invitation dans le chat
  (D-29 : jamais d'entrée automatique sauf [Toujours ici], mémorisé dans `config/phantasmon-hub-autojoin.txt`),
  `HubMove` toutes les 2 ticks seulement si l'état a changé (hauteur au-dessus du sol cherchée sous les pieds, dans
  la hauteur du cube), chat `[Hub]`, arrivées et départs. Les membres distants et leur dernier état sont gardés
  pour les avatars de N4. Après une coupure, retour dans le Hub sans nouvelle invitation si le joueur y était.
  Un `HubJoin` refusé (Hub plein…) n'arrive que comme `Error` : l'attente est abandonnée au bout de 5 s.
- Rendu : carré de particules violettes au sol + piliers de 3 blocs aux coins (toutes les 10 ticks, à 48 blocs),
  nom flottant au-dessus du centre (`WorldRenderEvents.AFTER_ENTITIES`, même technique que le « ! » des intros).
- `HubCommands` : `/phantasmon hub …` et le raccourci `/hc`. `GhostSession` route les messages `Hub*` vers le
  contrôleur et expose `serverFingerprint()`. 10 codes `ERROR_HUB_*` traduits, 32 clés FR/EN.

Client compilé (64 tests verts) et déployé. Pas encore testé en jeu.

### 4.91 Phantasmon Network, étape N4 : avatars des joueurs distants (2026-10-07)

N3 validée en jeu. Les membres du Hub venus d'autres serveurs ont maintenant un corps :

- `HubAvatarEntity` : sous-classe de `RemotePlayer` (modèle de joueur vanilla et animation de marche gratuits),
  ajoutée au seul `ClientLevel` avec un identifiant négatif (à partir de -2 000 000, loin de ceux du serveur).
  `noPhysics`, non ciblable (`isPickable`), non poussable, insensible aux dégâts. Pseudo suivi de `[Hub]` (jamais le
  serveur d'origine). Un faux joueur n'a pas de `PlayerInfo` dans la connexion : `getSkin()` est surchargé.
  `RemotePlayer.updatePlayerPose()` est vide en 1.21.1 : la pose (debout, accroupi, nage, élytres) est posée à la
  main à chaque état reçu.
- `HubAvatars` : un avatar par membre ayant déjà bougé, placé par `HubCoordinates.toLocal` dans l'Anchor par lequel
  le joueur local est entré. Mouvement lissé par `lerpTo` / `lerpHeadTo` sur 3 ticks (comme les joueurs réseau
  vanilla). Hauteur : premier bloc solide à ± 4 blocs du sol de l'Anchor local, plus le `y_offset` mesuré par le
  client distant. Skin : profil Mojang (`MinecraftSessionService.fetchProfile`, avec les textures) puis
  `SkinManager.getOrLoad`, hors du fil client, gardé en cache pour la session ; skin par défaut en attendant.
- `HubController` crée, déplace et retire les avatars sur `HubJoined`, `HubPlayerEnter` / `Move` / `Leave`, et les
  efface tous sur `HubLeft`, coupure ou départ du monde. Un `HubJoined` arrivé après les 5 s d'attente compte
  quand même (Anchor où se trouve le joueur).

API vérifiées par `javap` sur le jar Minecraft remappé (`RemotePlayer`, `SkinManager.getOrLoad`,
`Entity.lerpTo` / `lerpHeadTo` / `setSharedFlag`, `ClientLevel.removeEntity`, authlib 6.0.54). Client compilé
(64 tests verts) et déployé. Pas encore testé en jeu ; risque connu : les mods de la modpack qui parcourent
`level.players()` verront ces faux joueurs.

### 4.92 Anchors personnels (D-30) et avatars invisibles (2026-10-07)

Retour de test sur N4 : les avatars n'apparaissent pas, et MystAria_ voit l'Anchor de TestPlayer2 dans son monde.
**Erreur de conception** : un Anchor n'est pas un lieu public du serveur, c'est la zone qu'un joueur place **pour lui
seul** pour se connecter au Global Hub (D-30).

- **Cause des avatars absents** (logs du backend et du client) : les deux comptes avaient la même empreinte
  (`testsession`) et la même dimension ; le backend n'envoyait jamais l'avatar d'un joueur aux membres de même
  empreinte et même dimension (« 0 joueur(s) d'autres serveurs »). Avec des Anchors personnels, cette règle n'a plus
  de sens : deux joueurs d'un même serveur sont chacun dans leur Anchor, n'importe où.
- Backend : `HubJoin` sans paramètre (toujours l'Anchor du joueur), liste par serveur retirée, nom non unique
  (`V12`), chaque membre reçoit tous les autres.
- Client : seul `GET /hub/anchors/mine` (dessiné seulement sur son serveur et sa dimension), `anchor delete here`
  retiré, invitation « Vous êtes dans **votre** Anchor ». Avatars : masqués seulement si le vrai joueur est chargé à
  moins de 2 blocs de l'emplacement de l'avatar (revérifié toutes les 10 ticks) ; UUID d'entité dérivé de celui du
  joueur (`HubAvatarEntity.entityUuid`), car un `ClientLevel` refuse une seconde entité au même UUID que le vrai joueur.

Backend : tests du Hub adaptés (anchors personnels, joueurs du même serveur reçus). Client compilé et déployé.

### 4.93 D-30 corrigée : Anchors partagés au sein d'un serveur, jamais entre serveurs (2026-10-07)

Précision juste après 4.92 : « deux serveurs ne se partagent pas leurs Anchors, mais un serveur partage ses
Anchors entre ses joueurs » (J1 et J2 sur S1 : J2 voit et utilise l'Anchor de J1 ; J3 et J4 sur S2 ne le voient
pas). Les Anchors « personnels » de 4.92 étaient un contresens. D-30 réécrite.

- Backend : retour de `GET /hub/anchors` (par empreinte et dimension), de `HubJoin { anchor_uuid }` (tout Anchor du
  serveur et de la dimension du joueur) et du nom unique par serveur. `V12` était déjà appliquée sur la base de dev
  (redémarrage de 19:16) : conservée, et annulée par `V13`, qui numérote d'abord les noms en double puis recrée les
  deux index. Tests réécrits sur le scénario J1 à J4 (un joueur entre par l'Anchor d'un autre du même serveur ; un
  joueur d'un autre serveur est refusé même avec l'UUID).
- Ce qui reste de 4.92, et qui était la vraie cause des avatars absents : le backend envoie chaque membre à tous les
  autres (plus de filtrage par empreinte + dimension) ; le client masque un avatar seulement si le vrai joueur est
  chargé à moins de 2 blocs de son emplacement (même Anchor) ; UUID d'entité dérivé.
- Client : liste des Anchors du serveur, invitation « Vous êtes dans l'Anchor … », `anchor delete here` rétabli,
  `ERROR_HUB_ANCHOR_NAME_TAKEN` de nouveau traduit. Compilé et déployé.

### 4.94 Avatars : couche supérieure du skin, cape et collisions (2026-10-07)

N4 validée en jeu, avec deux manques : ni couche supérieure du skin ni cape sur les avatars, et pas de
collision avec eux.

- **Skin** : le rendu vanilla n'affiche chapeau, veste, manches, jambes et cape que si `Player.isModelPartShown` les
  autorise, d'après la donnée synchronisée `DATA_PLAYER_MODE_CUSTOMISATION`, que le serveur envoie pour un vrai
  joueur et qui restait à 0 pour un avatar. Le client envoie maintenant son propre masque (Options → Personnalisation
  du skin, `Options.isModelPartEnabled`) dans `HubMove` (`skin_parts`, 0 à 127, validé par le backend) et l'avatar
  l'applique ; tout est affiché par défaut. La cape vient des textures du profil Mojang déjà chargées par
  `SkinManager.getOrLoad`.
- **Collisions** : comme entre joueurs Minecraft — ils ne se bloquent pas, ils se poussent. Côté client,
  `LivingEntity.pushEntities` pousse le joueur local contre toute entité `Player` poussable dans sa boîte (vérifié par
  `javap`) ; l'avatar n'est donc plus `noPhysics` et redevient `isPushable`. Il n'est jamais déplacé par la poussée
  (sa position vient du Hub) : c'est le joueur local qui l'est, et le joueur distant est poussé de la même façon par
  l'avatar de ce joueur sur son propre client. L'avatar reste non ciblable (pas de coup).

Backend : test WebSocket étendu (`skin_parts` relayé, 128 refusé). Client compilé et déployé.

### 4.95 Phantasmon Network, étape N5 : les Ghost dans le Hub (2026-10-07)

Skin, cape et collisions validés. Dernière étape du jalon 1 : le Ghost sorti d'un membre le suit dans le Hub.

- **Backend** : `websocket.GhostPayloads` (données de rendu d'un Ghost, extraites du handler) sert au groupe serveur
  (`withPosition`) et au Hub (`withoutPosition` : aucune clé `position`, les vraies coordonnées ne quittent pas le
  serveur). `HubService` envoie `HubGhostSpawn` aux autres membres quand un membre sort un Ghost
  (`onGhostSentOut`, appelé par le handler) ou entre dans le Hub avec un Ghost déjà sorti, `HubGhostDespawn` sur tout
  rappel (`onGhostRecalled`, appelé par `GhostRecall` : rappel, échange, début de combat), et met le Ghost de chaque
  membre dans son entrée de `HubJoined` (`ghost`). Deux tests WebSocket de plus (199 au total).
- **Client** : `HubAvatars` a sa propre instance de `GhostEntityManager`, indexée par l'UUID d'**entité** de l'avatar
  (`HubAvatarEntity.entityUuid`) : `level.getPlayerByUUID` y trouve l'avatar comme un vrai propriétaire, donc suivi,
  balade, sortie et rappel de Poké Ball fonctionnent sans une ligne de plus. Un Ghost du Hub n'existe que tant que
  son avatar est affiché (avatar masqué = vrai joueur sur place, dont le vrai Ghost est déjà affiché par le groupe
  serveur) ; il est recréé avec l'avatar. `HubController` route `HubGhostSpawn` / `HubGhostDespawn` et le champ
  `ghost` de `HubJoined`, et fait tourner ces Ghost à chaque tick.

Client compilé et déployé. À valider en jeu : c'est la validation du jalon 1.

### 4.96 Ghost en double dans le Hub (2026-10-07)

Retour de test sur N5 : la sortie d'un Ghost le fait apparaître en double, le rappel retire les deux, et quand le
joueur quitte le Hub l'un des deux reste.

- **Configuration du test** (journal du backend) : MystAria_ et TestPlayer2 sur la même empreinte (`testsession`) et
  entrés tous les deux par `TestPlayer2Anchor`. Chacun voit donc l'autre pour de vrai, avec son vrai Ghost (groupe
  serveur) ; l'avatar et le Ghost du Hub devaient être masqués. Les symptômes sont exactement « vrai Ghost + Ghost du
  Hub » : le rappel retire les deux, la sortie du Hub ne retire que celui du Hub.
- **Cause** : `HubAvatars.isDouble` comparait la position du vrai joueur à l'emplacement *calculé* de l'avatar, à
  moins de 2 blocs en 3D. La hauteur de l'avatar vient de `groundY`, qui prend le premier bloc solide en partant de
  4 blocs au-dessus du sol de l'Anchor : une dalle, une clôture ou un muret dans l'Anchor surélève l'avatar, l'écart
  dépasse 2 blocs, l'avatar et son Ghost restent affichés.
- **Correction** : l'avatar (et donc son Ghost) est masqué dès que le vrai joueur est chargé et se tient dans le cube
  de l'Anchor par lequel ce client est entré dans le Hub — même Anchor, même emplacement par construction, sans calcul
  de hauteur. Logs `Hub avatar of … shown` / `hidden` ajoutés pour les prochains diagnostics.

Client compilé et déployé.

### 4.97 Jalon 1 de Phantasmon Network terminé (2026-10-07)

N5 validée en jeu avec deux empreintes différentes (deux mondes solo = deux serveurs). Le « doublon »
de 4.96 venait de la configuration de test : les deux mondes partageaient l'empreinte forcée `testsession`, le
groupe serveur du Core affichait donc le Ghost de l'autre à ses coordonnées relayées en plus du Ghost du Hub
(précaution ajoutée à `testing-and-qa.md`).

Jalon 1 « Hub social minimal » livré : Anchors partagés par serveur (D-28, D-30), invitation avant d'entrer (D-29),
Global Hub de 50 joueurs, avatars des joueurs distants (skin complet, cape, poses, poussée entre joueurs), leurs Ghost,
chat du Hub. Suite possible : jalon 2 du cahier des charges (échange et combat avec un avatar par la roue, émotes).

### 4.98 Phantasmon Network, jalon 2 : échanger et combattre avec un joueur d'un autre serveur (2026-10-07)

Lancement du jalon 2, sans les émotes (TODO-32). Périmètre : échange et combat avec un avatar.

- **Constat** : le backend n'a rien à changer — les invitations en direct ne vérifient que la connexion de la cible,
  jamais le groupe serveur. Un test WebSocket le fixe (`playersOfTwoServersMetInTheHubCanInviteEachOtherToTradeAndBattle`).
- **N6, roue sur un avatar** : la touche R de Cobblemon trouve bien l'avatar (`traceFirstEntityCollision` ignore
  `isPickable`) mais demande ses options au serveur Minecraft, qui ne connaît pas cette entité et ne répond jamais.
  `PartySendBindingMixin` repère maintenant d'abord un avatar visé (`HubAvatars.aimedAvatar` : 10 blocs, un bloc
  devant l'arrête) et ouvre localement `InteractWheelGUI` avec les deux entrées Ghost
  (`GhostWheelOptions.openOnAvatar`, titre = pseudo), en remettant l'état de la touche comme pour la sortie d'un Ghost.
- **N7, avatar comme adversaire** : `HubAvatars.playerOrAvatar` (vrai joueur chargé, sinon son avatar) remplace
  `level.getPlayerByUUID` dans `BattleVisuals` (placement des Pokémon), `BattleCinematic` (3 plans), le lobby (modèle 3D)
  et l'intro ; la doublure de l'intro (`IntroTrainer`) prend le skin de l'avatar, la connexion n'ayant pas de
  `PlayerInfo` pour un joueur d'un autre serveur.
- Limite LIM-12 : quitter le Hub en pleine partie fait disparaître l'avatar chez l'autre ; la partie continue.

Client compilé et déployé ; backend 200 tests. À valider en jeu (N8).

### 4.99 Jalon 2 terminé ; particules des Anchors pendant la pause (2026-10-07)

Jalon 2 validé en jeu (échange et combat entre deux serveurs). Les modèles Méga et Kyurem restés au
modèle de base chez l'invité venaient de son instance : pack de ressources CCC 2.2 présent mais non activé (LIM-13,
les modèles dépendent des packs de chaque client).

Bug signalé : en restant près d'un Anchor, jeu en pause (menu Échap, monde solo), les particules du contour
s'accumulent et font ramer à la reprise. En pause, le moteur de particules ne vieillit plus les particules mais les
ticks client continuent : `HubController` ajoutait ~100 particules toutes les 10 ticks qui ne disparaissaient pas.
Le contour n'est plus dessiné tant que `Minecraft.isPaused()`. Client compilé et déployé.

### 4.100 Spectateurs d'un combat Ghost et combat solo admin (2026-10-07)

Demande : pouvoir regarder un combat « comme dans Cobblemon », puis, en cours de route, une commande admin
pour combattre contre soi-même.

- **Spectateurs (D-31)**. Cobblemon n'envoie le combat aux spectateurs que depuis le serveur
  (`SpectateBattleHandler` : `BattleInitializePacket(battle, null)` + chat, puis `sendSpectatorUpdate` à chaque mise à
  jour publique). Le combat Ghost tourne sur l'hôte sans serveur : `PokemonBattleSpectatorMixin` capte
  `sendSpectatorUpdate` et `GhostBattles` le route vers `LiveBattleController`, qui l'encode et l'envoie au backend
  (`BattleSpectatorPacket`) seulement s'il y a des spectateurs ; pour chaque arrivant, rattrapage construit sur le fil
  du moteur (`GhostBattles.spectatorCatchUp`), mis en attente si le moteur n'a pas encore démarré (intro). Les
  animations d'attaque et Méga / Primo / Z / Téra suivent le même chemin. Le spectateur ignore tout paquet antérieur
  au rattrapage, rejoue le reste dans l'interface de Cobblemon (mode spectateur grâce au camp vide), lance la musique
  de combat ; le bouton Retour de Cobblemon termine son combat local : détecté au tick → `BattleSpectateLeave`.
  Roue : entrée « Regarder le combat Ghost » (ouest, icône `spectate_battle` de Cobblemon), sur un joueur et sur un
  avatar du Hub. Backend : liste de spectateurs par combat, regarder occupe le joueur, fin du combat ou déconnexion
  prévenues ; 3 tests.
- **Combat solo (D-32)** : `/phantasmon admin battle solo` → `BattleSoloStart` → `LiveBattle` dont hôte et invité
  sont l'admin, adversaire « miroir » (uuid dérivé) avec la même équipe Ghost, format Libre, pas d'enregistrement.
  Côté client, `GhostBattles.startHostedBattle(..., guestIsAi)` : le camp du miroir choisit par l'IA aléatoire de
  Cobblemon dès que le moteur lui envoie une demande (`BattleMakeChoicePacket`), code commun avec le choix
  automatique du chrono (`autoChoose`). 3 tests backend.

Cibles et constructeurs Cobblemon vérifiés par `javap` (`sendSpectatorUpdate`, `getChatLog`,
`BattleInitializePacket(PokemonBattle, BattleSide)`). Client compilé ; déployé sur l'instance locale et, la machine
serveur étant injoignable en SSH, sur l'instance de repli « Cobblemon 2 ».

### 4.101 Le terrain d'un combat visible sans le regarder (2026-10-07)

Bug signalé en jeu : dans le Hub, les Pokémon d'un joueur en combat n'apparaissaient que chez ceux qui
regardaient le combat en spectateur. Les scènes de combat (`BattleVisuals`) n'existaient que chez les deux joueurs et
les spectateurs, alors que dans Cobblemon tout joueur proche voit le terrain. Choix retenu : témoins = même serveur
+ Global Hub, scène complète (D-33).

- **Backend** : `LiveBattleService` tient par combat la liste des témoins (groupe serveur de l'hôte ou de l'invité,
  membres du Hub si l'un des deux y est ; ni joueurs ni spectateurs), réévaluée chaque seconde et avant chaque paquet
  du flux. L'hôte apprend les arrivées (`BattleFieldViewerJoined`) et départs ; le flux spectateur est recopié aux
  témoins (`BattleFieldPacket`) ; `BattleFieldEnded` (`OUT_OF_RANGE`, `SPECTATING`, fin du combat). 2 tests.
- **Hôte** : envoie son flux spectateur dès qu'il a un spectateur ou un témoin ; rattrapage d'un témoin =
  `BattleInitializePacket` sans camp, sans historique du chat (`GhostBattles.fieldCatchUp`).
- **Témoin** : `BattleFieldScenes`, une scène par combat, indépendante de la sienne : Pokémon devant le dresseur ou son
  avatar (`HubAvatars.playerOrAvatar`), à 7 blocs devant l'autre dresseur si l'un manque, sorties en attente si aucun
  n'est chargé. Sortie et rappel factorisés dans `BattleVisuals.sendOutEntity` / `recallEntity` ;
  `ActionEffectPlayer.Scene` laisse jouer les animations d'attaque contre ces entités sans toucher à la caméra ;
  `BattleShowtime.playInWorld` joue l'apogée des Méga / Z / Téra sans caméra, son positionnel, lueur Téra conservée
  au retour du Pokémon. Devenir spectateur efface la scène de loin sans rappel.

Client compilé et déployé ; backend 208 tests. À valider en jeu.

### 4.102 Construction du Global Hub : schematic en blocs client (2026-10-08)

Demande : poser un Anchor y bâtit, chez chaque client, la construction du Hub tirée d'un schematic du
backend, en faux blocs que le serveur Minecraft ne connaît pas (D-34, jalon « Hub bâti », étapes H0 à H4).

- **Backend** : `HubSchematicService` (lecteur NBT minimal `NbtReader`) refuse de démarrer sans exactement un
  `.schem` / `.litematic` de 21 × 21 × 21 dans `hub_schematics/hub_global/` ; `GET /hub/schematic` et
  `/hub/schematic/file`. Arène par défaut et fixtures de test générées par `scripts/generate_hub_schematics.py`.
- **Lecture** : `HubSchematic` lit Sponge v1 à v3 (palette + varints) et Litematica (toutes les régions, états
  compactés sur des `long`, taille négative) avec `net.minecraft.nbt` seulement, testé ; `HubBuildLayout` place et
  tourne la construction (centre du bas sous les pieds, +Z = avant de l'Anchor), testé.
- **Pose** : `HubBuilds` télécharge le fichier (cache par SHA-256 dans `config/phantasmon-hub-schematics/`),
  convertit les noms en blocs du client (inconnus → air) et pose les blocs non-air par `setBlock` côté client : le
  moteur du jeu s'occupe du rendu, de la lumière, des shaders et des collisions. Un chunk renvoyé par le serveur
  (événement de chargement de Fabric) est rebâti au tick suivant ; une mise à jour de bloc du serveur sur un faux bloc
  est mise de côté (`ClientLevelHubBuildMixin`) et rendue à la suppression de l'Anchor. Le joueur qui pose l'Anchor
  est remonté sur le sol qui apparaît sous ses pieds.
- **Interactions** (`MultiPlayerGameModeHubBuildMixin`) : faux blocs incassables, clic droit jamais envoyé au
  serveur ; portes, trappes et portillons ouverts localement avec leur son ; données des blocs à contenu (panneaux…)
  chargées au mieux.
- **Pose d'un Anchor** : refusée si le cube 21 × 21 × 21 à partir des pieds n'est pas entièrement vide.
- Limite LIM-14 (le serveur voit le joueur flotter), acceptée.

Client compilé et déployé ; backend testé. À valider en jeu.

### 4.103 Plusieurs hubs créés par les admins (2026-10-08)

Construction du Hub (4.102) validée en jeu. Un TODO est noté sur le sol du schematic (affichage entre le sol
du serveur et celui du hub, TODO-33) et demande plusieurs hubs (D-35).

- **Backend** : table `hubs` (V14 ; l'ancien Global Hub devient `global`, Anchors rattachés), `HubCatalogService`
  (création avec dossier `hub_<nom>/`, suppression avec Anchors et archivage du dossier, rechargement du schematic avec
  les contrôles du démarrage ; hub sans schematic accepté), `HubCatalogController` (`GET /hubs`,
  `/hubs/{name}/schematic/file`, `/admin/hubs…`), `HubCatalogChanged` diffusé à tous. Anchors : un par joueur et par
  hub, refus des chevauchements (`HubBox`, mêmes calculs que le client). `HubService` : membres, visibilité, chat et
  limite de 50 par hub ; tailles par hub pour `HubMove`. Combats vus de loin : membres du même hub seulement.
  `phantasmon.hub.anchor-size` supprimée. 218 tests.
- **Client** : `HubCoordinates` et `HubBuildLayout` à trois dimensions (zone non cubique tournée avec l'Anchor),
  `HubBuilds` une construction par hub (cache par SHA-256), contour rectangulaire, nom du hub sur l'étiquette et dans
  l'invitation. Commandes : `hub anchor create <hub> [nom]` (hubs suggérés d'après `GET /hubs`, relu après 10 s ou à
  chaque `HubCatalogChanged`), `delete <hub>`, `info` (liste), `hub list` ; admin `hub create|delete|reload`. 70 tests.

Client compilé et déployé ; à valider en jeu.

### 4.104 Commandes admin absentes après une connexion en cours de partie (2026-10-08)

Bug signalé en jeu : connecté au backend en pleine partie (`/phantasmon login`), MystAria_ (admin) ne voyait pas
`/phantasmon admin`. Fabric copie les commandes client dans l'arbre de complétion du chat **une seule fois**, à la
réception de l'arbre de commandes du serveur, en ne gardant que celles dont le `requires` est vrai à ce moment ; le
statut admin, demandé au backend après la connexion, arrivait trop tard. Fabric API 0.116 (1.21.1) n'a pas encore
`ClientCommands.refreshCommandCompletions()` : `ClientPacketListenerCommandsMixin` garde le dernier arbre reçu et
`CommandTreeRefresher` le rejoue (`handleCommands`) dès que `AdminSession` change d'avis — les commandes admin
apparaissent aussitôt, et disparaissent si le statut retombe. Client compilé et déployé.

### 4.105 Vocal dans les hubs avec Simple Voice Chat (2026-10-09)

Demande : les joueurs d'un hub s'entendent comme sur un même serveur avec Simple Voice Chat, par le backend,
le mod restant facultatif (D-36).

- **Constat** dans le code de Simple Voice Chat (dépôt de référence, et le jar 2.5.35 du modpack) : le micro ne
  démarre et les voix ne se jouent qu'une fois connecté au serveur vocal du serveur Minecraft. La
  limite (LIM-15) est acceptée, avec la voix en 3D depuis l'avatar.
- **Backend** : `HubVoiceState` (JSON) et trames binaires `HubVoice` relayées aux membres du même hub qui ont la voix
  (`HubService.relayVoice`, `SessionRegistry.sendBinary`), budget de 60 trames/s à part du limiteur général
  (`handleBinaryMessage`). 2 tests WebSocket ; 220 tests.
- **Client** : `voicechat-api` 2.5.0 en `compileOnly`, point d'entrée `voicechat` →
  `compat.voicechat.PhantasmonVoicechatPlugin` (seule classe qui touche l'API) : `ClientSoundEvent` encodé en Opus et
  envoyé ; décodeur + canal d'entité par orateur sur son avatar, catégorie de volume « Hub Phantasmon ».
  `voice.HubVoice` (sans classe Simple Voice Chat) gère l'état, les trames, les messages. `"suggests"` dans
  `fabric.mod.json`. Au passage : les envois WebSocket du client sont sérialisés (le `WebSocket` de Java refuse un
  envoi pendant le précédent ; plusieurs threads envoyaient déjà).

Client compilé et déployé ; à valider en jeu (avec et sans Simple Voice Chat).

### 4.106 Backend déployé sur Ubuntu, clients basculés (2026-10-19)

Le backend quitte la machine de dev pour le serveur Ubuntu `server-linux` (service systemd, PostgreSQL 18, base de
dev migrée), publié en HTTPS par Tailscale Funnel : `https://server-linux.example.ts.net` (guide backend
`guides/deploying-ubuntu.md`, script `scripts/deploy-ubuntu.sh`). Sauvegarde quotidienne de la base (timer systemd,
14 jours + hebdomadaires 92 jours). Côté client : `BackendUrlFile.DEFAULT_URL` pointe sur cette adresse, et le
`config/phantasmon.json` des instances de test a été mis à jour. Client compilé et déployé.

### 4.107 Découpage : Cobblemon Battle Showtime (2026-10-29, D-37)

Découpage de Phantasmon en mods demandé. Premier découpage : la mise en scène des combats devient le mod client
**Cobblemon Battle Showtime** (`../Cobblemon-Battle-Showtime`), qui ne dépend que de Cobblemon. Y partent la cinématique de
lancement et ses 5 intros, la caméra de combat, les spectacles Méga / Primo / Z / Téra, les boutons de l'écran de
combat et 4 mixins. Phantasmon lui fournit sa scène (`BattleStage`), ses avatars de hub, ses halos et ses boutons
(`ShowtimeBridge`), et démarre lui-même la musique de l'intro. Deux jars séparés, Showtime obligatoire ; Phantasmon
se compile contre le Maven local. Les aperçus passent à `/showtime preview`. Combat Phantasmon à valider en jeu
(identique à avant) avant la phase S2 (combats Cobblemon classiques).

Le même jour, deux compléments. **Musiques** : elles passent dans Showtime (`BattleMusic`, réglages,
mixin de la musique de Minecraft, bouton « musique suivante », modèle de pack « Cobblemon Battle Showtime Music ») ;
Showtime joue l'intro puis le combat, Phantasmon pilote toujours lobby, victoire, défaite et garde son écran N.
**Déploiement** : plus de machine distante ; le script installe les deux jars dans chaque instance CurseForge locale
qui contient déjà l'un des deux mods (instances « … - MystAria_ » et « … - TestPlayer2 »). Le backend reste sur le
serveur Ubuntu.

**Phase S2 de Showtime (même jour)** : les combats Cobblemon classiques sont mis en scène, sans mod serveur. Showtime
écoute, après Cobblemon, ses gestionnaires de paquets de combat (début, choix, entrée, K.O., messages, fin) et retrouve
les Pokémon du serveur par l'identifiant que le paquet d'apparition donne à l'entité client. PvP : intro tirée au
hasard (le combat démarre derrière, l'écran de combat revient à la fin) puis musique ; dresseur PNJ : caméra et
musique ; sauvage : rien. Attaques filmées depuis les messages `cobblemon.battle.used_move(_on)`, Méga / Z / Téra
depuis `cobblemon.battle.mega|zpower|terastallize` (sans pause : le serveur n'attend pas). Phantasmon marque les
paquets de ses combats Ghost (`CobblemonPackets.dispatching`, `ShowtimeHooks.setForeignPacketCheck`) pour ne pas être
filmé deux fois.

Test en jeu : intros, caméra, combats sauvages intacts OK ; seule la musique manquait en classique. Cause : le serveur envoie sa musique de combat (`BattleMusicPacket`) et Cobblemon bloque tout autre son « Musique » tant qu'elle joue. Correctif : dans un combat mis en scène, la musique de Cobblemon cède la place quand le pack de ressources fournit la nôtre (`ClassicBattleMusicHandlerMixin`) ; sans pack, celle de Cobblemon reste.

**Phase S3 de Showtime (même jour)** : réglages par type de combat (`config/cobblemon_battle_showtime.json`, écran Mod Menu),
volume propre des musiques, menu des musiques de Showtime (touche N, qui passe de Phantasmon à Showtime ; Phantasmon y
branche son propre écran par `ShowtimeHooks.setMusicScreen`), et un petit lecteur dans l'écran de combat à la place
du bouton « musique suivante » : titre qui ouvre la liste des morceaux, volume − / barre / +, morceau suivant.

### 4.108 Pokémon téracristallisés d'office (2026-11-24)

Demande des joueurs de la Ligue. Dans l'éditeur du PC, une case « Téracristallisé » à côté du type Téra (clé
`pre_tera` dans `data`, booléen vérifié par `PokemonLegalityService`) ; la fiche affiche « d'office » après le type.

- **Combat** : l'hôte ajoute la règle Showdown `Phantasmon Pre Tera = <uuids>` (`PreTerastallization`, extension
  installée par `ShowdownExtensions`). Au début, l'équipe d'un Pokémon marqué perd la Téracristallisation ; à sa
  première entrée, il se téracristallise comme la vraie (`actions.terastallize` : message, type, mécaniques, effet
  Showtime). Elle passe la Terastal Clause (choix retenu) : la clause n'empêche que les Téracristallisations
  choisies en combat.
- **Lobby** (backend, `TeamValidator`, tous formats, Libre compris) : un seul par équipe (`PRE_TERA_TWICE`), pas avec
  une Méga-Gemme utilisable ni un Cristal Z (`PRE_TERA_ITEM`).
- **Bugs trouvés au test** : sans type Téra choisi, le Pokémon prenait celui de l'espèce aléatoire du Pokémon vierge
  (`GhostBattlePokemonFactory` donne maintenant le type d'origine) ; chez l'hôte, l'effet Téra partait avant les
  paquets retenus pendant l'intro et le début du combat effaçait le halo (il suit maintenant la même file, `hostHeld`).

### 4.109 Choix refusé en combat double (2026-12-01, BUG-9)

En double, un choix refusé pour le 2e Pokémon renvoyait le joueur au choix du 1er, mais Cobblemon gardait le choix
déjà accepté du 1er : le choix suivant s'ajoutait derrière, et l'attaque du 1er Pokémon partait pour le 2e
(« move 0 » côté Showdown, le Pokémon ne faisait rien). `battle/ChoiceRollback` remet la liste des réponses de
l'acteur comme avant le choix refusé ; `GhostBattles.applyChoice` et `autoChoose` (chrono, IA) passent par lui.
Pourquoi l'interface a laissé cliquer une attaque refusée (Mouchoir Choix) n'est pas établi : le correctif couvre
tout refus, quelle qu'en soit la cause.

### 4.110 Rien sans adresse de backend (2026-12-03, BUG-10)

Un joueur sans adresse de backend a ouvert la page Tournois d'Events depuis le menu H : `PhantasmonApi.get` a résolu
le chemin sur une `BASE_URL` nulle et le jeu a planté. Plutôt que de protéger chaque page, plus rien du mod n'agit
tant que l'adresse n'est pas saisie : `network/BackendGate` (`open()`, `check()` avec un message dans le chat) garde
le menu (Paramètres seuls), les touches P et K, la roue d'interaction, l'overlay de l'équipe Phantasm et les racines
de commandes (`requires` sur chaque racine `phantasmon` et sur `hc` : Brigadier fusionne les racines du même nom).
`PhantasmonApi` offre `isBackendSet()` et `requireBackend()` aux extensions ; `get`, `post` et `delete` renvoient un
futur en échec au lieu de planter. Côté Events : commande `/phantasmon event`, touche des tournois, touches du jeu de
trahison (carte, MJ, menu), et la page Tournois n'est visible qu'une fois connecté.

### 4.111 Une seule touche par défaut avant la publication (2026-12-06, D-43)

Avant la première publication (0.2.0), le modpack a assez de touches : Phantasmon ne garde que **H**.

- **PC** : plus de touche par défaut (`InputConstants.UNKNOWN`, la touche « Ouvrir le PC » reste attribuable).
  `gui/PcSwap` ajoute, par `ScreenEvents.AFTER_INIT`, un bouton ⇄ (18 px, relief gris, flèches turquoise) au-dessus
  du coin haut droit du PC de Cobblemon (`PCGUI`), seulement connecté au backend et pas sur un PC de choix d'un
  Pokémon. Il ouvre `PhantasmonPcScreen` avec un `PcSwap.Link`, qui dessine le même bouton hors du canevas et rouvre
  le PC de Cobblemon sur sa dernière boîte. Le lien du serveur au PC reste ouvert pendant l'aller-retour ; fermer le
  PC Phantasmon envoie `UnlinkPlayerFromPCPacket`, comme le PC de Cobblemon.
- **Replays** : touche K supprimée (`key.phantasmon.replays`, `phantasmon.replay.not_connected` retirées). Onglet
  **Replays** en tête du menu H (catégorie `REPLAYS`, sans page) : il ouvre `PhantasmonReplayScreen(parent)` ; Échap
  revient au menu, H, la croix ou le lancement d'un replay ferment les deux.
- **Menu H** : ordre Replays, Hubs, pages `MAIN` des add-ons (Tournois), Musique, pages `TOOLS` (maître du jeu de
  trahison), Récompenses, Admins, Paramètres. `PhantasmonApi.MenuSlot` et `registerMenuPage(entry, slot)` ;
  `registerMenuPage(entry)` reste en `MAIN`.
- **Showtime** : son menu n'a plus de touche par défaut (dépôt Showtime).
- Publication préparée en un seul projet, fichier principal = bundle d'Events avec Phantasmon imbriqué.

À valider en jeu.

### 4.112 Illusion de Zoroark et boucle de Kyurem (2026-12-09)

- **Illusion** : un Zoroark ou Zorua sort avec l'apparence du Pokémon choisi par Showdown (dernier non K.O. de
  l'équipe), chez les deux joueurs, en tête comme en cours de combat, jusqu'au premier coup offensif qui la brise ;
  le vrai Pokémon prend alors sa place et crie. `IllusionVisual`, `InitializeInstructionIllusionMixin`, gestion de
  `BattleReplacePokemonPacket` dans `BattleVisuals` et `BattleFieldScenes`.
- **Kyurem** : le pack CCC joue son `cry`, marqué en boucle, pour ses attaques spéciales et de statut ; Cobblemon ne
  l'arrêtait jamais (animation rejouée sans fin). `BedrockActiveAnimationLoopMixin` l'arrête après un cycle. Même
  défaut ailleurs dans les packs (Aegislash, Honedge, Doublade, Sandygast, Tympole...), corrigé du même coup.

Validé en jeu le 2026-12-10.

### 4.113 Backend proposé sur Cobblemon Academy (2026-12-10, D-44)

- `network/CommunityBackend` (pur, testé) : le serveur concerné, l'adresse proposée et la condition (bon serveur, aucune
  adresse dans le fichier, question jamais répondue). `BackendUrlFile` retient la réponse (`community_offer_answered`).
- `gui/menu/CommunityOfferScreen` : le dialogue du menu H (`MenuDialog`, bouton d'annulation renommable) dans un écran
  seul, ouvert après 3 s en jeu sans autre écran, une fois par lancement au plus. Seul un clic accepte, jamais Entrée.
- `GhostSession.normalizedAddress` devient `network/ServerAddress.normalized`, sans changement d'effet.

Validé en jeu le 2026-12-10.

### 4.114 Suppression de compte et confidentialité (2026-12-10, D-45)

- Backend : `AccountDeletionService` (déconnexion, puis une transaction SQL), `DELETE /account`,
  `DELETE /admin/players/{name}`, point d'extension `PlayerDataEraser` (Events : `EventsPlayerDataEraser`,
  `GameAnonymizer`), jetons refusés après suppression, journaux supprimés après 30 jours, fichiers `.gz` compris.
- Client : `SettingsPage` a deux onglets (Général, Confidentialité) et deux boutons sous l'adresse ; `AccountClient`,
  `BackendUrlFile.clear`. L'adresse n'est effacée qu'après la réponse du backend. Effacer l'adresse compte comme une
  réponse à la question d'Academy (D-44).
- `/phantasmon admin deleteplayer <joueur>`, confirmé par un bouton du chat.

Validé en jeu le 2026-12-10.

### 4.115 Annonce des nouvelles versions (2026-12-10, D-46)

- `version/UpdateCheck` : une fois par lancement, en rejoignant un monde, lit la dernière release GitHub de Phantasmon et
  des add-ons inscrits (`PhantasmonApi.registerUpdateCheck`, Events) ; un message dans le chat, lien vers CurseForge.
- Réglage « Prévenir des nouvelles versions » (`check_updates`). Le message « nouvelle version » de la connexion au
  backend est retiré (doublon) ; le refus d'une version trop ancienne reste, avec le lien CurseForge.
- Showtime : sa vérification interrogeait Modrinth, où le projet n'existe pas ; elle lit maintenant GitHub.

Validé en jeu le 2026-12-10.

### 4.116 Déconnexion sans quitter le monde (2026-12-10)

- Demande : après « Me déconnecter », les hubs, les PNJ et les entrées Phantasmon de la roue restaient.
- Causes : `HubBuilds.reset` oubliait les blocs sans les retirer (prévu pour la sortie du monde) ; Events ne nettoyait
  qu'à la sortie du monde ; la roue ne regardait que l'adresse ; une session expirée n'effaçait que les jetons.
- `PhantasmonClient.endSession` arrête tout, `PhantasmonApi.onBackendLeft` prévient les add-ons, les réponses tardives
  sont ignorées. Les commandes sont relues, l'arbre du serveur est gardé.
- Connexion perdue sans l'avoir voulu : 30 s de délai (`OutageTimer`), pour qu'une coupure brève ne fasse pas disparaître
  le sol d'un hub sous les joueurs.
- Éditeurs du jeu de trahison : fermés, sauf s'ils contiennent un travail non enregistré.
- La copie d'un hub miroir en solo est faite de vrais blocs du monde du joueur : elle reste.

Validé en jeu le 2026-12-12.

### 4.117 La touche du menu dans les messages (2026-12-12)

- Les messages qui renvoient au menu Phantasmon (adresse du backend manquante, hub inconnu) nomment la touche choisie par
  le joueur (`PhantasmonKeybinds.menuKey`), ou disent qu'aucune n'est attribuée et où en choisir une.
- Les messages d'erreur du backend sur les hubs ne nomment plus de touche : « la page Hubs du menu Phantasmon ».

Validé en jeu le 2026-12-12.

### 4.118 Menu, musiques et replays (2026-12-13)

- En-tête du menu : la Poké Ball de l'icône du mod et « Phantasmon · Menu principal ». Chaque onglet a une icône
  16 × 16 ; un libellé trop long passe à la ligne. Les add-ons donnent la leur par le champ `icon` de `MenuPageEntry`.
- Page Musique : morceaux rangés par jeu, comme dans Showtime (nom complet, nombre de morceaux actifs, interrupteur
  pour tout le jeu, repli mémorisé).
- Les packs de musiques du lobby et des modèles Méga ne font plus qu'un : « Phantasmon Additional Resources ».
- Replays : le bouton retour de Cobblemon terminait le combat sans le paquet de fin qu'attend Showtime ; l'ambiance
  et les blocs masqués restaient. Il est masqué (`BattleBackButtonReplayMixin`), et la fermeture d'un replay envoie
  toujours ce paquet.

Validé en jeu le 2026-12-13.

### 4.119 Préparation de la release 0.3.0 (2026-12-13 au 2026-12-14)

Plan suivi point par point : `publication/preparation-release-0.3.0.md`.

- BUG-14 (test de dates de tournoi instable), BUG-7 (tests qui lisaient un vieux cache Showdown local ; catalogue
  ramené à 52 formats) et BUG-15 (hubs miroirs qui ne revenaient pas après une reconnexion) corrigés.
- Copie quotidienne, à sens unique, des sauvegardes de la prod vers le serveur de dev (compte en lecture seule).
- Versions : Phantasmon et Events 0.3.0, backend 0.3.0, Showtime 1.8.0 ; Phantasmon exige Showtime `>=1.8.0`, Events
  accepte Phantasmon `>=0.3.0 <0.4.0`.

Validé en jeu le 2026-12-14.
