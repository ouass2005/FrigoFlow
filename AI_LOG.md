# Journal de développement assisté par IA — FrigoFlow

Ce journal présente les principales étapes du développement de mon application FrigoFlow. Durant ce projet, j’ai utilisé Codex comme outil d’assistance au développement, notamment pour l’implémentation de certaines fonctionnalités, la recherche de solutions techniques et la résolution de problèmes rencontrés lors des tests. J’ai défini les fonctionnalités, orienté les choix visuels et évalué les solutions proposées à travers mes essais sur le téléphone.

**Outil :** Codex. **Modèle indiqué dans l’interface et confirmé par mes soins :** GPT-6.1 Sol. La version utilisée n’a pas été relevée séparément à chaque séance.

## 1. Du 21 au 22 novembre — Inventaire, sauvegarde et scan

Mon premier objectif était de construire l’inventaire prévu dans le pitch, en m’appuyant sur les cours. J’ai demandé une sauvegarde des produits après fermeture et une recherche par code-barres. Codex m’a accompagné dans l’implémentation, avec une séparation entre les écrans, les ViewModels et l’accès aux données.

La première version conservait les produits uniquement en mémoire. Ce stockage a été remplacé par Room pour les retrouver après un redémarrage. Pour le scan, la solution retenue utilise Open Food Facts, tout en laissant le nom et la catégorie modifiables et la date à renseigner. Une proposition de code utilisait une méthode inexistante d’AtomicFile ; elle a été corrigée. La persistance a été vérifiée après réouverture, et j’ai essayé la recherche avec deux produits reconnus.

## 2. Du 22 au 28 novembre — Design et recettes

J’ai ensuite souhaité améliorer l’apparence de l’application et proposer davantage de recettes, avec des quantités adaptées au nombre de personnes. J’ai choisi une palette vert forêt, crème et abricot et demandé de vraies photographies culinaires. Les premières images ne me convenaient pas : elles ont été remplacées, avec leurs crédits conservés.

Avec l’aide de Codex, les recettes ont été enrichies et les portions rendues réglables. Le catalogue reste accessible sans réseau. J’ai préféré garder la liste de courses comme fonction secondaire afin de conserver le frigo au centre de l’application. Les vérifications ont notamment porté sur les correspondances entre ingrédients et sur les portions : les noms proches ne doivent pas être confondus, les produits périmés sont exclus et un stock de quantité inconnue n’est pas présenté comme suffisant.

## 3. Du 1er au 2 décembre — Stabilité sur Samsung

Pendant mes essais sur le Samsung, j’ai remarqué des flashs entre les écrans et des sursauts en faisant défiler le formulaire. J’ai décrit ces problèmes à Codex pour rechercher des corrections. Une première solution consistant à désactiver les gestes du panneau n’a pas suffi ; le formulaire a finalement été remplacé par une version plein écran avec des éléments fixes.

J’ai également signalé un clignotement persistant à l’ouverture des notifications. Le chargement des réglages a été revu et les tests complétés pour couvrir les gestes et l’affichage initial. Le 2 décembre, la compilation, les 53 tests unitaires et les 12 tests Android ciblés ont réussi. L’analyse lint ne signalait aucune erreur, mais conservait 18 avertissements. Ces contrôles ont complété mes essais sur le téléphone.

## 4. Le 2 décembre — Documents de remise

J’ai demandé l’aide de Codex pour préparer un README lisible, une fiche de présentation et mon bilan personnel. La documentation présente les fonctionnalités, l’architecture et les étapes de compilation. Les anciennes captures ont été remplacées par celles de la version actuelle et les descriptions précisent les limites du scan et des rappels.

Les liens, les textes et les captures ont été vérifiés. Pour le bilan, j’ai indiqué les points qui m’avaient fait gagner du temps, les difficultés rencontrées et ce que je changerais dans ma méthode. Codex m’a aidé à les mettre en forme. Cette étape concernait les documents de remise et n’a pas ajouté de nouveaux tests de l’application.

J’ai ensuite demandé un support de présentation limité à trois diapositives, accompagné de notes pour l’oral. Les premières propositions visuelles ne me convenaient pas : j’ai demandé une présentation produit avec de grandes captures, une typographie affirmée et des transitions sobres. La version PowerPoint modifiable et le PDF utilisent les captures existantes. La deuxième slide annonce le parcours de démonstration ; la troisième accompagne le retour aux explications techniques. Le déroulé vise 9 min 30. La répétition chronométrée, le partage d’écran et la vidéo de secours restent à préparer.

## 5. Le 8 décembre — Support de remise sans présentation orale

À la suite du message du professeur, j’ai demandé d’adapter les trois diapositives pour qu’elles répondent aux cinq questions sans dépendre d’un oral. J’ai précisé ma motivation : aider les étudiants qui ont déjà un budget serré à éviter la perte de produits oubliés dans leur frigo. Avec l’aide de Codex, le support présente désormais l’application et son origine, les technologies avec leur rôle, les difficultés rencontrées et les améliorations envisagées. L’annonce de démonstration a été remplacée par ces explications. Le PDF et le PowerPoint ont été relus après rendu, sans modification du code applicatif. Leur ajout au dépôt reste à effectuer après validation du support.

## Bilan réflexif personnel - 2 décembre 2026

L’utilisation de Codex comme outil d’assistance m’a surtout fait gagner du temps sur l’implémentation et la correction des bugs. À partir de mes demandes, j’ai pu explorer des solutions techniques puis évaluer leur résultat dans l’application.

La principale difficulté a été l’installation de l’environnement Android et l’utilisation du téléphone virtuel. Les problèmes de démarrage et les lenteurs ont retardé les premiers essais. Le passage sur mon Samsung a facilité la vérification des écrans et le signalement de ce qui ne fonctionnait pas correctement.

Les solutions proposées ne réglaient pas toujours les problèmes dès le premier essai. Les sursauts du formulaire et le clignotement des notifications ont notamment persisté après de premières corrections et des tests réussis. En poursuivant mes essais, j’ai pu préciser les situations concernées et demander des ajustements. Les vérifications ont alors porté sur les gestes et le chargement à l’ouverture. Cela m’a montré qu’une compilation réussie ne suffit pas : il faut aussi vérifier le résultat sur le téléphone.

Si je recommençais, j’avancerais avec moins de fonctionnalités à la fois. Je terminerais et testerais chaque parcours avant d’ajouter la suite. Cette méthode permettrait de mieux suivre les changements, d’identifier plus facilement l’origine des bugs et de garder une application stable au fur et à mesure.
