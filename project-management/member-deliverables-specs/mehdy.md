# Livrables — Mehdy

## Rôle principal

Responsable de l'exploration de l'occlusion sensitivity et de la piste segmentation/détection.

## Objectif principal

Explorer des pistes alternatives à Grad-CAM pour évaluer leur pertinence dans le cadre du projet.

Le travail attendu à ce stade est avant tout un POC Python dans un notebook, en s'appuyant sur les données actuelles du projet, notamment `output/features.parquet`.

## Tâches principales

- étudier l'occlusion sensitivity
- explorer la piste segmentation / détection de manière conceptuelle
- comparer ces pistes sur le plan conceptuel
- produire une synthèse courte et structurée
- donner une recommandation sur leur intérêt pour le projet
- s'appuyer sur les données déjà vectorisées du projet
- produire un mini prototype Python dans un notebook si une des pistes semble suffisamment prometteuse

## Livrables attendus

- une synthèse courte sur l'occlusion sensitivity et la piste segmentation/détection
- une comparaison claire : principe, intérêt, coût, difficulté, qualité de localisation attendue
- une recommandation argumentée sur la pertinence de ces pistes pour le projet
- si pertinent, un mini prototype Python dans un notebook basé sur `output/features.parquet`

## Critères de validation

- la synthèse aide réellement à décider si ces pistes valent la peine d'être poussées
- la recommandation est claire et exploitable
- le mini prototype, s'il existe, s'appuie sur les données vectorisées actuellement disponibles

## Points d'attention

- distinguer clairement ce qui est faisable rapidement et ce qui est trop ambitieux
- rester centré sur le besoin réel du projet
- éviter de transformer l'exploration en sous-projet trop large
