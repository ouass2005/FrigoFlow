<p align="center">
  <img src="store/icon.png" width="96" height="96" alt="Icône FrigoFlow : un réfrigérateur et une feuille">
</p>

# FrigoFlow

**Moins de gaspillage, plus d’idées repas.**

FrigoFlow aide à savoir ce qu’il reste dans le frigo, à repérer les aliments à utiliser en priorité et à trouver quoi cuisiner. L’application s’adresse notamment aux étudiants, aux colocations et aux personnes qui souhaitent mieux organiser leurs achats alimentaires.

**Android 11 et versions suivantes · Kotlin · Jetpack Compose · Room 3**

## Aperçu

Captures natives de la version actuelle sur Samsung Galaxy A16, sous Android 15. Le frigo est montré dans son état réel, sans ajout de produits pour les captures.

| Accueil | Recettes | Fiche recette |
| :---: | :---: | :---: |
| <img src="store/screenshots/01-accueil.png" width="220" alt="Accueil de FrigoFlow et premier ajout"> | <img src="store/screenshots/02-recettes.png" width="220" alt="Catalogue des recettes avec photographies"> | <img src="store/screenshots/03-recette.png" width="220" alt="Fiche du chocolat chaud onctueux"> |

| Mode cuisine | Ajout de produit | Rappels |
| :---: | :---: | :---: |
| <img src="store/screenshots/04-mode-cuisine.png" width="220" alt="Préparation guidée, une étape à la fois"> | <img src="store/screenshots/05-formulaire.png" width="220" alt="Formulaire plein écran avec champs défilants"> | <img src="store/screenshots/06-rappels.png" width="220" alt="Activation volontaire des rappels et choix du délai"> |

La fiche de présentation, les descriptions et les fichiers graphiques se trouvent dans [store/](store/README.md).

## Fonctionnalités

| Besoin | Réponse de FrigoFlow |
| --- | --- |
| Suivre ses aliments | Ajout, modification, suppression et recherche par nom ; catégorie, marque facultative, nombre de produits et date limite. |
| Repérer les priorités | Dates proches ou dépassées, filtres et tris de l’inventaire. |
| Réduire la saisie | Scan caméra ou saisie d’un code-barres, puis préremplissage depuis Open Food Facts quand le produit est référencé. |
| Trouver un repas | 30 recettes embarquées, classées selon les ingrédients reconnus et les dates proches ; recherche, filtres et favoris. |
| Adapter une recette | Portions de 1 à 12 personnes, ajustement des quantités et suivi des étapes dans un mode cuisine dédié. |
| Compléter les ingrédients | Liste de courses issue des recettes choisies, besoins regroupés, cases à cocher et partage Android sur action explicite. |
| Limiter les oublis | Rappels facultatifs, délai réglable de 1 à 7 jours et gestion du refus d’autorisation. |
| Conserver son frigo | Export JSON volontaire et restauration avec aperçu, sans remplacement des produits déjà enregistrés. |

L’interface propose un thème clair et un thème sombre. Les photographies culinaires sont embarquées avec leurs crédits.

## Utilisation

1. **Ajouter un produit** : saisir son nom, sa catégorie, sa quantité et sa date. La marque et le stock mesuré sont facultatifs.
2. **Scanner**, si souhaité : autoriser la caméra au moment du scan ou saisir le code manuellement. Vérifier les informations proposées, puis compléter la quantité et la date.
3. Consulter les produits à utiliser en priorité et ouvrir **Idées de repas**.
4. Choisir une recette, ajuster les portions et lancer **Cuisiner pas à pas**. Les ingrédients manquants peuvent être ajoutés à la liste de courses.
5. Activer les **Rappels** uniquement si l’on souhaite recevoir des notifications.

## Fonctionnement local et limites

- L’inventaire, les recettes, les favoris et les projets de courses sont utilisables hors ligne. La recherche d’un nouveau code-barres sur Open Food Facts nécessite une connexion ; les résultats déjà mis en cache peuvent servir de repli.
- Open Food Facts est une base contributive. Un code peut être absent ou incomplet ; l’ajout manuel et la correction des informations restent disponibles. La quantité et la date limite ne sont pas déduites du code-barres.
- Le nombre de produits ou d’emballages est distinct d’un stock en grammes, millilitres ou unités. Les quantités inconnues sont signalées ; elles ne donnent pas une fausse garantie qu’une recette est entièrement réalisable.
- Les correspondances utilisent des noms normalisés, des synonymes et les associations choisies dans le formulaire. Un produit commercial peut nécessiter une association manuelle à un ingrédient.
- Consulter une recette ou terminer ses étapes ne déduit pas automatiquement les aliments du frigo. Les cases de la liste de courses ne modifient pas non plus l’inventaire.
- Les rappels utilisent WorkManager : leur exécution dépend d’Android et de ses contraintes de veille. L’application limite le résumé à un envoi par date locale ; elle ne promet pas d’heure exacte.

## Architecture et choix techniques

L’interface Compose reçoit des états et des callbacks. Les ViewModels gèrent les opérations et les états d’écran ; les repositories et contrôleurs isolent la persistance, le réseau et les services Android.

```mermaid
flowchart LR
    UI["Interface Compose"] --> VM["ViewModels"]
    VM --> R["Repositories"]
    R --> DB["Room : inventaire"]
    R --> LOCAL["JSON et fichiers locaux"]
    R --> API["Open Food Facts"]
    VM --> C["Contrôleur des rappels"]
    C --> W["WorkManager et notifications Android"]
```

| Élément | Choix et justification |
| --- | --- |
| Interface et navigation | Jetpack Compose, Material 3 et Navigation 3 ; une seule Activity. |
| État et lifecycle | ViewModels et StateFlow, collecte liée au lifecycle, `rememberSaveable` pour les saisies et réglages d’interface en cours. |
| Inventaire | Room 3, DAO et migrations additives ; schémas exportés dans `app/schemas/`. |
| Recettes | Catalogue JSON embarqué dans `res/raw/recipes.json` : consultation sans réseau ni serveur. |
| Cache, favoris et courses | Fichiers privés avec écriture atomique ; leur structure convient à ces petits ensembles de données. |
| Préférences des rappels | SharedPreferences pour deux valeurs simples : activation et délai. |
| Scan et recherche produit | CameraX, décodage local ML Kit et client HTTP Open Food Facts, avec cache et repli manuel. |
| Rappels | WorkManager pour la planification et API de notifications Android pour l’affichage. |

```text
app/src/main/java/fr/paris8/frigoflow/
├── navigation/       Destinations et navigation
├── ui/               Écrans, composants, Route et ViewModels
├── data/             Modèles, contrats, repositories et sauvegarde
│   ├── local/        Room et cache de produits
│   ├── remote/       Client Open Food Facts
│   └── recipes/      Catalogue, correspondances, stocks et courses
└── notifications/    Préférences, moteur, planification et notifications
```

La rotation et les recréations d’activité sont prises en compte pour les saisies, les portions et les étapes en cours. Les aliments, favoris et projets de courses sont persistés séparément. Les flux de données et les règles de migration sont décrits dans [docs/donnees.md](docs/donnees.md).

## Données et autorisations

L’application fonctionne sans compte ni backend à héberger. Le code de FrigoFlow n’envoie pas l’inventaire à Open Food Facts : les recherches portent sur les codes-barres. Les images de la caméra servent au décodage local, pas aux requêtes de recherche produit.

La caméra est facultative et demandée lors de son utilisation. Sur les versions d’Android concernées, l’autorisation des notifications est demandée lors de leur activation. En cas de refus, l’inventaire et l’ajout manuel restent utilisables.

L’export de sauvegarde passe par le sélecteur de fichiers Android et une action volontaire. Il contient les produits, pas les favoris ni les préférences des rappels. La restauration ajoute les identifiants absents sans écraser les lignes existantes. Les sauvegardes Android automatiques sont désactivées.

## Compiler et lancer

### Prérequis

- Android Studio compatible avec les versions fixées dans `gradle/libs.versions.toml` et le wrapper Gradle du projet.
- Le JDK fourni avec Android Studio, sélectionné comme **Gradle JDK**.
- Android SDK Platform 37, Platform-Tools et les composants demandés par la synchronisation Gradle.
- Un téléphone ou un émulateur sous Android 11 / API 30 au minimum.
- Une connexion pour télécharger le wrapper, les dépendances et les composants SDK lors de la première configuration.

### Dans Android Studio

1. Ouvrir le dossier du projet contenant `settings.gradle.kts`.
2. Laisser la synchronisation installer les dépendances et les composants SDK nécessaires.
3. Sélectionner la configuration **app**, puis un téléphone autorisé pour le débogage USB ou un émulateur.
4. Lancer l’application avec **Run**.

### En ligne de commande

Depuis la racine du projet, sous PowerShell :

```powershell
# Si JAVA_HOME n’est pas déjà défini, utiliser le JDK de son installation Android Studio.
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
.\gradlew.bat lintDebug
```

Sous macOS ou Linux, utiliser les mêmes tâches avec `./gradlew` et un JDK configuré. L’APK de débogage est produit dans `app/build/outputs/apk/debug/app-debug.apk`.

Les chemins du SDK restent dans `local.properties`, généré localement et exclu du dépôt. Les versions des dépendances sont centralisées dans `gradle/libs.versions.toml` ; le wrapper fourni fixe la version de Gradle.

## Vérifications

Les tests JVM couvrent notamment les dates, les validations, les correspondances d’ingrédients, les portions, les stocks et les erreurs réseau. Les tests Android couvrent les parcours Compose, Room et ses migrations, les refus d’autorisation, les sauvegardes, les rappels et les recréations d’activité.

Dernier bilan exécuté, le **2 décembre 2026**, sur la version du correctif d’ouverture des rappels :

| Contrôle | Résultat |
| --- | --- |
| Application et APK de tests | Assemblages réussis |
| Tests unitaires JVM | 53 tests, aucun échec ni erreur |
| Tests Android ciblés | 12 tests réussis sur Samsung Galaxy A16, Android 15 |
| Android Lint | Aucune erreur, 18 avertissements |

Le 1er décembre, la version du formulaire plein écran avait aussi validé 53 scénarios Android en deux campagnes. Cette campagne complète n’a pas été répétée après le correctif limité aux rappels ; les résultats datés et incidents sont conservés dans [AI_LOG.md](AI_LOG.md). Les captures de présentation ont été prises le 2 décembre sans modification du code applicatif.

Pour exécuter un ensemble de tests isolés sur un seul téléphone physique connecté, en conservant ses données :

```powershell
.\gradlew.bat assembleDebugAndroidTest
adb -d install -r app/build/outputs/apk/debug/app-debug.apk
adb -d install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb -d shell am instrument -w -e class fr.paris8.frigoflow.InventoryEditingTest,fr.paris8.frigoflow.RecipeNavigationTest,fr.paris8.frigoflow.ReminderOpeningTest,fr.paris8.frigoflow.UiStabilityTest fr.paris8.frigoflow.test/androidx.test.runner.AndroidJUnitRunner
```

Ces scénarios utilisent des repositories fictifs ou des fichiers et bases distincts de l’inventaire utilisateur.

## Évolution par rapport au pitch

Le cœur du pitch est conservé : inventaire local, scan, suivi des dates, rappels et idées de repas. Le suivi des priorités distingue aussi les dates dépassées. Les portions ajustables, les stocks mesurés facultatifs, le mode cuisine, les favoris, la liste de courses et l’export JSON complètent ce parcours.

Deux choix techniques ont été précisés pendant le développement : Navigation 3 pour la navigation, et des préférences simples pour les rappels plutôt qu’une table Room dédiée. Room reste utilisé pour l’inventaire. Les extensions envisagées au pitch, comme le bilingue, les statistiques et un widget, restent des pistes d’évolution.

## Documentation et crédits

- [Fiche de présentation et captures](store/README.md)
- [Données, migrations et sauvegarde](docs/donnees.md)
- [Scan et recherche produit](docs/scan.md)
- [Recettes et correspondances](docs/recettes.md)
- [Stocks, favoris et courses](docs/cuisine.md)
- [Rappels](docs/rappels.md)
- [Photographies : auteurs, sources et licences](docs/photos.md)
- [Instructions de l’agent](AGENTS.md)
- [Journal de développement assisté par IA](AI_LOG.md)

Les informations produits proviennent d’[Open Food Facts](https://world.openfoodfacts.org/). Les photographies des recettes sont des illustrations réelles dont les crédits sont conservés dans l’application et dans la documentation. Les sources du logo se trouvent dans [store/logo.svg](store/logo.svg).
