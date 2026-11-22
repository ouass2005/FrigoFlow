# Rappels de date limite

## Regles

- Desactives par defaut ; activation explicite avec autorisation Android 13+.
- Delai reglable de 1 a 7 jours, valeur initiale 2 jours.
- Produits eligibles : date d'aujourd'hui jusqu'a aujourd'hui + delai inclus. Les dates deja depassees sont exclues des rappels et restent visibles dans l'inventaire.
- Un resume au maximum par date locale, avec au plus trois noms affiches. Identifiant de notification stable, pas une notification par aliment.
- Les reglages et la derniere date d'envoi sont persistants dans des preferences Android privees. Les aliments restent dans Room ; schema inchange.
- Le bouton de test utilise une notification distincte et ne consomme pas le rappel quotidien. Aucun aliment de demonstration n'est ajoute.

## Planification

WorkManager 2.12.0 : travail periodique unique toutes les 12 heures et controle ponctuel unique a l'activation ou apres modification de l'inventaire. Le worker relit Room au moment de l'execution. Un mutex partage evite les doublons entre controles concurrents.

Android peut differer l'execution selon la batterie et la veille. Aucun horaire exact promis, aucun acces aux alarmes exactes ou service permanent. Une fermeture normale ou un redemarrage conserve le travail ; un arret force par l'utilisateur bloque les taches jusqu'a la prochaine ouverture. La planification est reconciliee au demarrage de l'app.

Desactiver les rappels annule les travaux uniques et les notifications de l'app. Refuser ou revoquer les notifications laisse l'inventaire utilisable ; le worker ne marque pas la date comme envoyee s'il ne peut pas notifier.

Un clic sur une notification ouvre l'inventaire dans une nouvelle tache. Les notifications masquent leur contenu detaille sur l'ecran verrouille. Les echecs temporaires du worker font l'objet de trois nouvelles tentatives au maximum.

## Verification

- Tests unitaires : fenetre de dates, lendemain, absence de permission, echec d'envoi, inventaire vide et controles concurrents.
- Tests instrumentes : preferences distinctes recreees, worker injecte avec inventaire fictif en memoire, erreur de base, interrupteur et refus d'autorisation.
- Verification manuelle : autorisation, notification de test, clic vers inventaire, persistance des reglages et desactivation.

Sources :
- https://developer.android.com/jetpack/androidx/releases/work
- https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work
- https://developer.android.com/develop/ui/compose/notifications/notification-permission
