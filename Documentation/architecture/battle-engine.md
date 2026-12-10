# Moteur de combat (client hôte)

> Paquet `client/battle`. Protocole : `Phantasmon-Backend/Documentation/reference/websocket-protocol.md` §5.
> Décision : D-05 ([`decisions.md`](decisions.md)). Vérifié le 2026-10-03.

> **Mise en scène** (D-37, 2026-10-29) : la cinématique de lancement et ses 5 intros, la caméra de combat et les
> spectacles Méga / Primo / Z / Téra (`BattleCinematic`, `BattleIntroScreen`, `BattleCameraDirector`,
> `BattleShowtime`, `ShowtimeOverlay`, boutons de l'écran de combat) sont dans le mod **Cobblemon Battle Showtime**
> (`../Cobblemon-Battle-Showtime`, paquet `com.mystaria.showtime`). Phantasmon les déclenche aux mêmes moments qu'avant,
> lui fournit sa scène (`BattleVisuals`, interface `BattleStage`) et y ajoute ses boutons (`ShowtimeBridge`). Le
> tableau ci-dessous décrit le comportement, inchangé.

## 1. Idée

Il n'y a pas de mod serveur, donc pas de combat Cobblemon côté serveur. L'un des deux clients, l'**hôte** (désigné
par le backend, en alternance), exécute **la pile de combat serveur de Cobblemon elle-même** (`PokemonBattle`,
Showdown via GraalJS, interpréteur d'instructions) ; aucun moteur n'est réécrit. Les deux joueurs voient
l'**interface de combat native de Cobblemon**, alimentée localement.

```mermaid
flowchart LR
    subgraph HOST["Client hôte"]
        ENG["Moteur Cobblemon<br/>(BattleThread)"]
        AH["GhostBattleActor (hôte)"]
        AG["GhostBattleActor (invité)"]
        UIH["UI Cobblemon locale"]
        ENG --> AH --> UIH
        ENG --> AG
    end
    subgraph BE["Backend"]
        R["Relais LiveBattleService"]
    end
    subgraph GUEST["Client invité"]
        UIG["UI Cobblemon locale"]
        MIX["Mixin : choix intercepté"]
    end
    AG -- "BattlePacket (base64)" --> R -- "BattlePacket" --> UIG
    UIG --> MIX -- "BattleChoice" --> R -- "BattleChoice" --> ENG
```

## 2. Déroulement

| Étape | Hôte | Invité |
|---|---|---|
| Invitation | Roue Cobblemon uniquement (« Combat Ghost », Nord-Ouest) ; l'invité accepte par [Accepter] ou refuse par [Refuser] (boutons du chat, D-39) | |
| Lobby | `PhantasmonBattleLobbyScreen` (DA de l'écran d'échange) s'ouvre chez les deux sur `BattleLobbyUpdated` (`BattleLobbyState`). Rail gauche : son équipe, clic = lead ; rail droit : aperçu adverse (modèle et nom seulement, `renderSlot(..., details = false)`) ; au centre, une carte par joueur avec son modèle 3D (`InventoryScreen.renderEntityInInventory`, tête de skin s'il n'est pas chargé), la source d'équipe, son lead (celui de l'adversaire reste « ? ») et le bouton Ghost ⇄ Cobblemon ; en-tête : PRÊT ; pied : timer du lobby et QUITTER (Échap). Le combat démarre quand les deux sont prêts. | Idem |
| Cinématique de lancement | `BattleCinematic`, 5,5 s identiques chez les deux, une des 5 intros (`BattleCinematic.Intro`, tirée par le backend : `BattleSessionStarted.intro`, TODO-26). Toutes commencent par le plan de côté sur les deux joueurs avec un « ! » au-dessus de l'adversaire et finissent sur un flash blanc ; entre les deux, `BattleIntroScreen` (dans Cobblemon Battle Showtime depuis D-37) joue la scène de l'intro : **X/Y** (balayage en losanges, panneau du challenger : fond à traînées, adversaire en 3D en silhouette puis coloré, balles de son équipe, « Vous êtes défié par … ! ») ; **Épée/Bouclier** (moitiés bleue et rose en diagonale, les deux dresseurs face à face, « VS », puis lancer de l'adversaire sur fond rose) ; **Diamant/Perle** (coins noirs autour d'une Poké Ball qui tourne, bande bleue, éclat blanc, plateformes qui glissent avec les deux dresseurs, barre de balles, texte) ; **Émeraude** (boîte de dialogue, bandes noires poussées par des Poké Balls qui roulent, ouverture sur une ligne, dresseurs qui traversent, deux barres de balles, « … veut se battre ! ») ; **Noir/Blanc** (la caméra du monde fonce sur l'adversaire sous des traînées radiales, blanc, recul depuis la silhouette de l'adversaire sur sa plateforme, révélation). Aperçu : `/phantasmon admin debug intro <nom>`. L'hôte démarre son moteur dès le début de l'intro (Showdown préchauffé dès le lobby) et retient les paquets pour sa propre interface jusqu'à la fin ; puis sorties filmées (`CameraMixin`, HUD masqué) : Pokémon adverse de face, puis le nôtre par-dessus l'épaule, retour en douceur à la vue du joueur | Joue la même intro ; garde les `BattlePacket` reçus pendant l'intro et les joue juste après |
| Démarrage | Reçoit `BattleSessionStarted` (rôle `HOST`, deux équipes) → `GhostBattles.startHostedBattle` | Reçoit `BattleSessionStarted` (rôle `GUEST`, sa propre équipe) |
| Ghost sortis | Rappelés par le backend dès l'ouverture du lobby (les deux joueurs) ; toute sortie est refusée jusqu'à la fin (`ERROR_GHOST_IN_BATTLE`) | Idem |
| Pokémon | `GhostBattlePokemonFactory` construit un `Pokemon` Cobblemon **jetable** par Ghost (forme et aspects, niveau, nature, talent, IV/EV, attaques, objet, sexe, Téra, surnom). Le Ghost stocké n'est jamais modifié. | |
| Ghost contre Pokémon normal | Chaque joueur choisit ses Ghost ou une **copie** de son équipe Cobblemon (`CobblemonPartySnapshot` : lue dans l'équipe que Cobblemon garde côté client, nature de menthe comprise, au format d'un Ghost). Les deux sortes passent par la même fabrique et le même moteur ; rien n'est jamais écrit sur les vrais Pokémon (pas d'XP, PV non conservés) | |
| Caméra de combat | `BattleCameraDirector` (après les plans de sortie de `BattleCinematic`, par `CameraMixin`) : pendant les choix, plans tirés au hasard toutes les 5 à 10 s autour du milieu des deux Pokémon actifs (orbite, travelling bas, grue, par-dessus l'épaule, gros plan, passage en diagonale, contre-plongée, spirale ; distances proportionnelles à l'écart entre les Pokémon), en fondu de 2 s ou en coupe ; pendant une attaque, plan derrière l'attaquant qui glisse vers la cible (gros plan si l'attaque vise le lanceur) ; gros plan aux entrées et K.O. Caméra dégagée des blocs. Bouton de l'écran de combat : caméra libre ⇄ mise en scène | Idem, sur son propre client |
| Méga-Évolution / Retour primal / Capacité Z / Téracristallisation | Le moteur de Cobblemon ne fait que les annoncer (`MEGA_EVOLUTION`, `FORME_CHANGE` « primal », `ZPOWER_USED`, `TERASTALLIZATION`) ; l'hôte (`GhostBattles`) ajoute l'aspect au Pokémon de combat pour Méga / Primo (`mega`, `mega_x` / `mega_y` / `mega_z` selon la gemme, réelle ou virtuelle, `primal`, gardé aux changements ; modèles du pack CCC du modpack, et du pack « Phantasmon Megas » pour les nouvelles Méga de Z-A / Champions que l'extension `NewMegas` ajoute au moteur, D-42), relaie l'événement (`phantasmon:forme_change`, aspect `zpower` ou `tera:<type>` pour les deux autres) et **met le combat en pause** le temps de la mise en scène (`dispatchWaitingToFront`). Mise en scène (`BattleShowtime` + `ShowtimeOverlay`, 3,8 à 5,2 s) : caméra prise (`CameraMixin`, champ de vision via `GameRendererShowtimeMixin`), écran de combat de Cobblemon et HUD masqués, calque 2D par-dessus tout, particules et sons. **Méga** (X/Y) : scène assombrie, lumières aspirées, cocon blanc entouré de rubans roses, flammes arc-en-ciel, coque lilas qui se fissure d'or puis vole en éclats (changement de modèle dans le flash), symbole Méga sur rayons arc-en-ciel ; **Primo** : idem en rouge / bleu avec Ω / α. **Z** : aura dorée, anneaux qui montent, travelling compensé (vertigo) sous l'emblème du cristal Z, orbite rapide, libération en onde de choc. **Téra** : éclats de cristal de la couleur du type aspirés, cristal à facettes qui se fissure et éclate sous le joyau Téra ; ensuite le Pokémon **brille** de la couleur de son type (contour lumineux, `EntityGlowMixin`) avec particules flottantes et éclats, jusqu'à la fin du combat, même après un changement. Aperçu : `/phantasmon admin debug spectacle <mega\|primal\|zmove\|tera> [type]` | Joue la même mise en scène à réception (et met donc en pause aussi, l'hôte ne lui envoyant plus rien pendant ce temps) |
| Objet tenu | Posé directement (`setHeldItem$common`), **sans** `swapHeldItem` : ce dernier publie `HeldItemEvent`, dont le contexte MoLang appelle `server()!!` et faisait échouer le démarrage quand l'hôte est un client pur (invité LAN) | |
| Paquets | Les paquets destinés à l'invité sont encodés avec leur codec Cobblemon (`CobblemonPackets.encode`) et envoyés en `BattlePacket` | N'accepte que les paquets `cobblemon:battle_*` et `phantasmon:action_effect` (`RelayedPacketPolicy`, vérifié **avant** décodage ; le reste est journalisé et ignoré, SEC-2), puis les décode et les remet au gestionnaire client de Cobblemon (`CobblemonPackets.dispatchLocally`), comme s'ils venaient du serveur |
| Choix | Les choix de son UI sont interceptés par un Mixin et appliqués au moteur | Ses choix (`BattleSelectActionsPacket`) sont interceptés et envoyés en `BattleChoice` ; l'hôte les applique (`GhostBattles.applyChoice`) |
| Fin | Envoie `BattleResult` (vainqueur ou nul) | |
| Abandon / déconnexion | `BattleLeave` = défaite ; déconnexion = combat `ABORTED` sans vainqueur | idem |

## 3. Fil d'exécution (`BattleThread`)

Le moteur de Cobblemon est du code serveur mono-thread (contexte GraalJS + `BattleRegistry` « tické »).

- **Serveur intégré présent** (monde solo, hôte « Ouvrir au LAN ») : tout est soumis au thread de ce serveur, qui a
  déjà un Showdown démarré et tique `BattleRegistry`. Un second thread sur le même contexte GraalJS le ferait
  planter.
- **Client pur** (connecté à un serveur distant ou invité LAN) : un thread démon privé `phantasmon-battle` démarre
  Showdown une fois (espèces du registre synchronisé, scripts JS d'objets du jar Cobblemon), tique `BattleRegistry`
  toutes les 50 ms et fait avancer les `ServerTaskTracker` de Cobblemon (délais d'animation).
  `DistributionUtilsMixin` redirige vers ce thread les `runOnServer` qui, sans serveur, seraient perdus.

## 4. Acteurs (`GhostBattleActor`)

- Son UUID est l'UUID Mojang du joueur : c'est ainsi que l'UI de Cobblemon reconnaît « mon camp ».
- Il ne déclare **aucun** joueur serveur, pour que le moteur ne cherche jamais de `ServerPlayer` ni n'envoie de
  vrais paquets par le serveur intégré.
- Chaque paquet qui lui est adressé va à un « puits » : l'UI locale (acteur de l'hôte) ou l'encodeur vers le
  backend (acteur de l'invité). Il envoie lui-même `BattleInitializePacket`, que Cobblemon ne réserve qu'à sa
  classe `PlayerBattleActor`.
- `placeStartingPokemon` remplit les emplacements actifs depuis la requête Showdown (Cobblemon le fait
  normalement via l'entité qu'il fait sortir dans le monde). `InitializeInstructionIllusionMixin` les place avant
  lui, depuis les messages `switch` de Showdown, avec le déguisement d'Illusion (argument `[is]`).
- **Illusion** (Zoroark, Zorua ; 2026-12-09) : Showdown choisit le déguisement (le dernier Pokémon de l'équipe, dans
  son ordre du moment, non K.O. et autre que lui-même) et le retire au premier coup d'une attaque offensive.
  Cobblemon donne le déguisement dans les paquets de l'adversaire et des spectateurs, le vrai Pokémon dans ceux de
  son dresseur. Juste avant le paquet qui fait sortir un de ses Pokémon déguisés, l'acteur envoie à son dresseur un
  `IllusionVisual` (hôte : en local, invité : relayé, identifiant `phantasmon:illusion`), pour que son entité de
  terrain porte aussi le déguisement. `BattleReplacePokemonPacket` met fin à l'illusion.

## 5. Mise en scène (`BattleVisuals`)

Chaque client place le Pokémon actif de chaque camp devant son dresseur (entité purement locale, tournée vers
l'adversaire, à 3 blocs au plus sur la ligne entre les deux joueurs), avec les animations de Cobblemon : geste et
son de lancer, faisceau de sortie (`BEAM_MODE = 1`, 0,5 s + 1,5 s), cri, anneau chromatique ; au changement ou au
K.O., faisceau de rappel puis sortie du suivant. Piloté uniquement par les paquets reçus : hôte et invité
construisent la même scène sans trafic supplémentaire.

Forme, chromatique et sexe : comme pour les Ghost dans le monde, les **aspects** reçus dans le paquet sont écrits à
la main dans `PokemonEntity.ASPECTS` (le moteur de rendu ne lit que ces données synchronisées, qu'aucun serveur ne
remplit ici). Côté hôte, `GhostBattlePokemonFactory` force les aspects de la forme **en dernier**, avec `shiny` et
`male`/`female`, pour qu'ils partent complets dans les paquets.

Illusion : l'entité d'un Pokémon déguisé est construite avec l'apparence du déguisement (espèce, forme, sexe,
chromatique, aspects) et son vrai niveau, chez tous les joueurs. Quand l'illusion tombe
(`BattleReplacePokemonPacket`), le vrai Pokémon la remplace sur place, sans faisceau, et pousse son cri une seconde
plus tard, comme `IllusionEffect.revert` de Cobblemon. Les combats vus de loin (`BattleFieldScenes`) font de même.

## 6. Animations d'attaque

Cobblemon décrit chaque attaque, boost, statut… par une **action effect** : une timeline JSON
(`data/<ns>/action_effects/**.json`) jouée côté serveur contre des entités serveur. Un combat Ghost n'en a pas.

| Pièce | Rôle |
|---|---|
| `ActionEffectTimelineMixin` | Sur l'hôte, pour un combat Ghost, n'exécute pas la timeline côté serveur et la confie à `GhostActionEffects.intercept` |
| `ActionEffectInstructionsMixin` + `MoveInstructionMixin` | Relient l'effet à son instruction (lanceur, cibles, ratés, nombre de coups) |
| `ActionEffectEvent` | Identifiant de la timeline + positions Showdown (`p1a`, `p2a`…) + ces informations ; relayé à l'invité dans un `BattlePacket` d'identifiant `phantasmon:action_effect`, dans l'ordre des autres paquets |
| `ActionEffectPlayer` | Lecteur client des mêmes timelines (même sémantique, mêmes requêtes MoLang `q.move.*`, `q.missed(...)`…), joué directement sur les entités de `BattleVisuals`. `move_to_target` / `return_to_position` deviennent un glissement en ligne droite. |
| `ClientActionEffects` | Sur un client pur, remplit le registre des action effects depuis les jars des mods (Cobblemon et addons), avec le parseur de Cobblemon. Indispensable aussi au moteur de l'hôte (`BoostInstruction` déréférence `boost` avec `!!`). |

Rythme : comme dans Cobblemon, le moteur attend l'impact (hold `effects`) pour faire baisser les PV et la fin de
l'animation avant l'attaque suivante ; ces signaux suivent la lecture sur l'hôte. Une sécurité libère le combat
après 20 s si une lecture ne se termine pas.

## 7. Chrono

- Désactivé par défaut. L'un ou l'autre joueur l'active pour les deux (bouton [Activer le chrono] dans le chat ou
  bouton du chat), sans retour possible.
- 90 s par choix ; l'hôte applique l'action automatique (IA aléatoire de Cobblemon) pour les deux camps, avec 3 s
  de marge réseau pour l'invité.
- Chaque client affiche son propre compte à rebours dans la barre d'action (rouge sous 10 s).

## 8. Limites connues

- Un client hôte modifié peut fausser le résultat (limite assumée par le CAD).
- Sur un client pur, seules les action effects des **jars de mods** sont chargées, pas celles des datapacks du monde.
- Le moteur dépend d'internes de Cobblemon 1.8.1 (voir [`mixins.md`](mixins.md)) : à revalider à chaque mise à jour.
- `ERROR_BATTLE_NOT_IN_BATTLE` reçu juste après la fin d'un combat (paquets tardifs) est ignoré volontairement.
