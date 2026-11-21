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
