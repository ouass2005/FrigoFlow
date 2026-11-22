# FrigoFlow

Application Android pour suivre les aliments, limiter les oublis et proposer des repas simples.

## Etat au 22 novembre 2026

Le projet Android initial a ete lance sur l'emulateur par l'utilisateur.
Le premier inventaire et son formulaire utilisent maintenant Room 3 pour la persistance locale.
Modification au clic sur un produit ; suppression avec confirmation. Les operations restent enregistrees dans Room.
Priorites affichees : date depassee, urgent (J0 a J+2), bientot (J+3 a J+5), plus tard (J+6 et plus), avec un repere relatif.
Scan CameraX/ML Kit, recherche Open Food Facts, cache local et pre-remplissage du formulaire. Navigation 3 separe inventaire et scan ; saisie manuelle en secours.
Liste de 15 categories en francais, suggestion apres scan quand les tags sont reconnus, correction manuelle et conservation des anciens libelles.
Rappels facultatifs avec permission contextuelle et notification native verifiee. Trente recettes locales avec ingredients reconnus/manquants, quantites, etapes et classement par date proche et proportion d'ingredients disponibles.
Les bilans de validation par fonctionnalite sont decrits ci-dessous et dans AI_LOG.md. Camera virtuelle et recherche API reelle verifiees.
L'utilisateur a valide l'ajout, la rotation et les champs invalides avant le passage a Room.
L'arret force et la relance de l'inventaire ont ete verifies via adb. Le lait de l'utilisateur est conserve lors des mises a jour.
Le pitch retrouve dans Downloads doit encore etre confirme comme la version remise.

## Fonctionnalites prevues

1. Ajouter, modifier et supprimer un aliment : nom, categorie, quantite et date limite.
2. Scanner un code-barres et rechercher le produit dans Open Food Facts ; saisie manuelle en cas d'echec.
3. Trier les aliments par date et urgence, sans presenter un aliment perime comme sur a consommer.
4. Recevoir des rappels facultatifs avant la date limite.
5. Consulter des recettes integrees, classees selon les ingredients disponibles et urgents.

## Installation de l'environnement

1. Installer Android Studio stable depuis https://developer.android.com/studio.
2. Lancer le Setup Wizard et installer les composants SDK proposes.
3. Conserver le JDK fourni avec Android Studio pour Gradle.
4. Installer Android SDK Platform-Tools et, si necessaire, Android Emulator depuis SDK Manager.
5. Creer une Empty Activity : FrigoFlow, Kotlin, package fr.paris8.frigoflow.
6. Utiliser API 30 comme minimum de depart, sous reserve des contraintes des dependances.
7. Enregistrer le projet Android dans ce dossier, en conservant ces documents.
8. Lancer le projet de base sur un telephone ou un emulateur avant les ajouts.

Git est deja disponible sur le PC. Ne pas installer separement Kotlin ou Gradle : utiliser les outils du projet et son wrapper.

## Organisation cible

- navigation/ : pile et destinations Navigation 3.
- ui/inventory/, ui/editor/, ui/scan/, ui/recipes/, ui/settings/ : Route, Screen et ViewModel par ecran.
- data/ : modeles metier et contrats des repositories.
- data/local/ : Room 3, entites, DAO, conversion et base.
- data/remote/ : client Open Food Facts et modeles reseau.
- notifications/ : planification des rappels et notifications Android.

## Ordre de realisation

1. Projet vide execute, depot Git et premier commit reel.
2. Navigation, inventaire vide et formulaire avec validation.
3. Dictionnaire de donnees valide, puis Room et CRUD persistant.
4. Tri par urgence et tests de dates.
5. Camera, scan, API et gestion des echecs.
6. Rappels, permissions et tests sur appareil.
7. Recettes locales et correspondance des ingredients.
8. Tests de rotation, relance, reseau coupe et refus des permissions.
9. Finitions, captures reelles, store listing, presentation et bilan IA.

Les bonus viennent apres la stabilite du perimetre principal. Ne pas inventer d'historique Git ni de validations.

## Livrables

- Code, README avec installation, architecture et captures reelles.
- AGENTS.md et AI_LOG.md avec bilan reflexif final.
- store/ : descriptions, icone 512 x 512, au moins quatre captures reelles et politique de confidentialite.
- Presentation PDF et video de secours pour la demonstration.

Commandes de verification : `gradlew.bat assembleDebug`, `gradlew.bat testDebugUnitTest`, `gradlew.bat lintDebug`.
Derniere execution : assembleDebug, testDebugUnitTest et lintDebug reussis.
Tests sur appareil : installer les APK avec adb install -r puis lancer am instrument, afin de conserver les donnees utilisateur ; voir la commande ci-dessous.
Les tests de persistance utilisent des bases temporaires distinctes et verifient ajout, modification, suppression, tri et dates apres reouverture.
InventoryEditingTest verifie le parcours Compose, dont l'annulation de suppression avant confirmation.
InventoryPriorityTest verifie les quatre libelles et les dates relatives. Les seuils et l'actualisation quotidienne sont decrits dans docs/priorites.md et testes separement.
ProductScannerTest verifie le decodeur ML Kit sur un EAN genere et le cache apres recreation. ScanNavigationTest verifie le pre-remplissage sans insertion automatique et le repli manuel en cas d'erreur.

## Recherche produit

Le bouton Scanner ouvre la camera facultative et la saisie de code. Exemple public verifie : 3017620422003 renvoie Nutella et propose Epicerie sucree. Utiliser ce produit pre-remplit le nom et la categorie connue ; cette derniere reste modifiable. La quantite et la date restent a confirmer. Les regles sont dans docs/categories.md.
Le scan d'un emballage sur une vraie camera reste a tester sur un appareil physique. Sur l'emulateur, la camera affiche sa scene virtuelle ; la saisie du code permet de tester la recherche.
Les details du cache et de la transmission du code sont dans docs/scan.md.
Attention : une execution Gradle des tests sur appareil peut desinstaller l'application. Pour conserver les donnees de demonstration, installer les deux APK avec `adb install -r` et lancer les tests via `adb shell am instrument -w -e class fr.paris8.frigoflow.FoodPersistenceTest,fr.paris8.frigoflow.InventoryEditingTest fr.paris8.frigoflow.test/androidx.test.runner.AndroidJUnitRunner`.

Room : https://developer.android.com/jetpack/androidx/releases/room3

## Rappels

La cloche de l'inventaire ouvre les rappels. Activation volontaire, delai de 1 a 7 jours (2 par defaut) et bouton de notification de test. Android demande l'autorisation a l'activation ; un refus conserve l'acces a l'inventaire et propose les reglages systeme.

WorkManager controle les dates periodiquement et apres modification des produits. Un resume au maximum par jour, pour les produits dont la date n'est pas encore depassee. Android peut retarder le controle ; aucun horaire exact n'est garanti. Les regles et limites figurent dans docs/rappels.md.

Verification manuelle le 22 novembre : refus puis acceptation de la permission, notification native recue, clic vers l'inventaire et reglages conserves apres relance. Aucun produit utilisateur modifie pour ces essais.

Validation du 22 novembre : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest (24 tests) et lintDebug reussis ; suite instrumentee complete via adb : 17 tests reussis. Lint signale 23 avertissements et aucune erreur. Dans l'environnement CLI restreint, la signature des tests a utilise une copie locale du certificat de debug existant, hors depot, sans changer la configuration du projet.

## Idees de repas

Depuis l'inventaire, ouvrir Idees de repas puis choisir une carte. Trente recettes en francais sont integrees et disponibles hors ligne. La fiche donne les ingredients, quantites pour deux personnes et etapes ; la liste indique les ingredients reconnus et ceux a prevoir.

Les recettes utilisant des produits a date proche passent en tete, puis celles ayant la plus grande proportion d'ingredients reconnus. Dates passees exclues. La reconnaissance repose sur des noms et synonymes explicites ; un nom commercial inconnu peut ne pas correspondre. Une quantite d'inventaire ne garantit pas la quantite necessaire en grammes ou ml. Consulter une recette ne modifie aucun produit. Regles detaillees : docs/recettes.md.

Validation apres cet ajout : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest (30 tests) et lintDebug reussis ; suite instrumentee complete via adb : OK (20 tests). Lint : aucune erreur, 24 avertissements. Liste et fiche verifiees sur l'emulateur avec le lait existant, sans modification des produits utilisateur.

## Identite visuelle et recettes adaptables

Palette vert foret, creme et abricot choisie par l'utilisateur, theme sombre assorti, logo original frigo/feuille et icone Android. Sources et exports dans store/logo.svg et store/icon.png (512 x 512). Guide : docs/design.md.

L'accueil propose des compteurs reels, une recherche nom/categorie et des filtres de dates. Les 30 recettes se recherchent par titre ou ingredient et se filtrent par duree (30 minutes ou moins) ou ingredients reconnus.

Dans une fiche, les boutons moins/plus choisissent 1 a 12 personnes et recalculent les quantites. Le crayon ajuste un ingredient ; les ajustements suivent ensuite les portions. Reinitialiser retrouve les valeurs de la recette pour les portions choisies. L'etat est conserve lors des recreations d'ecran. Les temps de cuisson restent indicatifs ; les quantites d'inventaire restent des unites de produits et ne garantissent pas la masse ou le volume disponible.

Validation de la refonte : assemblages principal et tests, 34 tests unitaires et lint reussis (0 erreur, 30 avertissements). Les 22 cas instrumentes ont ete valides apres reexecution des groupes corriges ; details des deux attentes de test corrigees dans AI_LOG.md. Captures reelles : store/screenshots/accueil.png, recettes.png, recette-portions.png et accueil-sombre.png. Le lait utilisateur est conserve.

## Stock et projets de courses

Depuis le formulaire produit, associer si besoin un ingrédient et saisir le stock restant total avec son unité. Les anciennes lignes conservent un stock inconnu. Les fiches calculent les manques selon les portions et les mesures compatibles ; les stocks inconnus restent explicitement a verifier.

Les coeurs enregistrent les favoris. Filtres favoris et vegetarien combinables avec recherche et duree. Le bouton de courses d'une fiche enregistre ses portions/quantites ; la liste regroupe les besoins avant de soustraire le stock une seule fois. Ajouter deux fois la meme recette remplace ses portions. Cocher une course ne modifie pas le frigo.

Details : docs/cuisine.md ; migration additive Room 1 vers 2 : docs/donnees.md. Favoris et projets dans un fichier JSON prive AtomicFile, sans backend.

Validation actuelle : assembleDebug, assembleDebugAndroidTest, 43 tests unitaires et lintDebug reussis (0 erreur, 30 avertissements). 29 cas Android distincts valides, dont migration, persistance et trois nouveaux parcours ; un ancien test de chargement a ete adapte au nouveau consommateur de catalogue puis son groupe a ete relance avec succes. Details dans AI_LOG.md.
