# Categories en francais

Liste de rayons choisie pour les courses du quotidien en France ; ce n'est pas une nomenclature officielle ou exhaustive.

- Fruits et legumes
- Produits laitiers
- Oeufs
- Viandes et volailles
- Poissons et crustaces
- Charcuterie
- Pain et viennoiseries
- Pates, riz et cereales
- Epicerie salee
- Epicerie sucree
- Plats prepares
- Alternatives vegetales
- Boissons
- Surgeles
- Autres

Les libelles affiches sont accentues dans les ressources Android. La categorie est selectionnee dans une liste, jamais deduite de la seule marque ou du nom.

## Suggestion apres scan

Les champs categories_hierarchy et categories_tags d'Open Food Facts fournissent des identifiants de taxonomie. Une correspondance explicite, testee dans FoodCategoryTest, propose une famille. Les familles specifiques passent avant leurs ancetres generiques : une soupe est un plat prepare, une boisson vegetale une alternative vegetale, une viennoiserie de la boulangerie. Une categorie absente ou inconnue laisse le choix vide ; Autres reste disponible.

La suggestion est affichee sur le resultat du scan et transmise avec le nom au formulaire. L'utilisateur peut la remplacer avant l'enregistrement. Aucun produit n'est ajoute automatiquement.

## Compatibilite

- La colonne Room category reste un texte ; aucune migration ni changement de schema.
- Toute categorie personnalisee existante reste affichee et conservee si l'utilisateur ne la change pas.
- Le cache produit ajoute categoryTags, nullable par defaut pour lire les anciens fichiers JSON.
- Un ancien cache sans ce champ est enrichi a la prochaine recherche si l'API repond. Hors ligne, le nom deja connu reste utilisable et le choix de categorie reste manuel.
- Une liste de tags vide signifie que l'API a ete interrogee mais ne fournit pas de categories ; elle n'entraine pas de requetes repetees.

Reference : https://openfoodfacts.github.io/documentation/docs/Product-Opener/v2/products/get-product-by-code/
