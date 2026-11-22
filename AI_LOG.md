# Journal de developpement assiste par IA

## 2026-11-21 - Lecture du sujet et preparation

- Outil : Codex. Le modele exact de cette execution n'est pas expose de facon verifiable.
- Demande : lire le pitch et les six cours, identifier les installations puis accompagner le developpement complet.
- Travail effectue : lecture du sujet, extraction des cours, lecture du pitch retrouve dans Downloads, verification des emplacements usuels des outils.
- Constat : Git disponible ; Android Studio et SDK non trouves aux emplacements verifies. L'inventaire materiel via CIM est refuse ; RAM non determinee.
- Decisions provisoires : garder les cinq fonctions du pitch, suivre Navigation 3 et Room 3 des cours, commencer par un projet vide executable.
- Verification : aucun code Android genere, aucune compilation, aucun test applicatif effectue.
- Points a confirmer : version exacte du pitch remis, retour du professeur, appareil Android disponible et date finale effective.
- Erreur de l'outil : premiere extraction PDF interrompue par l'encodage console Windows ; corrigee en configurant explicitement la sortie UTF-8.

Ajouter une entree factuelle apres chaque seance importante. Le bilan reflexif sera ecrit a partir du travail reel.

## 2026-11-21 - Premier inventaire

- Outil : Codex ; objectif : sauvegarder le projet initial puis remplacer Hello Android par un inventaire et un formulaire.
- Verification utilisateur : le projet initial s'affiche sur Pixel 6 apres activation de la virtualisation.
- Git initialise avec un premier commit reel ; aucun depot distant configure a ce stade.
- Ajout : modele Food, repository temporaire en memoire, ViewModel et ecran Compose avec formulaire et calendrier.
- Limite explicite : les produits survivent a une rotation via le ViewModel, mais pas a la mort du processus. Room reste a implementer.
- Dependances : lifecycle-viewmodel-compose et lifecycle-runtime-compose, alignees sur la version Lifecycle existante.
- Tests ajoutes : validation des champs et ordre des produits par date.
- Premiere tentative de verification : bloquee par le reseau de l'environnement, avant compilation. Aucune reussite revendiquee.
- Resultat final : assembleDebug et testDebugUnitTest reussis en mode hors ligne ; trois tests passes, dont deux nouveaux tests de validation et de tri.
- Lint non valide : lint-gradle:32.5.2 absent du cache hors ligne ; tentative en ligne interrompue apres attente sans progression.
- APK installe et lance sur Pixel 6 via adb. Captures examinees : inventaire vide et formulaire lisibles, sans chevauchement observe. Ajout interactif complet et rotation restent a tester.
- Retrait du suivi Git des fichiers app/.idea crees lors de l'ouverture accidentelle du module seul ; fichiers locaux conserves.

## 2026-11-21 - Persistance Room

- Verification utilisateur avant cette etape : ajout, rotation et refus des saisies invalides fonctionnent.
- Objectif : conserver les produits apres fermeture, avec Room 3 et KSP conformement au cours 6.
- Methode : dictionnaire docs/donnees.md redige et committe avant les entites et DAO ; cinq colonnes, date sans heure stockee en jours depuis 1970.
- Choix : Room 3.0.3, SQLite 2.7.1 et KSP 2.3.13 comme dans le cours ; versions centralisees dans le catalogue Gradle.
- Implementation : base unique dans Application, repository injectable, DAO asynchrone, UI avec chargement et erreurs de lecture/ecriture.
- Test ajoute : insertion dans une base de test sur fichier, fermeture, reouverture, verification du contenu et du tri ; ne touche pas a frigoflow.db.
- Les erreurs et resultats de verification seront consignes apres execution. Les produits de l'ancien stockage en memoire ne sont pas recuperables apres arret.
- Resultats : assembleDebug, testDebugUnitTest (4 tests) et lintDebug reussis. Le probleme de dependance lint de l'etape precedente est resolu.
- Test instrumente FoodPersistenceTest : 1 test, 0 echec, 0 erreur ; fermeture/reouverture de la base, dates et tri verifies.
- Schema exporte compare au dictionnaire : cinq colonnes, types et nullabilite conformes. Schema ajoute au depot.
- APK reinstalle et lance apres les tests ; inventaire vide verifie par capture, fichier frigoflow.db cree, aucune erreur AndroidRuntime observee.
- Verification manuelle utilisateur de l'ajout puis arret/relance de cette nouvelle version : encore attendue.

## 2026-11-21 - Modification et suppression

- Verification de l'etape precedente : arret force et relance realises via adb ; le lait, sa quantite 1 et sa date du 30 novembre restent affiches.
- Demande : modifier un produit en cliquant dessus, puis le supprimer apres confirmation, avec persistance.
- Dictionnaire complete et committe avant le code ; aucune nouvelle colonne, schema 1 conserve.
- Ajout : mise a jour et suppression par id, controle du nombre de lignes affectees, formulaire pre-rempli et confirmation explicite. Une modification ne cree jamais un produit absent.
- Tests prevus : validation de modification, conservation de l'id, absence de resurrection d'un produit absent, suppression ciblee ; persistance apres reouverture ; parcours Compose avec annulation de suppression.
- Erreur detectee a la compilation : import assertDoesNotExist incorrect dans le test Compose ; c'est une methode du noeud de test, pas un import a ajouter. Import retire, puis compilation relancee.
- Les tests instrumentes seront lances directement via adb avec des bases distinctes et un faux repository pour l'UI afin de conserver l'inventaire de l'utilisateur.
- Premier passage appareil : les deux tests Room passent ; test Compose bloque avant interaction par NoSuchMethodException InputManager.getInstance avec Espresso 3.5.1. Notes officielles AndroidX Test consultees ; passage a Espresso 3.7.0 et AndroidX Test JUnit 1.3.0 pour corriger l'outillage de test. Aucun changement des dependances de production.
- Resultat apres correction : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest et lintDebug reussis ; six tests unitaires et trois tests instrumentes passent (OK, 3 tests).
- Test Compose : clic sur produit, quantite modifiee, demande de suppression annulee sans perte de saisie ni modification de la base, enregistrement puis suppression confirmee.
- Tests Room : reouverture apres modification et suppression, ordre des produits, refus des ids absents et preservation de l'autre produit verifies.
- Verification visuelle du formulaire pre-rempli : textes et boutons lisibles. Inventaire reel inchange : lait, quantite 1, date du 30 novembre. Aucun produit utilisateur supprime.
- Reference de la correction Espresso : https://developer.android.com/jetpack/androidx/releases/test

## 2026-11-21 - Priorites anti-gaspillage

- L'utilisateur confirme le bon fonctionnement de la modification et de la suppression.
- Demande : ajouter date depassee, urgent, bientot et plus tard, avec les produits les plus proches de leur date en premier.
- Regles : docs/priorites.md ; urgent J0 a J+2, bientot J+3 a J+5, plus tard a partir de J+6 ; toute date anterieure est depassee.
- Implementation : fonctions metier testables sur LocalDate, libelles textuels colores et reperes relatifs ; aucune nouvelle dependance ni modification du schema Room.
- Cycle de vie : date combinee au flux du repository, relue au retour et chaque minute pendant l'affichage ; pas de timer persistant en arriere-plan.
- Tests ajoutes : seuils, fins d'annee, jour bissextile, actualisation du ViewModel sans modification du repository, quatre libelles affiches dans Compose.
- Resultats a consigner apres execution.
- Resultats : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest et lintDebug reussis ; neuf tests unitaires et quatre tests instrumentes passent.
- Inspection de la capture et de la hierarchie UI : le lait existant affiche Plus tard / dans 9 jours, quantite 1 et date du 30 novembre. Aucun produit utilisateur modifie.
- Schema et dependances inchanges ; actualisation du jour verifiee en injectant un flux de dates dans le ViewModel, sans toucher a l'horloge du telephone.

## 2026-11-21 - Scan et API produit

- Objectif : scan CameraX/ML Kit, recherche Open Food Facts et pre-remplissage du formulaire, avec repli manuel.
- Architecture : Navigation 3 pour inventaire et scan ; repository de recherche, client HTTPS, cache JSON atomique prive, ScanViewModel et SavedStateHandle. Inventaire Room et son schema inchanges.
- Dependances annoncees : Navigation 3 1.2.0, serialization 1.9.0, CameraX 1.7.0, ML Kit barcode 17.3.0, icones Material core ; ZXing 3.5.3 uniquement pour generer des images de test.
- Source et decisions : docs/scan.md ; camera optionnelle, permission sur action, modele embarque, nom uniquement pre-rempli. Aucune image envoyee au serveur ; date toujours a choisir dans le formulaire.
- Erreur detectee par compilation : Android AtomicFile n'expose pas exists() ; lecture atomique avec traitement du fichier absent/corrompu utilisee a la place.
- Premiere requete de verification depuis PowerShell : erreur TLS dans l'environnement hote ; aucune desactivation de validation des certificats. Verification depuis l'app encore a faire.
- Tests ajoutes : cache hors ligne et parsing, erreurs de recherche, navigation avec pre-remplissage et repli manuel, decodeur ML Kit sur image EAN generee par ZXing.
- Verification depuis l'app : Open Food Facts retourne Nutella / Ferrero pour 3017620422003 ; seconde recherche issue du cache, signalee comme locale. L'erreur TLS de PowerShell ne concerne pas ce parcours Android.
- Permission camera refusee volontairement sur l'emulateur : message adapte, recherche et saisie manuelle toujours accessibles. Relecture du parcours : resultat precedent efface lors d'une autorisation accordee pour permettre le demarrage de l'apercu.
- Premiere suite appareil : 8 tests passes. Apres correction du callback permission : les 4 tests scan/cache/navigation concernes repassent.
- Camera virtuelle confirmee dans l'AVD (virtualscene, pas webcam PC). Capture apres demarrage du flux : debordement de PreviewView observe ; ajout d'un clip natif et Compose, et d'un indicateur de chargement. Nouvelle verification en cours.
- Derniere compilation : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest (13 tests) et lintDebug reussis apres correction du cadrage. Un import de membre BoxScope incorrect, signale par compilation, a ete retire avant cette reexecution.
- Capture du flux actif apres correction : zone camera delimitee en 4:3, image non vide, boutons sous l'apercu sans chevauchement. Camera liberee au retour a l'inventaire.
- Suite instrumentee complete : 8 tests passes ; 4 tests scan/cache/navigation reexecutes avec succes apres correction du callback de permission. Pas d'effacement des donnees utilisateur.
- Limite : reconnaissance sur image EAN testee et apercu virtuel verifie ; scan d'un emballage physique a verifier sur un telephone reel.

## 2026-11-21 - Categories adaptees aux courses en France

- L'utilisateur confirme la reconnaissance de deux produits puis demande une categorie plus simple et adaptee aux produits courants en France.
- Choix : 15 familles lisibles dans une liste, sans clavier ; details dans docs/categories.md. Ce choix de presentation n'est pas une nomenclature nationale officielle.
- Donnees API : lecture des tags canoniques categories_hierarchy/categories_tags, correspondance explicite et priorite aux familles specifiques ; aucune supposition d'apres la marque ou le nom.
- Le resultat et le formulaire proposent la categorie, toujours modifiable. Sans correspondance, l'utilisateur choisit ; Autres est disponible.
- Compatibilite : anciens libelles utilisateur preserves, schema Room inchange ; anciens caches JSON enrichis si possible, sinon repli sur le nom connu hors ligne.
- Tests ajoutes : familles et exceptions, cache ancien/enrichi et parsing, transmission scan-formulaire, choix alternatif et preservation des categories personnalisees.
- Resultats : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest (18 tests) et lintDebug reussis ; suite instrumentee complete : OK, 10 tests.
- Verification reelle : le cache historique Nutella est enrichi depuis l'API et la suggestion Epicerie sucree est affichee puis preselectionnee dans le formulaire.
- Capture du formulaire et du menu examinee : 15 choix francais, textes lisibles, menu borne et defilable, aucun clavier requis. Inventaire utilisateur conserve ; formulaire de demonstration annule sans ajout.

## 2026-11-21 et 2026-11-22 - Rappels de date limite

- Demande : ajouter activation/desactivation, permission Android contextuelle, notifications avant date limite et fonctionnement sans autorisation. Travail repris le 22 novembre apres interruption.
- Choix : WorkManager 2.12.0, controle toutes les 12 heures et apres changement d'inventaire, resume quotidien unique, delai 1 a 7 jours. Aucune heure exacte ni alarme exacte promise ; details dans docs/rappels.md.
- Architecture : moteur de selection et anti-doublon testable, store de preferences privees, notifier Android, scheduler et CoroutineWorker, ecran/ViewModel separes avec Navigation 3.
- Les dates passees sont exclues des rappels. Le worker lit les donnees actuelles ; pas de liste d'aliments figee dans une tache planifiee.
- Reglages persistants et date d'envoi protegee par mutex ; l'inventaire et son schema Room restent inchanges. Une erreur de programmation d'un controle ne doit pas transformer une insertion Room reussie en faux echec de sauvegarde.
- Tests ajoutes : regles de dates et concurrence, refus, echec et nouvel essai, worker injecte et preferences isolees, controles UI.
- Verification reelle le 22 novembre : permission refusee, interrupteur desactive et message explicite ; nouvelle demande acceptee, notification de test visible dans Android, clic ramenant a l'inventaire. Produit utilisateur conserve.
- Environnement apres reprise : une JVM neuve utilisait user.home=C:\ et cherchait C:\.android. Relance CLI avec JAVA_TOOL_OPTIONS=-Duser.home=C:\Users\HP et GRADLE_USER_HOME explicite, sans changer les reglages globaux de Windows. Le refus d'ecriture des metriques Android est non bloquant.
- Les anciens processus Gradle ont ete arretes et la compilation relancee avec un seul worker et un daemon a usage unique pour limiter la memoire.
- Relecture : un timeout de lecture de base est traite comme un echec temporaire et donne lieu a un nouvel essai ; l'annulation du worker reste propagee. Test instrumente ajoute pour cette distinction.
- Persistance manuelle : delai regle a 4 jours, arret force puis reouverture ; activation et delai retrouves sur l'ecran.
- Infrastructure : la signature AndroidTest bloque sur debug.keystore.lock, meme apres autorisation d'ecriture. Utilisation d'une copie du certificat existant et d'un script Gradle d'initialisation local hors depot ; aucun certificat ajoute a Git. Deux essais du hook ont ete corriges (acces au projet, puis moment de configuration) avant nouvelle execution.
- Verification CLI terminee : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest (24 tests, zero echec) et lintDebug reussis avec le hook de signature local. Aucun changement du fichier Gradle du projet pour ce contournement d'environnement.
- Suite instrumentee complete via adb install -r et am instrument : OK (17 tests), dont les cinq tests worker/preferences et deux tests UI des rappels. Bases et preferences de test isolees ; donnees utilisateur preservees.
- Lint : zero erreur, 23 avertissements (versions disponibles, ressources du template, label redondant et suggestions KTX). Les commits SharedPreferences sont volontairement verifies pour signaler un echec d'ecriture.

## 2026-11-22 - Idees de repas

- L'utilisateur valide la prochaine etape : recettes locales selon les produits du frigo.
- Catalogue original de dix preparations dans une ressource JSON Android, sans API supplementaire ni compte. Quantites, portions, durees indicatives et etapes integrees.
- Correspondance explicite du nom normalise avec des synonymes ; aucune supposition par categorie ou marque. Dates passees exclues, ingredients distincts et quantites en unites non converties artificiellement en grammes/ml.
- Classement par ingredients a date proche, proportion reconnue, nombre manquant puis titre/identifiant. Details dans docs/recettes.md.
- Ecrans liste et fiche en Navigation 3, repository local, moteur pur et ViewModel ; actualisation selon Room et le jour local. Consultation sans modification de l'inventaire.
- Six tests unitaires et trois tests instrumentes ajoutes ; verification encore en cours, aucun resultat revendique avant execution.
- Verification CLI : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest (30 tests, zero echec) et lintDebug reussis. Lint : zero erreur, 24 avertissements, dont un conseil de pluriel sur le ratio d'ingredients (les recettes actuelles ont toutes au moins trois ingredients).
- Verification reelle : bouton present sur l'inventaire, lait utilisateur preserve ; crepes puis pain perdu classes en tete avec un ingredient reconnu. Fiche des crepes : lait reconnu, trois ingredients a prevoir, quantites et etapes affichees. Captures de liste et fiche examinees : textes lisibles et defilement disponible.
- Suite instrumentee complete via adb install -r et am instrument : OK (20 tests), dont les trois nouveaux tests de catalogue/navigation/erreur. Aucun effacement de donnees ; 30 tests unitaires + 20 instrumentes reussis.
- Essai hors connexion : mode avion de l'emulateur active, arret force puis relance de l'app ; catalogue recharge et correspondance du lait visibles. Mode avion desactive ensuite (etat initial), retour a l'inventaire. Aucun reglage reseau du PC modifie.

## 2026-11-22 - Refonte visuelle et recettes adaptables

- L'utilisateur demande une esthetique plus aboutie, un logo, davantage de recettes, des portions et quantites manipulables. Direction validee : vert foret, creme et abricot.
- Theme clair/sombre fixe, titres serif et cartes arrondies ; logo vectoriel original frigo/feuille, icone adaptative et exports SVG/PNG 512. Illustrations Compose decoratives, aucune photo empruntee ni dependance externe.
- Accueil refondu avec compteurs reels, recherche et filtres de dates ; nouveaux traitements pour liste/fiches recettes, scan et rappels. Aucun produit utilisateur modifie.
- Catalogue de 10 a 30 recettes ; passage des quantites textuelles a des champs numeriques/unite/note. Portions 1 a 12, ajustement manuel par ingredient, reinitialisation, etat sauvegarde lors des recreations. Aucun changement du schema Room.
- Filtres recettes par duree et ingredient reconnu ; recherche titre/ingredient. La reconnaissance reste conservatrice et ne garantit pas les quantites disponibles.
- Tests ajoutes pour calculs, fractions, saisies invalides, quantites manuelles, restauration et filtres ; controles encore en cours.
- Premiere compilation de refonte : icones Kitchen/Remove absentes du jeu material-icons-core du projet. Remplacement par le logo local et un vecteur moins ; aucune dependance ajoutee. Nouvelle compilation en cours.
- Compilation des tests : conflit de noms StateRestorationTester entre deux packages importes par wildcard. Verification des sources Compose presentes dans le cache Gradle, puis import explicite de la version JUnit4. Nouvelle execution lancee ; le code principal compilait deja.
- Verification intermediaire : assemblage principal/test, 34 tests unitaires et lint reussis (0 erreur, 30 avertissements). Le test portions/ajustements/restauration passe sur emulateur.
- Premier passage UI : le scenario de filtre trouvait le message vide mais assertIsDisplayed echouait car le clavier le laissait hors champ. Ajout du defilement explicite avant verification et retour au filtre. Pas de changement du filtrage pour contourner le test.
- Finition du dialogue quantite : unite affichee en suffixe, libelle sans parentheses vides pour les ingredients comptes. Nouvelle compilation et reexecution des tests concernes prevues.
- Sous charge emulateur, le test historique de timeout des rappels a retourne Success : les deux temporisations courtes (1 ms / 100 ms) rendaient le scenario dependant de l'ordonnancement. Remplacement de delay(100) par awaitCancellation() sous withTimeout : la source ne peut plus produire une liste avant l'annulation attendue. Aucun changement du moteur de rappels. Reexecution du groupe prevue.
- Reexecution ciblee : portions/restauration et les cinq tests worker passent ; le filtre echoue encore. Verification manuelle : « gratin » retourne aussi les tartines gratinees (20 min). L'hypothese initiale d'un simple message hors champ etait incomplete : l'attente de liste vide etait fausse. Test corrige avec « gratin de courgettes » ; aucun changement du moteur pour satisfaire une mauvaise attente.
- Verification visuelle reelle : accueil et liste examines, recherche d'inventaire inconnue puis effacement verifie, lait conserve ; fiche des crepes passee de 2 a 4 personnes avec 250 g farine, 4 oeufs, 500 ml lait, 30 g beurre. Captures conservees dans store/screenshots/.
- Mode sombre verifie visuellement sur l'accueil avec le lait utilisateur : contraste et lisibilite examines. Capture conservee ; mode systeme de l'emulateur restaure a son etat initial « no ».
- Validation finale : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest (34 tests) et lintDebug reussis ; lint 0 erreur, 30 avertissements. Les dernieres modifications suivantes ne concernaient que les attentes des tests instrumentes.
- Campagne instrumentee : 22 cas distincts. Premier passage : 20 succes / 2 echecs ; reexecution des groupes portions et worker : 6 succes / 1 echec (hypothese « gratin » fausse) ; dernier test filtre avec recherche specifique : OK (1 test). Les 22 cas sont ainsi valides apres corrections des tests ; aucune revendication d'une derniere suite complete de 22 sans echec.
- Mode clair retabli et application remise sur l'accueil. Produits utilisateur preserves. Sources, logo, captures et documentation conserves dans le depot local.

## 2026-11-22 - Stock mesure, correspondances, favoris et courses

- Demande : realiser les cinq ameliorations proposees. Ajout ingredientId/stockAmount/stockUnit nullable aux produits, migration Room 3 automatique additive 1 vers 2 ; dictionnaire de donnees ecrit avant implementation.
- Correspondance manuelle ou automatique, avec option explicite de ne pas associer. Stock restant total de la ligne en g/kg/ml/l/piece/tranche/gousse/cuillere, sans reinterpretation des anciens nombres d'emballages.
- Conversion compatible uniquement ; aucune densite inventee pour g/ml/cuilleres. Quantite inconnue ou unite incompatible signalee a verifier, dates passees exclues. Stock nul exclu des rappels et des ingredients comptes comme presents.
- Fichier cooking.json prive AtomicFile sous mutex pour favoris, projets de courses et cases cochees. Lecture corrompue signalee et jamais remplacee silencieusement par un fichier vide.
- Projets identifies par recette : l'ajout remplace ses portions. Regroupement des besoins avant soustraction du stock une seule fois. Cases invalidees lorsque le besoin change et aucune insertion dans l'inventaire lors d'une coche.
- Etiquettes vegetariennes explicites dans les 30 recettes : sans viande ni poisson, avec laitages/oeufs possibles ; precision dans l'UI pour les fromages. Filtres favoris et vegetarien combinables avec la recherche.
- Premiere compilation des fonctions principales reussie ; 41 tests unitaires passes. Le dernier fichier de tests UI a ete ajoute apres la compilation AndroidTest ; une compilation supplementaire de ces tests sera effectuee.
- Sauvegarde locale de la base existante (archive tar dans le dossier work, hors depot) apres arret de l'app, avant installation. Aucun effacement de donnees.
- Reprise apres interruption : 21 des 22 anciens parcours passes ; le test d'erreur ponctuelle de catalogue etait consomme par le nouveau chargement des correspondances dans le formulaire. Fixture adaptee : erreur maintenue jusqu'au clic Reessayer, independante du nombre d'appels.
- Quatre tests Android de persistance/migration passes, dont base v1 sur fichier, sauvegarde/recreation/concurrence du fichier de cuisine, erreur de fichier corrompu et etiquettes vegetariennes.
- Autorisation temporaire du cache Gradle renouvelee apres expiration pendant l'interruption. Aucun changement global de configuration Windows.
- Verification finale CLI : assembleDebug, assembleDebugAndroidTest, testDebugUnitTest (43 tests) et lintDebug reussis ; 0 erreur lint, 30 avertissements.
- Les trois nouveaux parcours UI passent : association manuelle et stock total, favoris/manques/courses selon portions sans modification de l’inventaire, filtres vegetarien et favoris combines a la recherche.
- Reexecution ciblee : OK (6 tests) pour CookingFeatureTest et RecipeNavigationTest, incluant le test de chargement corrige. Bilan : 43 tests unitaires et 29 cas Android distincts valides (4 persistance/migration + 22 anciens parcours + 3 nouveaux), apres relance du groupe concerne ; pas de revendication d'une nouvelle suite unique de 29.
- Controle manuel apres migration reelle : lait present, nombre 1 et date du 30 novembre 2026 conserves. Formulaire : association automatique et stock mesure vide, sans reinterpretation en grammes/ml. Consultation annulee sans enregistrement.
- Acces natif a la liste de courses vide verifie. Captures accueil, liste de courses et formulaire stock examinees/conservees. Aucun projet de demonstration ni favori ajoute dans les donnees utilisateur ; retour a l'accueil.
