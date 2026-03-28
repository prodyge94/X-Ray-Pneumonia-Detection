# Livrables — Mohammad

## Rôle principal

Responsable du premier POC de localisation, avec Grad-CAM comme point de départ.

## Objectif principal

Implémenter une première méthode d'explicabilité utilisable dans le projet, avec Grad-CAM comme piste principale.

Le travail attendu à ce stade est avant tout un POC Python dans un notebook, en s'appuyant sur les données actuelles du projet, notamment `output/features.parquet`.
Mohammad peut commencer immédiatement avec la version actuelle du projet, même si la classification est encore en 2 classes à ce stade. L'objectif immédiat est d'évaluer visuellement la méthode, pas de l'intégrer tout de suite au pipeline final.
Mohammad peut également regarder le projet Spark Core du groupe : [`../../spark-core/project/MRI-Brain-Tumor-Classification`](../../spark-core/project/MRI-Brain-Tumor-Classification), pour s'inspirer de l'organisation déjà utilisée autour du modèle et des notebooks.

## Tâches principales

- implémenter une première version de Grad-CAM
- produire un prototype dans un notebook
- s'appuyer sur les données déjà vectorisées du projet
- tester la méthode sur plusieurs images
- vérifier que la visualisation est lisible et exploitable
- préciser la logique d'affichage pour les classes non normales

## Livrables attendus

- un notebook contenant une première implémentation fonctionnelle de Grad-CAM
- un POC basé sur les données actuelles du projet, en particulier `output/features.parquet`
- plusieurs exemples de visualisations produites sur des images du projet
- une recommandation claire sur la manière d'afficher la localisation dans la démo

## Critères de validation

- la méthode produit une heatmap sur des images du projet
- le POC repose bien sur les données vectorisées actuellement disponibles
- la heatmap est visuellement exploitable
- l'approche reste cohérente avec le modèle réellement utilisé par le projet

## Points d'attention

- ne pas contourner l'architecture officielle du projet pour l'inférence
- se concentrer d'abord sur un POC notebook simple et convaincant
- documenter les limites de la méthode choisie
- s'inspirer du projet Spark Core si cela permet d'aller plus vite sans dupliquer inutilement du travail
