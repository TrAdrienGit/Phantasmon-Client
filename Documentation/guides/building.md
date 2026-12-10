# Compiler le mod

## 1. Prérequis

| Outil | Version | Remarque |
|---|---|---|
| JDK | **25** | Exigé par Fabric Loom 1.18 pour **exécuter** Gradle. Le bytecode du mod reste Java 21. Ne pas « corriger » la CI vers le JDK 21. |
| Git | récent | |
| Python 3 + Pillow | facultatif | Uniquement pour régénérer les textures de l'écran d'échange |

Sans JDK 25, Gradle échoue dès la configuration :

```text
Dependency requires at least JVM runtime version 25. This build uses a Java 21 JVM.
```

Installer un JDK 25 sous Windows :

```powershell
winget install -e --id Microsoft.OpenJDK.25
```

Inutile de changer le `JAVA_HOME` du système : le préciser pour la commande suffit (§2).

## 2. Compiler

Phantasmon dépend de **Cobblemon Battle Showtime** (D-37), un mod à part dans `../Cobblemon-Battle-Showtime`. Phantasmon se
compile contre le jar que Showtime publie dans le dépôt Maven local (`~/.m2`) : à faire une première fois, puis
après chaque changement de Showtime (le script de déploiement le fait lui-même).

```bash
cd ../Cobblemon-Battle-Showtime && ./gradlew build publishToMavenLocal
```

Puis Phantasmon :

```bash
./gradlew build
```

Loom garde sa propre copie de Showtime par version : après une nouvelle publication à la même version, effacer
`.gradle/loom-cache/remapped_mods/remapped/com/mystaria` (démons arrêtés : `./gradlew --stop`), sinon Phantasmon
compile contre l'ancienne. Le script de déploiement le fait.

Sans cette publication, Gradle échoue sur `Could not find com.mystaria:cobblemon-battle-showtime`. En jeu, les deux jars
doivent être dans `mods/` : sans Showtime, Fabric refuse de lancer Phantasmon.

Avec un JDK par défaut différent (exemple, adapter le chemin) :

```bash
JAVA_HOME="C:\Program Files\Microsoft\jdk-25.0.4.101-hotspot" ./gradlew build
```

```powershell
$env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-25.0.4.101-hotspot"
.\gradlew.bat build
```

Résultat : `build/libs/phantasmon-client-<version>.jar` (`version` de `gradle.properties`, dont le correctif
monte de 1 à chaque build local ; 0.2.0 pour la première publication). Ignorer le
`-sources.jar`. Les dépendances (Minecraft, Fabric API, Cobblemon via le Maven Modrinth) sont téléchargées au
premier build.

## 3. Lancer un Minecraft de développement

```bash
./gradlew runClient
```

Lance Minecraft 1.21.1 avec Fabric, Fabric API, Cobblemon et le mod. Pour se connecter au backend, il faut un vrai
compte Microsoft (la session de développement par défaut est hors-ligne et sera refusée).

## 4. Tests unitaires

```bash
./gradlew test
```

Logique pure uniquement (40 tests au 2026-10-03). Détail et recette manuelle :
[`testing-and-qa.md`](testing-and-qa.md).

## 5. Régénérer les textures de l'écran d'échange

```bash
python scripts/generate_trade_textures.py
```

Écrit dans `src/main/resources/assets/phantasmon/textures/gui/trade/`. À relancer après toute modification de
couleur dans le script (valeurs reprises du CSS de la maquette).

## 6. Intégration continue

`.github/workflows/build.yml` (chaque push et pull request) : validation du wrapper Gradle, JDK **25** Microsoft,
`./gradlew build` (compilation et tests), jars publiés en artefact. Gradle est mis en cache (`setup-gradle`).

Showtime est pris sur sa branche `main` et publié en Maven local, puis le build reçoit sa version réelle
(`-Pshowtime_version=…` lue dans son `gradle.properties`) au lieu de celle écrite ici : l'ordre des push et les
montées de version locales faisaient échouer le build quand les deux ne concordaient pas (2026-12-06 et 08). Events
fait de même pour Showtime et Phantasmon.

## 7. Mettre à jour une dépendance

| Dépendance | Où | Attention |
|---|---|---|
| Cobblemon | `cobblemon_version` dans `gradle.properties` | Utiliser l'**identifiant de version Modrinth** du build **Fabric** (les builds Fabric et NeoForge partagent le numéro `1.8.1`). Revalider tous les Mixins : [`architecture/mixins.md`](../architecture/mixins.md). |
| Simple Voice Chat (facultatif, D-36) | `voicechat_api_version` dans `gradle.properties` (Maven `maven.maxhenkel.de`) | API de plugin seulement, en `compileOnly` (jamais embarquée). Rester sur la plus ancienne API compatible avec le modpack (2.5.0 pour la ligne 1.21.1) ; n'utiliser que des méthodes présentes dans cette version. Seul `compat.voicechat.PhantasmonVoicechatPlugin` l'importe. |
| Minecraft / Fabric API / Loader | `gradle.properties`, `fabric.mod.json` | Plancher de Loader volontairement bas (0.18.1) pour la compatibilité avec les modpacks |
| Kotlin stdlib (`compileOnly`) | `build.gradle` | Aligner sur la version embarquée par Cobblemon |
