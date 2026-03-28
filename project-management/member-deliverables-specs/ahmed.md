# Livrables — Ahmed

## Rôle principal

Responsable de l'application Streamlit.

## Objectif principal

Construire une application de démonstration permettant de charger une image, lancer le flux prévu par le projet et afficher le résultat de manière claire.

Ahmed peut commencer immédiatement à partir de la classification actuelle à 2 classes, puis faire évoluer l'affichage lorsque le projet passera complètement à 3 classes.
Il peut aussi s'inspirer du squelette d'interface déjà utilisé dans le projet Spark Core du groupe : [`../../spark-core/project/MRI-Brain-Tumor-Classification`](../../spark-core/project/MRI-Brain-Tumor-Classification), afin de réutiliser une base de travail connue.
Le flux retenu pour la démo est le suivant : Streamlit dépose l'image dans `demo/input/`, le préprocessing Spark écrit `demo/features.parquet/`, puis l'inférence Spark écrit `demo/predictions.parquet/`, que l'application lit ensuite.

## Tâches principales

- initialiser l'application Streamlit
- ajouter l'upload d'image
- afficher la prédiction du modèle
- brancher l'interface sur la classification actuelle à 2 classes
- écrire l'image uploadée dans `demo/input/`
- lire le résultat produit dans `demo/predictions.parquet/`
- préparer l'affichage de la visualisation de localisation
- améliorer la lisibilité générale de l'interface
- tester le flux de démonstration sur plusieurs cas

## Livrables attendus

- une application Streamlit exécutable localement
- un flux fonctionnel : image chargée -> prédiction affichée avec la classification actuelle
- une intégration claire avec le flux `demo/input/` -> `demo/features.parquet/` -> `demo/predictions.parquet/`
- un emplacement prêt pour intégrer l'affichage de la heatmap
- une interface suffisamment claire pour une démonstration de projet

## Critères de validation

- l'application se lance et fonctionne localement
- l'utilisateur peut charger une image sans ambiguïté
- la prédiction est visible et compréhensible
- l'application lit correctement les résultats produits par le pipeline Spark de démonstration
- la structure de l'application permet l'intégration de la localisation et l'évolution future vers 3 classes

## Points d'attention

- garder une interface simple et propre
- ne pas implémenter une logique métier qui duplique inutilement le reste du projet
- rester branché sur le flux officiel Spark retenu pour la démo
- anticiper l'intégration avec la méthode de localisation
- réutiliser autant que possible le squelette d'interface déjà existant dans le projet Spark Core
