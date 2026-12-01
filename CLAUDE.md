# Phantasmon Client : contexte pour Claude

Mod Fabric client uniquement : créer, éditer, faire sortir, échanger et faire combattre des Ghost Pokémon.

## Fiche du projet
| Réglage | Valeur |
|---|---|
| Diffusion | GitHub public |
| Branche principale | main |
| Commit | après validation |
| Push | avec le commit |
| Déploiement | automatique (voir la famille) |
| Release | sur ordre |
| Version | `gradle.properties` (le correctif monte seul à chaque build local) |
| Langue du code et des commits | anglais |
| Langue de la documentation | français |
| Licence | Apache-2.0 |

## Commandes
- `./gradlew build` (JDK 25) ; `./gradlew build publishToMavenLocal` avant de compiler Events.
- Déploiement sur les instances de test : `scripts/deploy-to-prod-server.sh --events` (script local non versionné).

## Règle propre
Un identifiant affiché dans le chat que le joueur doit retaper (UUID) s'affiche en entier ; le clic est un plus.

Dépôt public : aucun nom civil, adresse, chemin local ni secret dans les fichiers.

## Règles pour les agents
@Documentation/agents/client-agent-context.md
