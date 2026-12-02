# Identite FrigoFlow

Direction validee par l'utilisateur : vert foret, creme et abricot. Palette fixe (la couleur du fond d'ecran Android ne remplace plus l'identite), variante sombre et typographie serif pour les titres, sans serif pour les informations et commandes.

Logo original vectoriel : refrigerateur a deux compartiments et feuille abricot. Source Android dans drawable/frigoflow_mark.xml, icone adaptative dans ic_launcher_foreground.xml ; export SVG et PNG 512 x 512 dans store/. Les assiettes sont des illustrations Compose decoratives, pas des photos des recettes.

Accueil : wordmark, introduction, trois compteurs sur l'inventaire reel, acces recettes, recherche nom/categorie et filtres Tout / A utiliser vite / Date depassee. Le filtre de date proche couvre aujourd'hui a J+2, sans dates depassees. Les compteurs decrivent l'inventaire complet meme lorsqu'un filtre est actif.

Recettes : recherche par titre ou ingredient, filtres 30 minutes ou moins et Avec mon frigo (au moins un ingredient reconnu, sans garantie de quantite suffisante). Le classement existant reste conserve dans chaque filtre.

Les commandes conservent leurs libelles accessibles ; les illustrations decoratives n'ajoutent pas de bruit vocal. Les contenus longs defilent. Formulaires, scan et rappels reprennent formes, couleurs et textes de cette identite.

## Captures reelles

Accueil clair et sombre, catalogue et fiche pour quatre personnes : store/screenshots/. Captures prises sur l'emulateur avec le lait deja present ; aucun aliment de demonstration ajoute a la base utilisateur. Le mode sombre de l'emulateur a ete restaure apres verification.

## 28 novembre — Photographies demandées par l'utilisateur

Les illustrations vectorielles restent décoratives sur l'accueil. Les recettes utilisent désormais des photographies réelles embarquées, avec descriptifs, mention de présentation indicative et crédits accessibles. Sources, auteurs, licences et conversions : photos.md.

### Sélection des photographies
Préférence utilisateur confirmée pour de vraies photographies. Douze clichés remplacés après examen d'une planche au format des cartes : lumière plus douce, sujet identifiable, présentation soignée. Les images restent des illustrations ; les ingrédients et quantités de la fiche font référence. Les sources et licences individuelles figurent dans photos.md ; photo-sources.json conserve les métadonnées.

### Cuisine guidée et filtres discrets
Les filtres sont repliés initialement. Le bouton affiche leur nombre actif ; replier conserve la sélection, la recherche et la remise à zéro restent accessibles. Le mode cuisine affiche une seule étape avec grands boutons précédent/validation. Il partage les étapes cochées de la fiche et conserve son état à la recréation ; quitter reprend la fiche sans toucher au stock. L’écran reste allumé pendant ce mode.

### Finitions et compréhension des suggestions
Les cartes de produits reçoivent un contour discret, des espacements plus généreux et des compteurs à accents de couleur. Champs de formulaire arrondis sur fond doux, champ date dessiné spécifiquement et raccourci recettes illustré. Les cartes de recettes et les fiches explicitent les ingrédients réellement reconnus et les dates proches ; un rappel distingue reconnaissance et suffisance des quantités. L’écran sauvegarde utilise deux panneaux clairs, création et restauration, dans les deux palettes.
