# Privacy policy

*Version française [plus bas](#politique-de-confidentialité). Last updated: 10 December 2026.*

Phantasmon is a Minecraft mod that talks to a **backend**, a program hosted by a community. This page says what that
backend knows about you, for how long, and how to delete it.

## Who is responsible

- **No backend address, no data.** Until you enter an address, or accept the one offered on the Cobblemon Academy server,
  Phantasmon sends nothing to anyone.
- The backend offered on Cobblemon Academy is hosted by **MystAria**, the mod's author. This policy is about that one. It
  is not affiliated with Cobblemon Academy.
- Another community's backend is the responsibility of whoever hosts it: ask them for their rules. The program is the
  same, but the durations below can differ.

## What the backend receives

| Data | Why | Kept |
|---|---|---|
| Minecraft username and UUID, dates of your first and last connection | Your account | Until you delete it |
| Your Phantasmon Pokémon, rewards, trainer profile and hub anchors | The game itself | Until you delete them or your account |
| Trades and battles, with their results | Both players' history | Kept; made anonymous when you delete your account |
| Replays of your battles, with both players' names | Watching and sharing them | Until nobody has them in their list, or one of the two players deletes their account |
| With Events: tournament registrations and results, betrayal games and your notes in them | Running the events | Kept; made anonymous when you delete your account (your notes are deleted) |
| Position, dimension, pose, and a hash of the server's address | Showing your Ghost to the players around you | Not stored: passed on while you play |
| Voice in hubs (with Simple Voice Chat) | Talking to the hub's players | Never recorded |
| Chat in hubs | Talking, and moderation by the admins | In the backend's logs, 30 days |
| Technical logs: requests and errors, with usernames and UUIDs | Finding faults and abuse | 30 days |
| With Events, near the source of a mirror hub: the blocks of that zone | Showing the place in the hub | With the hub; can be turned off in Settings |

Your password and Minecraft session token never reach the backend: your account is checked with Mojang, as on any
Minecraft server. Like any online service, the backend and the network service in front of it (Tailscale) handle your IP
address to answer you; the backend does not write it down.

The data is used only to run Phantasmon, at your request (you choose to connect). There is no advertising, no
profiling, and nothing is sold.

## Who sees it

- **Other players** see your username, your Ghosts and what you do with them (trades, battles, hubs).
- **Everyone** can see the tournaments' web pages: usernames, skins and results.
- **The community's admins** can open your PC, and read the hub chat in the logs if they run the server.
- **Mojang** is asked for your skin and to check your login.
- **GitHub** is asked, once per game launch, whether a new version exists: by Phantasmon when a backend address is set
  (can be turned off in Settings), and by Cobblemon Battle Showtime, which Phantasmon needs (can be turned off in its
  menu). GitHub sees your IP address and the installed version, nothing about your account.

## Deleting your data

In the game: key **H**, **Settings**, red button **Disconnect, clear the address and delete my personal data**. You type
your username to confirm, and it is done at once, for good.

- **Deleted**: your account, Pokémon, rewards, trainer profile, anchors, replay lists, and the replays of your battles,
  including in other players' lists.
- **Made anonymous**: your past trades, battles, tournaments and betrayal games stay for the others, under the name
  "Joueur supprimé" (deleted player) and a random identifier not linked to you.
- **Expires later**: logs after 30 days, and database backups after about 3 months. Backups serve only to repair the
  backend after a failure.

Two cases must wait: a betrayal game under way, and an admin's account (another admin first takes it off the list).
Connecting again afterwards creates a new, empty account.

**Without the mod**, ask an admin of your community, or use the contact below.

The other button, **Disconnect and clear the address**, only makes your game forget the backend: your account stays.

## Your rights and contact

You can ask to see, correct or delete your data, or object to its use:
[open an issue on GitHub](https://github.com/TrAdrienGit/Phantasmon-Client/issues). **Issues are public**: give only your
Minecraft username, nothing private. You may be asked to prove that the account is yours. If you live in the European
Union, you can also complain to your data protection authority (in France, the [CNIL](https://www.cnil.fr)).

If you are too young to agree to an online service on your own where you live (under 15 in France), ask a parent first.

Changes to this policy are published on this page, with their date.

---

# Politique de confidentialité

*Dernière mise à jour : 10 décembre 2026.*

Phantasmon est un mod Minecraft qui communique avec un **backend**, un programme hébergé par une communauté. Cette page
dit ce que ce backend sait de toi, combien de temps, et comment le supprimer.

## Qui est responsable

- **Sans adresse de backend, aucune donnée.** Tant que tu n'as pas saisi d'adresse, ou accepté celle proposée sur le
  serveur Cobblemon Academy, Phantasmon n'envoie rien à personne.
- Le backend proposé sur Cobblemon Academy est hébergé par **MystAria**, qui a créé le mod. Cette politique le concerne.
  Il n'est pas affilié à Cobblemon Academy.
- Le backend d'une autre communauté relève de la personne qui l'héberge : demande-lui ses règles. Le programme est le
  même, mais les durées ci-dessous peuvent changer.

## Ce que le backend reçoit

| Donnée | Pourquoi | Durée |
|---|---|---|
| Pseudo et UUID Minecraft, dates de première et dernière connexion | Ton compte | Jusqu'à ce que tu le supprimes |
| Tes Pokémon Phantasmon, récompenses, profil de dresseur et ancres de hub | Le jeu lui-même | Jusqu'à ce que tu les supprimes, ou ton compte |
| Échanges et combats, avec leurs résultats | L'historique des deux joueurs | Gardés ; anonymisés quand tu supprimes ton compte |
| Replays de tes combats, avec le nom des deux joueurs | Les revoir et les partager | Jusqu'à ce que personne ne les ait dans sa liste, ou qu'un des deux joueurs supprime son compte |
| Avec Events : inscriptions et résultats de tournois, parties du jeu de trahison et tes notes | Faire tourner les événements | Gardés ; anonymisés quand tu supprimes ton compte (tes notes sont supprimées) |
| Position, dimension, pose, et une empreinte de l'adresse du serveur | Montrer ton Ghost aux joueurs autour de toi | Non enregistrées : transmises pendant que tu joues |
| Voix dans les hubs (avec Simple Voice Chat) | Parler aux joueurs du hub | Jamais enregistrée |
| Chat des hubs | Discuter, et modération par les admins | Dans les journaux du backend, 30 jours |
| Journaux techniques : requêtes et erreurs, avec pseudos et UUID | Trouver les pannes et les abus | 30 jours |
| Avec Events, près de la source d'un hub miroir : les blocs de cette zone | Montrer le lieu dans le hub | Avec le hub ; désactivable dans Paramètres |

Ton mot de passe et ton jeton de session Minecraft n'arrivent jamais au backend : ton compte est vérifié auprès de
Mojang, comme sur tout serveur Minecraft. Comme tout service en ligne, le backend et le service réseau placé devant lui
(Tailscale) traitent ton adresse IP pour te répondre ; le backend ne l'enregistre pas.

Les données servent uniquement à faire fonctionner Phantasmon, à ta demande (c'est toi qui choisis de te connecter). Pas
de publicité, pas de profilage, rien n'est vendu.

## Qui les voit

- **Les autres joueurs** voient ton pseudo, tes Ghosts et ce que tu fais avec eux (échanges, combats, hubs).
- **Tout le monde** peut voir les pages web des tournois : pseudos, skins et résultats.
- **Les admins de la communauté** peuvent ouvrir ton PC, et lire le chat des hubs dans les journaux s'ils gèrent le
  serveur.
- **Mojang** est interrogé pour ton skin et pour vérifier ta connexion.
- **GitHub** est interrogé, une fois par lancement du jeu, pour savoir si une nouvelle version existe : par Phantasmon
  quand une adresse de backend est enregistrée (se coupe dans Paramètres), et par Cobblemon Battle Showtime, nécessaire à
  Phantasmon (se coupe dans son menu). GitHub voit ton adresse IP et la version installée, rien sur ton compte.

## Supprimer tes données

En jeu : touche **H**, **Paramètres**, bouton rouge **Me déconnecter, effacer l'adresse et mes données personnelles**. Tu
tapes ton pseudo pour confirmer ; c'est immédiat et définitif.

- **Supprimés** : ton compte, tes Pokémon, récompenses, profil de dresseur, ancres, listes de replays, et les replays de
  tes combats, y compris dans les listes des autres joueurs.
- **Anonymisés** : tes échanges, combats, tournois et parties de trahison passés restent pour les autres, sous le nom
  « Joueur supprimé » et un identifiant tiré au hasard, sans lien avec toi.
- **Effacés plus tard** : les journaux après 30 jours, et les sauvegardes de la base après environ 3 mois. Elles ne
  servent qu'à réparer le backend après une panne.

Deux cas doivent attendre : une partie de trahison en cours, et le compte d'un admin (un autre admin le retire d'abord de
la liste). Te reconnecter ensuite crée un nouveau compte, vide.

**Sans le mod**, demande à un admin de ta communauté, ou passe par le contact ci-dessous.

L'autre bouton, **Me déconnecter et effacer l'adresse**, fait seulement oublier le backend à ton jeu : ton compte reste.

## Tes droits et contact

Tu peux demander à voir, corriger ou supprimer tes données, ou t'opposer à leur usage :
[ouvre une demande sur GitHub](https://github.com/TrAdrienGit/Phantasmon-Client/issues). **Ces demandes sont
publiques** : donne seulement ton pseudo Minecraft, rien de privé. Il pourra t'être demandé de prouver que le compte est
à toi. Dans l'Union européenne, tu peux aussi saisir l'autorité de protection des données (en France, la
[CNIL](https://www.cnil.fr)).

Si tu es trop jeune pour accepter seul·e un service en ligne dans ton pays (moins de 15 ans en France), demande d'abord à
un parent.

Les changements de cette politique sont publiés sur cette page, avec leur date.
