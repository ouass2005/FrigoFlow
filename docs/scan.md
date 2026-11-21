# Scan et recherche produit

Le scan lit uniquement les codes EAN/UPC et les codes numeriques compatibles. CameraX et ML Kit lisent les images sur l'appareil avec le modele embarque. Aucune image n'est envoyee a Open Food Facts.

La permission CAMERA est demandee apres une action explicite. Un refus laisse la saisie du code et l'ajout manuel disponibles ; apres refus permanent, le bouton ouvre les reglages de l'app. La camera est liee au cycle de vie et liberee en quittant l'ecran.

Une recherche explicite envoie uniquement le code a l'API publique HTTPS Open Food Facts v2, avec un User-Agent FrigoFlow et une liste de champs limitee. Aucun compte ni cle n'est requis pour ce parcours de lecture. Les requetes ont des delais limites et ne sont pas repetees automatiquement.

Le nom francais est prefere, sinon le nom disponible ; marque optionnelle. Les tags de categorie proposent une famille francaise selon docs/categories.md. La categorie proposee reste modifiable ; sans correspondance, l'utilisateur choisit dans la liste. La date limite et la quantite restent a confirmer par l'utilisateur.

Les produits reconnus sont mis en cache dans filesDir/product-cache, un fichier JSON atomique par code. Les acces fichiers et reseau sont hors du thread principal. Ce cache ne modifie pas le schema Room de l'inventaire. Un cache contenant les informations de categorie est reutilise sans appel reseau et signale comme local. Les anciens caches sans champ categoryTags sont enrichis si possible ; hors ligne, le nom connu reste disponible. Pas de promesse de fraicheur des donnees du cache.

Cas distincts : code invalide, produit absent, erreur reseau, camera indisponible, autorisation refusee. L'ajout manuel reste accessible. Navigation 3 separe inventaire et scan ; le resultat pre-remplit le formulaire sans enregistrer automatiquement un aliment.

Sources :
- https://developer.android.com/media/camera/camerax/mlkitanalyzer
- https://developers.google.com/ml-kit/vision/barcode-scanning/android
- https://openfoodfacts.github.io/openfoodfacts-server/api/
