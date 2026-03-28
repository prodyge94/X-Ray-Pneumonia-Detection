# Livrables — Dan

## Rôle principal

Lead technique du projet.

## Objectif principal

Faire évoluer le projet vers une classification à 3 classes et garantir la cohérence de l'ensemble du pipeline :
- préprocessing Spark Scala
- entraînement TensorFlow
- inférence Spark Scala

## Tâches principales

- définir le mapping final des 3 classes
- reconstruire un split de validation cohérent
- adapter le préprocessing à 3 classes
- adapter le notebook d'entraînement à 3 classes
- adapter l'inférence Scala à 3 classes
- vérifier la cohérence des sorties et des métriques
- assurer l'intégration finale des briques du projet

## Livrables attendus

- un mapping de labels clairement défini et utilisé partout
- un pipeline de données cohérent à 3 classes
- un entraînement compatible avec 3 classes
- une inférence Spark Scala compatible avec 3 classes
- une version intégrée du projet prête pour la démonstration

## Critères de validation

- les 3 classes sont clairement définies et traçables dans le code
- la validation contient bien les classes attendues
- les sorties du modèle et les prédictions sont cohérentes avec le nouveau cadrage
- le reste du groupe peut se brancher sur une base technique stable

## Points d'attention

- éviter de casser l'architecture Spark imposée par le projet
- garder une cohérence entre les conventions Python et Scala
- documenter les décisions structurantes au fil de l'avancement
