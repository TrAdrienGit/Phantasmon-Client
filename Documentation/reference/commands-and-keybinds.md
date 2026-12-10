# Commandes et touches

> Source : `command/PhantasmonCommands.java`, `PhantasmonKeybinds.java`, `wheel/GhostWheelOptions.java`.
> Vérifié le 2026-12-06. Toutes les commandes sont **côté client** (Brigadier Fabric) : elles fonctionnent sur
> n'importe quel serveur, sans permission.

## 1. Touches

**Sans adresse de backend** (2026-12-03, `network/BackendGate`) : rien du mod n'agit tant que l'adresse n'est pas
saisie dans *H → Paramètres*. La touche du PC, si le joueur en a attribué une (et celles d'Events), affiche un message dans le chat qui l'indique,
les commandes `/phantasmon` et `/hc` n'apparaissent pas, la roue d'interaction n'a pas d'entrée Ghost et la touche O
saute l'équipe Phantasm.

Catégorie « Phantasmon » dans *Options → Commandes*. Les choix du joueur sont conservés par Minecraft
(`options.txt`) tant que les identifiants ne changent pas.

| Identifiant | Touche par défaut | Action |
|---|---|---|
| `key.cobblemon_battle_showtime.menu` (touche de Cobblemon Battle Showtime depuis D-37) | aucune depuis le 2026-12-06 (à attribuer dans Options → Commandes, ou Mod Menu) | Ouvre le menu de Showtime : intros, scène, animations du dresseur, musique (cocher les morceaux du pack à jouer, les écouter), réglages |
| `key.phantasmon.open_pc` | aucune depuis le 2026-12-06 (avant : **P**, **U** avec LeagueWay) | Ouvrir le PC Phantasmon de n'importe où, une fois attribuée ; rappuyer le referme. Sinon, le PC s'ouvre par un bloc PC de Cobblemon (bouton ⇄ en haut à droite de son PC, D-43) |
| `key.phantasmon.hub_manager` | **H** | Menu Phantasmon (onglets depuis le 2026-12-06 : Replays, Hubs, Tournois avec Events, Musique, puis pour un admin Maître du jeu, Récompenses, Admins, et Paramètres), ouvert sur les hubs (placer, supprimer ses ancres ; gestion complète pour un admin). Sans connexion au backend, il s'ouvre quand même, sur les Réglages (adresse du backend), sans les pages qui ont besoin du backend (2026-11-18). Sans adresse de backend saisie, il ne montre que les Paramètres (2026-12-03) |

Le menu Replays n'a plus de touche depuis le 2026-12-06 (K retirée) : il s'ouvre par l'onglet **Replays** du menu H (connecté au
backend, dans un monde). Échap y ramène au menu H ; H ou la croix ferment tout.

**PC** (D-43) : clic droit sur un bloc PC de Cobblemon ouvre son PC ; le bouton ⇄ au-dessus de son coin haut droit
passe au PC Phantasmon, dont le même bouton ⇄, au même endroit et de même taille, ramène au PC de Cobblemon.

**Touche « Cacher l'équipe » de Cobblemon** (`key.cobblemon.hideparty`, **O** par défaut) : fait défiler équipe
Cobblemon → équipe Phantasm (overlay Phantasmon à gauche de l'écran, Ghost sorti en surbrillance) → rien → équipe
Cobblemon. Quand l'équipe Phantasm est affichée, les touches d'équipe de Cobblemon agissent sur elle : **haut / bas**
choisissent un Ghost (case mise en avant), **R** le sort (en rappelant celui qui est dehors) ou le rappelle s'il est
déjà sorti (Poké Ball ouverte). En visant un joueur ou un vrai Pokémon, ou en chevauchant une monture, R reste à
Cobblemon (roue d'interaction, défi, descente).

**Roue d'interaction de Cobblemon** (touche **R** de Cobblemon sur un autre joueur) : deux entrées ajoutées,
« Échange Ghost » (Est, cyan) et « Combat Ghost » (Nord-Ouest, rose-rouge), qui invitent le joueur sur lequel la
roue est ouverte. Les entrées d'échange et de combat de Cobblemon (vrais Pokémon) restent inchangées.

## 2. Commandes

Les commandes qui touchent aux données exigent d'être connecté (sinon `phantasmon.error.not_authenticated`). Les
UUID doivent être **complets** (36 caractères) : ils sont affichés en entier dans le chat et un clic les insère
dans la barre de saisie.

### Connexion et diagnostic

| Commande | Effet |
|---|---|
| `/phantasmon login` | Connexion manuelle (normalement automatique à l'entrée dans un monde) : version, preuve Mojang, JWT |
| `/phantasmon preview <type> <id>` | Photographie l'écran sans le HUD comme aperçu d'un choix du lobby de combat (`field`, `preset`, `stadium`, `ambiance`, `intro`), enregistré dans `phantasmon/previews/<type>/` du dossier du jeu |

### PC et Pokémon

Aucune commande (D-39) : tout se fait dans l'écran PC, ouvert depuis le PC de Cobblemon (bloc PC, bouton ⇄, D-43) ou par
sa touche si le joueur en a attribué une : import Showdown (fenêtre de collage avec vérification en direct), export, édition, déplacements,
clonage, suppression, recherche et boîtes d'équipe.

### Ghost

Aucune commande ni touche dédiée (2026-10-05) : touches d'équipe de Cobblemon sur l'overlay Ghost (haut / bas
pour choisir, R pour sortir / rappeler). Caméra de combat, musique suivante et chrono : boutons de l'écran de combat.

### Échange en direct

Pas de commande (TODO-22, D-39) : l'invitation passe par la roue d'interaction de Cobblemon (**R** sur un
joueur → « Échange Ghost »). Le joueur invité répond avec les boutons [Accepter] / [Refuser] du chat (actions de chat,
`command/ChatActions`, plus des commandes depuis le 2026-10-30).

### Combat

Pas de commande (TODO-22, D-39) : roue d'interaction de Cobblemon (**R** sur un joueur → « Combat Ghost »). Les
réponses passent par les boutons du chat (actions de chat, plus des commandes depuis le 2026-10-30) :

| Bouton | Effet |
|---|---|
| [Accepter] | Accepte et ouvre le lobby (au choix avec l'équipe Ghost ou l'équipe Cobblemon, modifiable dans le lobby) |
| [Refuser] | Refuse |
| [Activer le chrono] | En combat : active le chrono de 90 s pour les deux joueurs, définitivement pour ce combat. Dans le lobby, le bouton Timer active son timer de 150 s |
| (roue) « Regarder le combat Ghost » | **R** sur un joueur (ou un avatar du Hub) en combat Ghost : regarder ce combat, comme dans Cobblemon ; bouton Retour de l'écran de combat pour arrêter (D-31) |

### Global Hub (Phantasmon Network)

Voir le [guide du joueur](../guides/user-guide.md#8-le-global-hub-phantasmon-network). Rien de tout cela n'est
envoyé au serveur Minecraft. Échange et combat avec un joueur d'un autre serveur : **R** en visant son avatar
(roue réduite à « Échange Ghost » et « Combat Ghost »).

Hubs et ancres se gèrent dans le **gestionnaire des hubs** (touche **H**, 2026-11-10) : les commandes `hub list`,
`hub anchor create / info / delete` et `admin hub create / delete / reload` n'existent plus.

| Commande | Effet |
|---|---|
| `/phantasmon hub leave` | Quitte le Hub sans sortir de l'Anchor |
| `/phantasmon hub chat <message>`, `/hc <message>` | Message dans le chat du Hub (256 caractères, un par seconde) |

### Administration (TODO-25)

Réservées aux joueurs listés dans le fichier `admins.txt` du backend (un pseudo Minecraft par ligne, comme les ops
d'un serveur) ; invisibles pour les autres. Le backend vérifie chaque demande lui-même.

| Commande | Effet |
|---|---|
| `/phantasmon admin pc <joueur>` | Ouvre le PC de ce joueur et permet tout comme si c'était le sien (déplacer, éditer, importer, exporter, supprimer) |
| `/phantasmon admin stopbattle <joueur>` | Arrête le combat de ce joueur (match nul, aucun vainqueur) ou annule son lobby |
| `/phantasmon admin deleteplayer <joueur>` | Supprime pour toujours le compte et les données de ce joueur, après un clic sur [Supprimer pour toujours] ; pour un joueur qui le demande et n'a plus le mod (D-45) |
| `/phantasmon admin battle solo` | Combat Ghost contre un miroir de votre équipe Ghost, joué par l'IA de Cobblemon (format Libre, sans lobby) ; regardable par les autres, non enregistré (D-32) |
| `/phantasmon admin reboot` | Redémarre le backend, après un clic sur [Confirmer] (combats en cours : match nul ; les clients se reconnectent seuls) |
| `/phantasmon admin hub mute <joueur> <durée>` | Rend ce joueur muet dans le chat des hubs pour la durée donnée (`30m`, `2h`, `7d` ; un nombre seul = minutes ; 365 jours au plus). Gardé au redémarrage du backend (TODO-31) |
| `/phantasmon admin hub unmute <joueur>` | Lève ce silence |
| `/phantasmon admin hub debug <hub>` | Affiche ou masque les bordures des ancres de ce hub (champ de force violet) |
| `/phantasmon admin hub lock` | Verrouille ou déverrouille le chat des hubs : seuls les admins y écrivent |
| `/hc !!<message>` | **Admin** : annonce, en surbrillance dans le chat et en grand à l'écran de chaque membre, avec un son |
| `/phantasmon admin ping` | Active/désactive l'affichage de `GET /health` toutes les 30 s dans le chat (ancien `toggle-ping`) |

Les aperçus de mise en scène appartiennent à Cobblemon Battle Showtime (D-37), qui n'a aucune commande : les intros,
ambiances et stades se prévisualisent dans son menu (sans touche par défaut depuis le 2026-12-06 : à attribuer
dans *Options → Commandes*, ou par Mod Menu).
