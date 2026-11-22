# Idees de repas

## Catalogue

Dix preparations redigees pour le projet et embarquees dans res/raw/recipes.json. Ce catalogue local est independant d'Open Food Facts et ne necessite ni compte, ni cle API, ni connexion. Il contient les ingredients, des quantites pour deux personnes, une duree indicative et les etapes. Eau, sel et poivre sont ajustes selon la preparation ; ils ne comptent pas dans le classement.

LocalRecipeRepository charge les recettes hors du thread principal. Aucun schema Room ajoute : l'inventaire reste la source des produits disponibles. La navigation liste/fiche utilise Navigation 3 et un identifiant stable serialisable.

## Correspondances

Comparaison du nom complet normalise avec une liste explicite de synonymes par ingredient : casse, accents, ponctuation, espaces et ligature oe sont normalises. Aucune inference par categorie ou marque, aucune recherche de sous-chaine : chocolat au lait ne vaut pas lait ; pommes de terre ne vaut pas pommes ; pois chiches secs ne vaut pas pois chiches cuits.

Cette reconnaissance limitee peut manquer un produit commercial dont le nom n'est pas dans la liste. La fiche l'explique ; l'utilisateur peut preciser le nom dans l'inventaire. Le catalogue reste consultable sans correspondance ou avec un frigo vide.

Seuls les produits de quantite positive et de date aujourd'hui ou future participent. Une presence reconnue ne verifie pas la quantite restante en grammes/ml. L'interface demande de verifier les quantites ; aucune mention « recette realisable » n'est deduite du simple nombre de produits.

## Classement

1. Nombre d'ingredients distincts reconnus avec une date entre aujourd'hui et J+2 inclus, decroissant.
2. Proportion des ingredients reconnus, decroissante.
3. Nombre d'ingredients manquants, croissant.
4. Titre puis identifiant pour departager de facon stable.

Plusieurs produits correspondant au meme ingredient ne gonflent pas le score. Les noms reels des produits reconnus sont affiches sur la fiche. Les changements Room actualisent les correspondances ; la date est relue a la reprise de l'ecran et chaque minute lorsqu'il reste ouvert. La consultation ne modifie aucun produit.

## Verification effectuee le 22 novembre 2026

- Tests unitaires : normalisation, faux positifs, dates, doublons, quantites et classement.
- Tests instrumentes : catalogue embarque, navigation liste/fiche/retour, actualisation d'un inventaire fictif et nouvel essai apres erreur de lecture.
- Verification sur emulateur avec l'inventaire existant, sans produit de demonstration ajoute.

Resultats : 30 tests unitaires et 20 tests instrumentes reussis sur l'ensemble du projet ; assemblage et lint reussis. Captures de la liste et de la fiche des crepes examinees avec le lait utilisateur reconnu.

Ouverture du catalogue apres arret force et relance en mode avion verifiee ; recettes et correspondance du lait presentes. Mode avion restaure a son etat initial desactive apres l'essai.
