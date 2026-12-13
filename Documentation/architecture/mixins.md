# Mixins

> Configuration : `src/client/resources/phantasmon.client.mixins.json` (`"required": true`,
> `"defaultRequire": 1`). `src/main/resources/phantasmon.mixins.json` est vide. Vérifié le 2026-10-03 contre
> Minecraft 1.21.1 et Cobblemon 1.8.1.

## 1. Politique

- Un Mixin n'est ajouté que lorsqu'aucune API publique (Fabric, Cobblemon) ne permet d'obtenir le comportement.
- Les Mixins restent **minces** : ils interceptent et délèguent ; la logique est dans une classe normale.
- `defaultRequire = 1` : si une cible disparaît ou change (mise à jour de Minecraft ou de Cobblemon), le jeu
  **refuse de démarrer** avec une erreur Mixin explicite, au lieu de se comporter faussement en silence.
- Les Mixins visant Cobblemon utilisent `remap = false` (Cobblemon n'est pas obfusqué par Minecraft).
- Chaque Mixin n'agit **que** sur les combats ou écrans Phantasmon ; tout le reste (combats Cobblemon normaux,
  autres paquets) passe sans changement.

## 2. Inventaire

| Mixin | Cible | Point d'injection | Rôle | Délègue à |
|---|---|---|---|---|
| `ClientCommonPacketListenerImplMixin` | `net.minecraft…ClientCommonPacketListenerImpl.send` (vanilla) | `@Inject` HEAD, annulable | Arrête le `BattleSelectActionsPacket` d'un combat Ghost avant qu'il parte vers le serveur Minecraft et le donne au moteur local | `GhostBattles.onLocalChoice` |
| `DistributionUtilsMixin` | `com.cobblemon.mod.common.util.DistributionUtilsKt.runOnServer` | `@Inject` HEAD, annulable | Sur un client pur, `runOnServer` jette en silence chaque message Showdown (pas de `MinecraftServer`). Uniquement pour les appels venant du thread `phantasmon-battle`, le bloc est remis en file sur ce thread | `BattleThread` |
| `ActionEffectTimelineMixin` | `com.cobblemon.mod.common.api.moves.animations.ActionEffectTimeline.run` | `@Inject` HEAD, annulable | Pour un combat Ghost hébergé ici, n'exécute pas l'animation côté serveur (pas d'entités serveur) et la confie au relais d'animations | `GhostActionEffects.intercept` |
| `ActionEffectInstructionsMixin` | `setFuture` de 7 instructions Cobblemon (`Move`, `Damage`, `Boost`, `Activate`, `Cant`, `Prepare`, `Start`) | `@Inject` HEAD | Relie l'animation interceptée à son instruction : lanceur, cibles, cibles ratées, nombre de coups | `GhostActionEffects.bind` |
| `MoveInstructionMixin` | `MoveInstruction.invoke$lambda$1` (Cobblemon 1.8.1) | `@Redirect` de l'écriture du champ `future` | `MoveInstruction` écrit `future` directement (PUTFIELD) sans passer par `setFuture` : la redirection transforme cette écriture en appel `setFuture`, vu par le Mixin précédent | — |
| `InitializeInstructionIllusionMixin` | `InitializeInstruction.invoke` (Cobblemon 1.8.1) | `@Inject` HEAD | Combats Ghost seulement : place les Pokémon de tête et leur déguisement d'Illusion (`[is]`), que Cobblemon ne place que pour les Pokémon qui ont une entité dans le monde | `battle.GhostBattleActor` |
| `BedrockActiveAnimationLoopMixin` | `BedrockActiveAnimation.run` (Cobblemon 1.8.1) | `@Inject` HEAD, annulable | Termine une animation ponctuelle après un cycle même si son pack la marque en boucle : le `cry` de Kyurem (CCC), joué pour ses attaques spéciales et de statut, se rejouait jusqu'à la fin du combat. Vaut pour toutes les entités | `pokemon.AnimationCycles` |
| `InteractWheelGuiFactoryMixin` | `com.cobblemon.mod.common.client.gui.interact.wheel.InteractWheelGuiFactoryKt.createPlayerInteractGui` | `@Inject` RETURN | Ajoute « Échange Ghost » et « Combat Ghost » à la roue d'interaction avec un joueur | `wheel.GhostWheelOptions` |
| `InteractWheelGuiAccessor` | `InteractWheelGUI.options` (champ privé) | `@Accessor` | Accès à la `Multimap` d'options que `init()` transforme en boutons | — |
| `PokemonEntityMixin` | `com.cobblemon.mod.common.entity.pokemon.PokemonEntity.canBattle` (Cobblemon 1.8.1) | `@Inject` HEAD, annulable | Renvoie `false` pour les entités Phantasmon : Cobblemon les prenait pour des Pokémon sauvages (pas de propriétaire côté serveur), d'où la ligne « Appuyez sur R pour lancer le combat » sous leur étiquette, et la touche R qui aurait défié une entité inexistante côté serveur | `ghost.PhantasmonEntities` |
| `PokemonRendererMixin` | `com.cobblemon.mod.common.client.render.pokemon.PokemonRenderer.resolveBaseLabel` (privée, Cobblemon 1.8.1) | `@Inject` HEAD, annulable | Les entités Phantasmon (Ghost dans le monde, Pokémon de combat Ghost) affichent toujours leur nom, même si l'espèce n'est pas au Pokédex du joueur (sinon « ??? ») ; les vrais Pokémon gardent la règle du Pokédex. Le nom est lu sur le `Pokemon` (surnom, sinon nom de l'espèce), **jamais** via `PokemonEntity.getName()` / `getTitledName()` : d'autres mods s'y branchent (catchindicator, présent dans le modpack, y remet « ??? » + suffixes) | `ghost.PhantasmonEntities` |
| `ClientLevelHubBuildMixin` | `net.minecraft.client.multiplayer.ClientLevel.setServerVerifiedBlockState` | `@Inject` HEAD, annulable | Construction du Hub (D-34) : un bloc que le serveur envoie à la place d'un faux bloc (mise à jour de bloc, de section) est mis de côté au lieu d'effacer la construction | `hub.HubBuilds.interceptServerBlock` |
| `MultiPlayerGameModeHubBuildMixin` | `net.minecraft.client.multiplayer.MultiPlayerGameMode.startDestroyBlock` / `continueDestroyBlock` / `destroyBlock` / `useItemOn` | `@Inject` HEAD, annulable | Faux blocs du Hub incassables ; clic droit dessus jamais envoyé au serveur (il poserait un vrai bloc dans le vide) ; portes, trappes, portillons ouverts localement | `hub.HubBuilds.isFake` / `use` |
| `ClientPacketListenerCommandsMixin` | `net.minecraft.client.multiplayer.ClientPacketListener.handleCommands` | `@Inject` HEAD | Garde le dernier arbre de commandes du serveur : `admin.CommandTreeRefresher` le rejoue quand le statut admin change, pour que Fabric recopie les commandes client (sinon `/phantasmon admin` restait absent après un `/phantasmon login` en cours de partie). Remplace `ClientCommands.refreshCommandCompletions()`, absent de Fabric API 0.116 | `admin.CommandTreeRefresher` |
| `ScreenChatActionMixin` | `net.minecraft.client.gui.screens.Screen.handleComponentClicked` | `@Inject` HEAD, annulable | Les boutons du chat de Phantasmon (accepter ou refuser un échange ou un combat, chrono, confirmation du redémarrage) portent `phantasmon-action:<nom>` : le clic lance l'action enregistrée au lieu d'une commande (D-39) | `command.ChatActions` |
| `PokemonBattleSpectatorMixin` | `com.cobblemon.mod.common.api.battles.model.PokemonBattle.sendSpectatorUpdate` (Cobblemon 1.8.1) | `@Inject` HEAD | Sur l'hôte d'un combat Ghost, transmet chaque mise à jour que le moteur destine à ses spectateurs (aucun joueur serveur ici) au relais vers les spectateurs Phantasmon (D-31) | `GhostBattles.onSpectatorUpdate` |
| `BattleBackButtonReplayMixin` | `com.cobblemon.mod.common.client.gui.battle.subscreen.BattleBackButton.render` (remappé, `Renderable`) et `isHovered` (Cobblemon 1.8.1) | `@Inject` HEAD, annulable | Pendant un replay, cache le bouton retour de Cobblemon et le rend inactif : il terminait le combat sans le paquet de fin qu'écoute Showtime, et l'ambiance restait dans le monde (2026-12-13). On quitte par la ✕ du replay | `ReplayPlayer.playing` |
| `PokemonHeldItemSwapMixin` | `com.cobblemon.mod.common.pokemon.Pokemon.swapHeldItem` (Cobblemon 1.8.1) | `@Inject` HEAD, annulable | Sur la copie de combat d'un combat hébergé, l'objet change sans poster `HeldItemEvent`, dont le contexte MoLang plantait sur un client relié à un serveur dédié (match nul quand une baie était mangée, 2026-11-27) | `GhostBattlePokemonFactory.isBattleCopy` |
| `HidePartyBindingMixin` | `HidePartyBinding.onPress` (Cobblemon) | `@Inject` HEAD, annulable | La touche « masquer l'équipe » passe de l'équipe Cobblemon à l'équipe Ghost, puis à rien | `GhostPartyHud` |
| `PartyShiftBindingMixin` | `UpShiftPartyBinding.onPress`, `DownShiftPartyBinding.onPress` (Cobblemon) | `@Inject` HEAD, annulable | Les touches haut et bas de l'équipe déplacent la sélection Ghost quand l'équipe Ghost est affichée (TODO-23) | `GhostPartyHud` |
| `PartySendBindingMixin` | `PartySendBinding.onRelease` (Cobblemon) | `@Inject` HEAD, annulable | La touche d'envoi (R) fait sortir ou rappelle le Ghost choisi ; visant l'avatar d'un joueur d'un autre serveur dans un hub, ouvre la roue d'interaction Ghost en local | `GhostPartyHud`, `HubAvatars.aimedAvatar`, `PhantasmonApi.openAimedWheel` |
| `BattleExtrasPartyMixin` | `name.modid.client.LocalBattlePartyTracker.getLocalPartySnapshot` / `getLocalParty` (Cobblemon Battle Extras, facultatif) | `@Inject` HEAD, annulable, `require = 0` | Dans un combat Phantasmon, l'équipe locale de Battle Extras est l'équipe qui combat, pas l'équipe Cobblemon | `BattleExtrasCompat.ownParty` |
| `BattleExtrasSlotsMixin` | `name.modid.client.PartyInfoSideRenderer` (Battle Extras, noms intermédiaires) | `@ModifyVariable`, `@Inject`, `@WrapOperation`, `require = 0` | Colonne de son équipe : chaque case montre son Pokémon et non une Poké Ball, portrait rouge une fois K.O., objets virtuels de Phantasmon dans l'infobulle | `BattleExtrasCompat` |
| `BattleExtrasOpponentSlotsMixin` | `name.modid.client.OpponentInfoSideRenderer` (Battle Extras, noms intermédiaires) | `@Inject`, `@WrapWithCondition`, `@WrapOperation`, `require = 0` | Colonne de l'adversaire : pas de Poké Ball derrière les portraits, portrait rouge une fois K.O. | `BattleExtrasCompat` |
| `EntityRendererVoiceIconMixin` | `net.minecraft.client.renderer.entity.EntityRenderer.renderNameTag` (vanilla) | `@Inject` TAIL | Icône de Simple Voice Chat à gauche du nom des avatars des hubs (parle, chuchote, muet, sans voix) | `HubVoice.iconOf` |
| `VaryingModelRepositoryLookMixin` | `VaryingModelRepository.getTexture` (Cobblemon 1.8.1) | `@Inject` RETURN, annulable | Filtre d'apparence (TODO-37) : un Pokémon portant l'aspect `phantasmon_filter_<id>` prend la copie recolorée de sa texture, dans le monde comme dans les menus | `LookTextures.filtered` |
| `RenderTypeLookMixin` | `net.minecraft.client.renderer.RenderType.entityCutout` / `entityCutoutNoCull` (vanilla) | `@Inject` HEAD, annulable | Apparences (TODO-37) : un Pokémon holographique est dessiné translucide, et la coque lumineuse d'un menu en lumière additive | `LookTextures.renderType` |
| `PosableEntityModelLookMixin` | `PosableEntityModel.renderToBuffer` (Cobblemon 1.8.1) | `@Redirect` | Apparences (TODO-37) : la pose du modèle est gardée jusqu'au dessin de la coque lumineuse, qui suit ainsi le corps | `LookShellLayer` |

Phantasmon déclare **25** Mixins (16 après le découpage du 2026-10-29, D-37). Les cinq de la mise en scène des
combats (`CameraMixin`, `GameRendererShowtimeMixin`, `BattleGuiShowtimeMixin`, `EntityGlowMixin`,
`MusicManagerMixin` : caméra, champ de vision et calque des spectacles, écran de combat masqué, halo Téra, musique
de Minecraft coupée pendant la musique de combat) sont partis dans Cobblemon Battle Showtime
(`../Cobblemon-Battle-Showtime`, `cobblemon_battle_showtime.mixins.json`), à revalider aussi à chaque mise à jour.

## 3. Après une mise à jour de Cobblemon ou de Minecraft

1. Mettre à jour `cobblemon_version` (identifiant de version **Modrinth**, pas le numéro) ou `minecraft_version`
   dans `gradle.properties`.
2. Lancer le jeu (`./gradlew runClient`) : une erreur Mixin au démarrage désigne la cible modifiée.
3. Décompiler la nouvelle classe cible (`javap -c -p`) et vérifier pour chaque ligne du tableau :
   - la signature de `createPlayerInteractGui`, le champ `options` et l'enum `Orientation` ;
   - le nom de la lambda `invoke$lambda$1` de `MoveInstruction` (généré par le compilateur Kotlin, **le plus
     fragile**) et l'écriture du champ `future` ;
   - la liste des instructions qui appellent `setFuture` (en ajouter si de nouvelles instructions lancent des
     animations) ;
   - `ActionEffectTimeline.run` et `DistributionUtilsKt.runOnServer`.
4. Rejouer la recette de [`guides/testing-and-qa.md`](../guides/testing-and-qa.md) : roue d'interaction, combat
   hébergé par un hôte LAN **et** par un client pur, animations d'attaque, boosts et statuts.

Symptôme utile : un effet d'animation non relié à son instruction laisse un `WARN … was not claimed by any
instruction` dans le log.
