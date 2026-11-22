# Idees de repas

## Catalogue

Trente preparations redigees pour le projet et embarquees dans res/raw/recipes.json. Ce catalogue local est independant d'Open Food Facts et ne necessite ni compte, ni cle API, ni connexion. Il contient les ingredients, des quantites pour deux personnes, une duree indicative et les etapes. Eau, sel et poivre sont ajustes selon la preparation ; ils ne comptent pas dans le classement.

LocalRecipeRepository charge les recettes hors du thread principal. Les recettes restent hors Room ; les mesures facultatives et associations sont conservees dans foods (schema 2). La navigation liste/fiche utilise Navigation 3 et un identifiant stable serialisable.

## Correspondances

Association explicite choisie par utilisateur en priorite, sinon comparaison du nom complet normalise avec une liste de synonymes par ingredient : casse, accents, ponctuation, espaces et ligature oe sont normalises. Aucune inference par categorie ou marque, aucune recherche de sous-chaine : chocolat au lait ne vaut pas lait ; pommes de terre ne vaut pas pommes ; pois chiches secs ne vaut pas pois chiches cuits.

La reconnaissance automatique peut manquer un nom commercial ; une association explicite permet de le corriger sans renommer le produit. La fiche l'explique ; l'utilisateur peut preciser le nom dans l'inventaire. Le catalogue reste consultable sans correspondance ou avec un frigo vide.

Seuls les produits de quantite positive et de date aujourd'hui ou future participent. Une presence reconnue seule ne garantit pas la quantite restante. Les mesures facultatives compatibles permettent de calculer les manques ; un stock inconnu reste a verifier. L'interface demande de verifier les quantites ; aucune mention « recette realisable » n'est deduite du simple nombre de produits.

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

## Portions et quantites

Le catalogue utilise des quantites numeriques positives, unites et notes distinctes. Portions de 1 a 12 personnes, reference 2 : quantite = base x personnes / portions de reference. Les fractions ne sont pas arrondies a l'unite pour les oeufs ou legumes. Affichage decimal francais, jusqu'a quatre decimales ; les temps de cuisson restent indicatifs.

Le crayon permet d'ajuster un ingredient (saisie de 0,01 a 100 000, virgule ou point). Les NaN, infinis, valeurs nulles ou negatives sont refuses. Changer les portions fait aussi varier proportionnellement les ajustements manuels. Reinitialiser retire les ajustements et retrouve les quantites du catalogue pour les portions choisies.

Portions et ajustements restent dans l'etat sauvegarde de la fiche lors d'une recreation ; une nouvelle consultation independante repart de la recette de base. Aucune modification de la base d'inventaire. Les etapes evitent de repeter des quantites fixes ; les temps ne sont pas multiplies automatiquement. Pour les fractions d'oeuf, l'ecran explique de battre puis prelever la part.

Verification des portions : calculs et saisies en tests unitaires ; ajustement du lait de 500 a 600 ml, restauration de la fiche et reinitialisation verifies sur emulateur. Filtre rapide verifie avec une recherche specifique « gratin de courgettes » : la recherche plus large « gratin » inclut aussi les tartines gratinees de 20 minutes. Catalogue de 30 recettes charge et teste.
