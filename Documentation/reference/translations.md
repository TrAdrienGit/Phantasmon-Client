# Traductions (i18n)

> Fichiers : `src/main/resources/assets/phantasmon/lang/fr_fr.json` et `en_us.json` (762 clés chacun, identiques au
> 2026-12-07). Exigence du CAD Partie 3 §L : français et anglais dès la V1, aucune chaîne en dur.

## 1. Règles

1. **Aucun texte visible en dur** dans le code : toujours `Component.translatable("phantasmon.…")`.
2. Toute clé ajoutée l'est **dans les deux fichiers** dans le même changement.
3. Les erreurs du backend arrivent sous forme de `error_code` et sont traduites par
   `network/BackendErrorMessages` (code → clé). Un code absent de la table affiche `phantasmon.error.unknown`.
   Ne jamais afficher le code brut ni le message d'une exception.
4. Les noms issus de Cobblemon (espèces, talents, natures, attaques, objets, types) utilisent les traductions de
   Cobblemon, pas des clés Phantasmon. Pièges : `AbilityTemplate.getDisplayName()` et `Nature.getDisplayName()`
   renvoient une **clé** (à envelopper dans `Component.translatable`), `MoveTemplate.getDisplayName()` renvoie un
   texte déjà traduit, `Species.getTranslatedName()` et `ItemStack.getHoverName()` aussi.
5. Les messages du chat commencent par `[Phantasmon]`.
6. Formats : `%s` pour les paramètres ; les symboles ⇄ ♂ ♀ ★ ✓ s'affichent via la police Unicode de secours de
   Minecraft.

## 2. Espaces de noms

| Préfixe | Nombre de clés | Usage |
|---|---|---|
| `phantasmon.battle.*` | 163 | Lobby, invitations, chrono, formats, fin de combat, spectateurs, erreurs |
| `phantasmon.pc.*` | 113 | Écran PC et éditeur (libellés, boutons, aide, confirmations), bouton ⇄ vers le PC de Cobblemon (D-43) |
| `phantasmon.hub_manager.*` | 74 | Gestionnaire des hubs (page Hubs du menu) |
| `phantasmon.replay.*` | 70 | Menu des replays et lecteur |
| `phantasmon.hub.*` | 65 | Hubs : ancres, entrée, chat, modération |
| `phantasmon.trade.*` | 64 | Échange en direct (écran, invitations), erreurs d'échange |
| `phantasmon.rewards.*`, `phantasmon.look.*` | 48 | Récompenses et apparences (TODO-37) |
| `phantasmon.admin.*`, `phantasmon.admins.*` | 38 | Commandes d'admin, page Admins |
| `phantasmon.ghost.*` | 19 | Sortie/rappel, overlay de l'équipe Phantasm, connexion WebSocket |
| `phantasmon.community_offer.*` | 8 | Question posée sur Cobblemon Academy (D-44) |
| `phantasmon.privacy.*`, `phantasmon.account.*` | 15 | Onglet Confidentialité, refus de suppression d'un compte (D-45) |
| `phantasmon.settings.*`, `phantasmon.ui.*` | 41 | Page Paramètres (adresse du backend), style des menus |
| `phantasmon.auth.*`, `phantasmon.update.*` | 16 | Connexion, version, erreurs Mojang, nouvelle version |
| `phantasmon.pokemon.*` | 15 | Import, export, erreurs de légalité et de place |
| `cobblemon.ability.*` | 14 | Talents des nouvelles Méga-Évolutions (D-42), absents de Cobblemon |
| `phantasmon.music.*`, `phantasmon.menu.*` | 21 | Menu Phantasmon (catégories, Musiques) |
| `phantasmon.error.*` | 8 | Erreurs génériques (`not_authenticated`, `network`, `ownership_mismatch`, `unknown`, `request_reused`, `rate_limited`, `validation_failed`, `malformed_request`) |
| `phantasmon.move.*` | 4 | Puissance, précision, PP des attaques |
| `key.phantasmon.*`, `key.categories.phantasmon` | 3 | Touches (`open_pc`, `hub_manager`) et leur catégorie |
| `phantasmon.wheel.*` | 3 | Entrées de la roue Cobblemon |
| `phantasmon.ping.*`, `phantasmon.preview.*`, `phantasmon.no_backend` | 5 | Ping de santé, aperçus enregistrés, message sans adresse de backend |

## 3. Codes d'erreur traduits

La correspondance complète code → clé est dans le catalogue du backend :
`Phantasmon-Backend/Documentation/reference/error-codes.md`. Pour ajouter un code :

1. l'ajouter dans `BackendErrorMessages.KEYS` ;
2. ajouter la clé dans `fr_fr.json` et `en_us.json` ;
3. compléter la colonne « Clé de traduction client » du catalogue.

## 4. Vérifier

```bash
python -c "import json;a=json.load(open('src/main/resources/assets/phantasmon/lang/fr_fr.json',encoding='utf-8'));b=json.load(open('src/main/resources/assets/phantasmon/lang/en_us.json',encoding='utf-8'));print(sorted(set(a)^set(b)) or 'OK')"
```

En jeu : changer la langue de Minecraft et vérifier qu'aucun texte n'apparaît sous forme de clé brute.
