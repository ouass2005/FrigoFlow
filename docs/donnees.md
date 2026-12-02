# Dictionnaire de donnees - version 1

Specification du 21 novembre 2026, avant implementation Room.

## Table foods / FoodEntity

| Colonne | Type Kotlin / SQLite | Contraintes | Origine |
| --- | --- | --- | --- |
| id | String / TEXT | Cle primaire, non nul | UUID genere a l'ajout |
| name | String / TEXT | Non nul, texte non vide apres trim | Nom saisi |
| category | String / TEXT | Non nul, texte non vide apres trim | Categorie saisie |
| quantity | Int / INTEGER | Non nul, de 1 a 999 | Quantite saisie |
| expiryEpochDay | Long / INTEGER | Non nul | LocalDate.toEpochDay(), date sans heure ni fuseau |

Le modele metier Food conserve LocalDate ; la conversion se fait dans le repository.
Depuis l'etape categories, les nouvelles categories sont choisies dans la liste de docs/categories.md. Les textes personnalises deja enregistres sont conserves a l'edition ; le type et le schema restent inchanges.
Une seule table pour cette etape. Aucun aliment de demonstration ajoute automatiquement.

## Requetes de cette etape

1. Observer tous les produits : Flow, ORDER BY expiryEpochDay ASC, name ASC, id ASC.
2. Inserer un produit : suspend, conflit de cle refuse.

3. Modifier un produit par son id : suspend, toutes les valeurs metier remplacees apres validation ; renvoie le nombre de lignes modifiees. Aucun nouvel id, aucune insertion si absent.
4. Supprimer un produit par son id : suspend, renvoie le nombre de lignes supprimees ; confirmation explicite dans l'UI avant l'appel.

Ajout du 21 novembre 2026 : modification et suppression sans changement de colonnes ; le schema reste en version 1. Une ligne absente est signalee a l'utilisateur, et non recreee.

## Base et acces

- Fichier prive frigoflow.db, schema version 1 exporte et suivi par Git.
- Une instance par processus, construite avec le contexte Application.
- Room 3, KSP, AndroidSQLiteDriver, aucun acces bloquant dans l'UI.
- Aucune migration destructive. Toute evolution de schema impose une migration et un test.
- Une erreur d'ecriture garde le formulaire ouvert et affiche une erreur ; une erreur de lecture affiche un etat distinct d'un frigo vide.

## Validation prevue

- Comparer le schema genere avec les cinq colonnes ci-dessus.
- Inserer dans une base sur fichier, fermer, rouvrir et relire.
- Verifier le tri par date et la conversion exacte de LocalDate.
- Modifier et supprimer dans une base de test, puis rouvrir ; verifier aussi qu'un id absent ne cree pas de ligne.
- Installer sans effacer les donnees, ajouter via l'UI, forcer l'arret puis relancer.
- Les produits de la version precedente etaient seulement en memoire : ils ne peuvent pas etre recuperes apres arret du processus.

## Evolution version 2 - specification avant implementation (22 novembre)

Ajout nullable a foods : ingredientId TEXT (association explicite a une definition de recette), stockAmount REAL (quantite restante totale de cette ligne, non negative), stockUnit TEXT (g/kg/ml/l/piece/tranche/gousse/cuillere). Les trois colonnes sont nulles pour les lignes existantes : aucune inference de volume/masse a partir de quantity. quantity garde son sens de nombre de produits/emballages.

Migration automatique additive 1 vers 2 ; aucune suppression ni reconstruction destructive. Test sur fichier version 1 avec un produit existant, puis reouverture en version 2. Validation atomique des champs au meme enregistrement que les donnees historiques ; stockAmount/stockUnit fournis ensemble.

Favoris et projets de courses : fichier JSON prive versionne, ecriture AtomicFile sous mutex, publication reactive apres ecriture reussie. Les projets sont identifies par recette : un nouvel ajout de la meme recette remplace ses portions au lieu de doubler les besoins. Les besoins compatibles sont regroupes avant deduction du stock pour ne pas soustraire plusieurs fois le meme stock. Les cases cochees ne modifient aucun aliment. Une erreur de lecture du fichier ne doit pas etre transformee en liste vide puis ecraser les donnees.

Implementation et verification : schema 2 exporte ; test sur une base v1 contenant un produit conserve, puis mesures enregistrees et relues apres fermeture. Migration generee : trois ALTER TABLE ADD COLUMN nullable DEFAULT NULL, sans suppression de table.

## Evolution version 3 - marque (specification avant implementation)

Ajout nullable de brand TEXT a foods. Migration additive automatique 2 vers 3, sans changement des lignes existantes ; anciens produits sans marque conservee restent null. Le resultat Open Food Facts pre-remplit nom, marque et categorie connue ; les trois restent modifiables avant enregistrement. Marque facultative limitee a 200 caracteres, sans inference sur un nom commercial. Les mises a jour du formulaire historique doivent conserver les mesures, associations et marque existantes si ces champs ne sont pas edites.

Le schéma 3 exporté contient la colonne brand nullable. La migration générée ajoute cette colonne avec DEFAULT NULL. La mise à jour locale utilise une installation conservant les données et une sauvegarde privée préalable hors dépôt.

## Sauvegarde volontaire du frigo
Format JSON FrigoFlow version 1, sélection de fichiers par Storage Access Framework. Inclut tous les champs Food, sans changer le schéma Room 3. Taille maximale 2 Mio et 2 000 produits ; validation intégrale (identifiants uniques, types, dates, quantités, unités et nombres finis) avant insertion. La restauration est une fusion par identifiant : les lignes déjà présentes restent inchangées. Insertion de liste Room avec IGNORE dans une transaction générée ; aucun effacement. Un aperçu et une confirmation précèdent toute écriture. Favoris, projets et réglages restent hors de cette sauvegarde. Les tests emploient uniquement fichiers de cache et bases distinctes.

## Politique Android de copie automatique - 1er décembre 2026
Les copies volontaires de produits passent par l’export JSON déjà décrit. allowBackup est désactivé ; les règles Android 11 et antérieures excluent les domaines root, file, database, sharedpref et external. Les règles Android 12 et suivantes excluent les mêmes domaines pour cloud-backup et device-transfer. Cela ne supprime pas les données locales existantes ni les exports déjà choisis par l’utilisateur, et ne prétend pas effacer d’anciennes copies système. L’export du frigo ne contient toujours pas les favoris ni les réglages des rappels. Le test BackupPersistenceTest vérifie le manifeste et chaque groupe d’exclusions en plus de l’aller-retour manuel. Source technique : https://developer.android.com/identity/data/autobackup .
