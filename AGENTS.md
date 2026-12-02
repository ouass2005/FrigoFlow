# Instructions FrigoFlow

Ce fichier définit les règles à suivre par Codex lorsqu’il intervient comme outil d’assistance au développement de FrigoFlow. Cette assistance porte sur l’implémentation, la recherche de solutions techniques et la correction des bugs, en tenant compte des fonctionnalités demandées, des choix visuels et des retours d’essais. Les étapes représentatives, les décisions et les vérifications sont présentées dans AI_LOG.md.

- Kotlin et Jetpack Compose avec Material 3 ; une seule Activity.
- Suivre Navigation 3 et Room 3 comme presentes dans les cours fournis.
- Verifier les versions compatibles avant de modifier Gradle ; centraliser les versions dans libs.versions.toml.
- Separer navigation, UI, ViewModel et repositories. Aucun acces DAO ou reseau dans les composables.
- Placer chaque ViewModel dans son fichier *ViewModel.kt ; les Route relient les dependances aux ecrans, les composants UI recoivent des valeurs et callbacks.
- Formater le Kotlin avec des retraits de 4 espaces et des appels multilignes lisibles ; preferer les arguments nommes dans les longues listes de callbacks.
- Exposer des StateFlow en lecture seule ; collecter avec collectAsStateWithLifecycle.
- Conserver les saisies utiles lors des recreations avec SavedStateHandle ou rememberSaveable selon leur portee.
- Entites et DAO dans data/local ; les ecrans recoivent des modeles metier.
- Room utilise KSP, des DAO suspend ou Flow et un schema exporte versionne.
- Rediger et valider docs/donnees.md avant d'implementer la base.
- Ne pas utiliser allowMainThreadQueries ou de migration destructive.
- Demander les permissions au moment de l'action et offrir une issue utilisable en cas de refus.
- Stocker les textes visibles dans les ressources Android.
- Aucune cle, aucun keystore ou local.properties dans Git.
- Documenter les decisions, erreurs constatees et verifications reelles dans AI_LOG.md.
- Ne jamais declarer un build, un test ou un scenario manuel reussi sans execution.
- Une fois le wrapper cree : compiler avec gradlew.bat assembleDebug, tester avec gradlew.bat testDebugUnitTest et verifier gradlew.bat lintDebug.

## Scan et API

- CameraX et ML Kit avec modele embarque ; ne jamais envoyer les images a l'API.
- Camera facultative et liee au cycle de vie. Toujours conserver le repli par code saisi ou ajout manuel.
- Les vues Android d'apercu doivent etre clippees a leurs dimensions Compose ; verifier une capture une fois le flux video actif, pas uniquement pendant son chargement.
- Une recherche explicite par code ; jamais d'appels reseau repetes pour chaque frame. Delais limites, User-Agent et attribution Open Food Facts.
- Cache JSON prive via AtomicFile, acces hors du thread principal. Le schema Room de l'inventaire ne change pas pour ce cache reconstructible.
- Pour les tests sur l'emulateur de l'utilisateur, installer les APK avec adb install -r puis am instrument. Ne pas effacer ses donnees ; les tests utilisent des bases et des caches temporaires distincts.
- Les categories proposees viennent des tags canoniques Open Food Facts, jamais d'une supposition d'apres le nom ou la marque. Conserver le choix manuel, les anciens libelles et la possibilite de corriger la suggestion.

## Rappels

- Activation volontaire, permission demandee lors de l'activation et inventaire utilisable en cas de refus.
- WorkManager sans horaire exact promis ; relire l'inventaire a l'execution et limiter le resume a un par date locale.
- Les tests utilisent des preferences et aliments isoles. Ne jamais modifier les produits utilisateur pour provoquer un rappel.

## Recettes

- Catalogue local dans res/raw, sans reseau. Conserver les ingredients, portions, quantites et etapes dans les ressources.
- Correspondances par noms et synonymes explicites, pas par categorie ou sous-chaine ; eviter les faux positifs (lait/chocolat au lait, pommes/pommes de terre).
- Exclure les dates passees et compter chaque ingredient une seule fois. Ne pas assimiler une quantite d'inventaire a des grammes/ml.
- Consulter une recette ne modifie pas l'inventaire. Les tests utilisent des produits fictifs hors de la base utilisateur.

## Identite et portions

- Palette FrigoFlow fixe vert foret/creme/abricot, avec variante sombre ; ne pas laisser les couleurs dynamiques Android remplacer cette identite.
- Garder les sources du logo vectoriel et l'icone Android coherentes. Les illustrations d'accueil sont decoratives ; les recettes utilisent les vraies photographies demandees par l'utilisateur, avec credits et licences dans docs/photos.md.
- Quantites des recettes numeriques avec unites distinctes. Ne pas arrondir les ingredients comptes a l'entier ; ne pas multiplier les temps de cuisson par le nombre de personnes.
- Portions 1 a 12 ; ajustements manuels sauvegardes dans l'etat de la fiche, sans modification de l'inventaire. Refuser les valeurs invalides et tester la restauration d'etat.

## Stocks et courses

- Conserver le nombre d'emballages et les mesures restantes comme deux informations distinctes. Une ancienne ligne ne devient jamais une masse ou un volume estime.
- Toute evolution Room conserve un schema exporte et un test de migration sur fichier ancien. Ne pas effacer la base utilisateur pour installer ou tester.
- Les associations explicites priment sur les noms ; aucune conversion de densite g/ml/cuilleres. Les stocks inconnus ne doivent pas donner une fausse garantie de suffisance.
- Agreger les besoins de plusieurs recettes avant soustraction du stock. Remplacer un projet de meme recette, ne pas le doubler. Les coches ne modifient pas le frigo.
- Favoris et courses : AtomicFile, acces IO et mutex ; une lecture corrompue doit signaler une erreur et preserver le fichier.
- Les etiquettes vegetariennes sont explicites et verifiees selon les ingredients du catalogue ; ne pas les deviner d'apres le titre.

## Sauvegarde volontaire

- Les copies de produits passent par l'export JSON explicite et la restauration confirmee ; ne jamais ecraser un produit existant a l'import.
- Les sauvegardes automatiques Android et les transferts automatiques sont exclus explicitement dans le manifeste et les deux fichiers de regles. Ne pas modifier ce choix sans mettre a jour docs/donnees.md et les tests associes.

## Journal et bilan personnel

- Conserver le bilan réflexif personnel en dernière section de AI_LOG.md ; insérer les nouvelles entrées de développement avant ce bilan.
- Fonder le bilan sur les réponses de l'utilisateur et les événements vérifiés. Ne pas lui attribuer une maîtrise du code, des choix ou des apprentissages qu'il n'a pas confirmés.
