# Installer le mod (joueur)

## 1. Prérequis

| Élément | Version |
|---|---|
| Minecraft | 1.21.1 |
| Fabric Loader | 0.18.1 ou plus récent |
| Fabric API | 0.116.17+1.21.1 ou compatible |
| Cobblemon | **1.8.1**, build Fabric (embarque `fabric-language-kotlin`, rien à ajouter) |
| Cobblemon Battle Showtime | **1.7.39** ou plus récent (1.x), obligatoire : il met en scène les combats |
| Java (pour jouer) | 21 |
| Compte | **Compte Microsoft / Minecraft premium** : les comptes hors-ligne sont refusés |
| Backend | L'adresse d'un backend Phantasmon, donnée par votre communauté (aucune par défaut) |

Le mod est **client uniquement** : rien à installer sur le serveur Minecraft. Il fonctionne en solo, en LAN et sur
n'importe quel serveur. Les autres joueurs ne voient vos Ghost que s'ils ont aussi le mod.

## 2. Installation

1. Installer Fabric Loader pour 1.21.1 (installateur officiel Fabric, ou un lanceur comme Modrinth App / CurseForge).
2. Placer Fabric API et Cobblemon 1.8.1 (Fabric) dans le dossier `mods/` de l'instance.
3. Placer Cobblemon Battle Showtime dans ce même dossier `mods/`.
4. Placer **un seul** des deux fichiers de Phantasmon dans ce même dossier, jamais les deux :
   - le **bundle** `phantasmon-<version>+events-<version>.jar` : Phantasmon avec l'extension Phantasmon Events
     (PNJ, tournois, League Reborn…), pour une communauté qui organise des événements ;
   - ou **Phantasmon seul** : `phantasmon-<version>.jar` (`phantasmon-client-<version>.jar` quand il sort du build),
     pas le `-sources.jar`.
5. Lancer le jeu. Les mods ne sont chargés qu'au démarrage : relancer le jeu après chaque mise à jour du jar.

Le mod est publié sur [CurseForge](https://www.curseforge.com/minecraft/mc-mods/phantasmon) : un seul projet
« Phantasmon » avec ces deux fichiers. Un message dans le chat prévient quand une version plus récente est sortie.

## 3. Premier lancement

Tant qu'aucune adresse de backend n'est saisie, le mod ne fait rien. Touche **H** → **Paramètres** : saisir
l'adresse donnée par votre communauté, **Tester**, puis **Enregistrer** ; elle sert tout de suite, sans relancer le
jeu.

Sur le serveur Cobblemon Academy, rien à saisir : une fenêtre propose de rejoindre la communauté Phantasmon de ses
joueurs. **Rejoindre** enregistre l'adresse et vous connecte ; **Non merci** n'envoie rien et la question ne revient
plus ; Échap la remet au prochain lancement du jeu.

Ensuite, en entrant dans un monde, le mod vérifie que le backend répond, puis vous connecte automatiquement (rien ne
s'affiche si le backend est injoignable). En cas de besoin : `/phantasmon login`.

Suite : [`user-guide.md`](user-guide.md).
