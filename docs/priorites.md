# Priorites des produits

Regles du 21 novembre 2026. Reference : date locale du telephone, sans heure.

| Ecart entre date limite et aujourd'hui | Etat |
| --- | --- |
| Negatif | Date depassee |
| 0 a 2 jours inclus | Urgent |
| 3 a 5 jours inclus | Bientot |
| 6 jours et plus | Plus tard |

La date saisie et le produit restent les seules donnees stockees. La priorite est calculee, jamais enregistree dans Room.
Le tri existant reste date limite croissante, puis nom et id. Les produits depasses restent visibles en premier.
L'etat est ecrit en toutes lettres avec un repere relatif ; la couleur n'est pas le seul indicateur.
Le calcul porte sur les dates civiles, pas sur des durees de 24 heures.
La date est relue au retour a l'ecran ; une app ouverte actualise les priorites au plus tard dans la minute suivant le changement de jour.
