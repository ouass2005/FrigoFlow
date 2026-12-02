# Stock, favoris et courses

## Correspondance et stock

Dans le formulaire produit, Ingrédient pour les recettes propose la reconnaissance automatique, une association explicite au catalogue ou l'exclusion des correspondances. Une association explicite prime sur le nom, sans supposition de marque.

Le nombre historique de produits reste compris entre 1 et 999. Le stock mesure est facultatif, de 0 a 1 000 000, en g/kg/ml/l/piece/tranche/gousse/cuillere a soupe : il decrit le total restant pour la ligne, tous emballages compris. Laisser vide conserve une quantite inconnue. Les lignes migrees restent inconnues jusqu'a saisie volontaire.

Conversions : kg vers g, litres vers ml, normalisation des unites comptees. Pas de conversion de densite entre masse et volume, ni entre cuilleres et grammes. Les lots reconnus non perimes sont additionnes. Si le stock connu suffit, la recette le signale ; s'il existe un lot inconnu ou incompatible et que le total connu est insuffisant, le manque ne pretend pas etre exact. Un stock nul n'ameliore pas le score et ne declenche pas un rappel.

## Favoris et vegetarien

Les coeurs ajoutent/retirent un favori persistant. Le filtre Mes favoris se combine avec recherche, duree, ingredients et vegetarien. Etiquettes vegetariennes explicites : absence de viande et poisson dans la recette, oeufs et laitages possibles. Le produit reel, notamment le fromage, doit correspondre au regime choisi. Les deux recettes non etiquetees sont la salade de riz au thon et le croque-monsieur.

## Courses

Le bouton d'une fiche enregistre les portions et les quantites ajustees. Chaque recette a un seul projet : un nouvel ajout remplace son projet. Les besoins de plusieurs projets sont regroupes par ingredient et unite compatible, puis le stock est soustrait une seule fois. Les produits a date depassee ne sont pas deduits.

Les besoins a stock incertain sont marques a verifier avant achat. Les cases ne changent pas l'inventaire ; il faut renseigner les produits achetes dans le frigo. Les nouvelles quantites de besoin ont de nouvelles cles de coche pour ne pas conserver une validation obsolete. Modifier un projet retire les coches existantes. Retirer une recette recalcule les besoins ; Vider la liste demande confirmation et preserve les favoris et aliments.

Stockage : cooking.json prive versionne, AtomicFile sous mutex et publication Flow apres ecriture reussie. Les erreurs ne sont pas transformees en liste vide. Pas de serveur ni transmission des stocks, favoris ou courses a Open Food Facts.

## Finitions des parcours

Les filtres de recettes reviennent à la ligne sur petit écran. « À utiliser vite » conserve les recettes utilisant un produit à date proche. « Stock suffisant » exige des quantités connues et suffisantes pour tous les ingrédients, pour les portions affichées sur les cartes. Réinitialiser efface tous les filtres et la recherche.

Les courses affichent la progression et peuvent masquer les achats cochés. Le partage Android contient uniquement les achats restants, avec la mention de stock incertain si nécessaire ; il ouvre le sélecteur Android sur action explicite, sans envoi automatique.

## Mode cuisine
Depuis une fiche, « Cuisiner pas à pas » ouvre une préparation guidée. Chaque validation coche l’étape correspondante ; « Précédente » permet de la relire sans la décocher. Le retour à la fiche conserve l’avancement ; rouvrir reprend à la première étape non cochée. Une préparation déjà terminée affiche sa confirmation ; « Recommencer la préparation » dans la fiche remet les cases à zéro. Les portions choisies restent affichées et aucun aliment n’est déduit automatiquement. Le mode et l’étape résistent à une recréation d’activité. Le maintien de l’écran allumé est limité au mode guidé visible.

Dans la liste, « Filtres » ouvre ou replie les critères. Un compteur indique les filtres actifs lorsqu’ils sont cachés. La recherche reste visible et la remise à zéro efface recherche et critères.
