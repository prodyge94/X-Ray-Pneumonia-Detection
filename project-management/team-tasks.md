# Répartition et suivi des tâches

## Légende

- `[x]` Fait
- `[/]` En cours
- `[ ]` À faire
- `[-]` Bloqué / en attente

## Répartition proposée

### Pôle 1 — Architecture et intégration

Responsables :
- Dan

Objectif :
- coordonner les choix techniques structurants
- cadrer les changements structurants
- intégrer les grosses briques ensemble

### Pôle 2 — Développement applicatif et démonstration

Responsables :
- Ahmed

Objectif :
- construire l'application Streamlit
- préparer un flux de démonstration propre
- tester l'expérience utilisateur

### Pôle 3 — Explicabilité et localisation

Responsables :
- Mohammad

Objectif :
- produire un POC de la méthode principale de localisation
- valider visuellement son intérêt sur le projet
- cadrer les choix techniques liés à l'explicabilité

### Pôle 4 — Exploration des méthodes de localisation

Responsables :
- Robin
- Mehdy

Objectif :
- explorer plusieurs pistes de localisation en parallèle
- produire une synthèse exploitable pour le projet
- aider à choisir ou confirmer la méthode principale
- apporter un support à l'implémentation des méthodes de localisation explorées

## Tâches par chantier

Documents détaillés par membre :

- [`member-deliverables-specs/dan.md`](member-deliverables-specs/dan.md)
- [`member-deliverables-specs/mohammad.md`](member-deliverables-specs/mohammad.md)
- [`member-deliverables-specs/ahmed.md`](member-deliverables-specs/ahmed.md)
- [`member-deliverables-specs/robin.md`](member-deliverables-specs/robin.md)
- [`member-deliverables-specs/mehdy.md`](member-deliverables-specs/mehdy.md)

### 1. Dan — Passage à 3 classes et intégration

Responsable :
- Dan

Ordre des tâches :
- `[x]` Vérifier la structure exacte du dataset
- `[x]` Décider officiellement le passage à 3 classes
- `[x]` Confirmer le mapping final des classes
- `[x]` Reconstruire un split de validation cohérent
- `[x]` Adapter le préprocessing
- `[x]` Adapter l'entraînement TensorFlow
- `[x]` Adapter l'inférence Scala
- `[ ]` Revoir les sorties et les métriques

Livrable attendu :
- un pipeline complet cohérent en 3 classes, du préprocessing jusqu'à l'inférence
- un mapping de labels clairement défini et utilisé partout
- un split de validation équilibré et exploitable pour l'entraînement et l'évaluation
- un préprocessing 3 classes fonctionnel
- une inférence Spark Scala 3 classes fonctionnelle

### 2. Mohammad — Implémentation de la localisation principale

Responsable :
- Mohammad

Ordre des tâches :
- `[ ]` Implémenter une première version de Grad-CAM
- `[ ]` Produire un prototype dans un notebook
- `[ ]` Vérifier visuellement quelques cas
- `[ ]` Définir la logique d'affichage pour les classes non normales

Livrable attendu :
- un POC notebook montrant une première implémentation exploitable de Grad-CAM
- plusieurs visualisations exploitables sur des données du projet
- une recommandation claire sur la pertinence de la méthode pour la suite du projet

### 3. Ahmed — Application Streamlit

Responsable :
- Ahmed

Ordre des tâches :
- `[ ]` Initialiser l'application Streamlit
- `[ ]` Ajouter l'upload d'image
- `[ ]` Ajouter l'affichage de la prédiction
- `[ ]` Ajouter l'affichage de la heatmap / localisation
- `[ ]` Améliorer l'interface et la lisibilité
- `[ ]` Tester plusieurs scénarios utilisateur

Livrable attendu :
- une application Streamlit exécutable localement
- un flux complet : upload image -> prédiction -> visualisation

### 4. Robin — Exploration Grad-CAM++ / Score-CAM

Responsable :
- Robin

Ordre des tâches :
- `[ ]` Étudier Grad-CAM++
- `[ ]` Étudier Score-CAM
- `[ ]` Comparer les deux méthodes sur le plan conceptuel
- `[ ]` Produire une courte synthèse comparative
- `[ ]` Donner une recommandation sur leur intérêt pour le projet
- `[ ]` Produire un mini prototype Python dans un notebook si l'une de ces méthodes semble suffisamment pertinente

Livrable attendu :
- une synthèse courte et claire sur Grad-CAM++ et Score-CAM
- une recommandation argumentée sur leur intérêt pour le projet
- un mini prototype Python dans un notebook, si une piste semble suffisamment prometteuse

### 5. Mehdy — Exploration occlusion sensitivity / segmentation-détection

Responsable :
- Mehdy

Ordre des tâches :
- `[ ]` Étudier l'occlusion sensitivity
- `[ ]` Explorer la piste segmentation / détection de manière conceptuelle
- `[ ]` Comparer ces pistes sur le plan conceptuel
- `[ ]` Produire une courte synthèse comparative
- `[ ]` Donner une recommandation sur leur intérêt pour le projet
- `[ ]` Produire un mini prototype Python dans un notebook si une de ces pistes semble suffisamment pertinente

Livrable attendu :
- une synthèse courte et claire sur l'occlusion sensitivity et la piste segmentation/détection
- une recommandation argumentée sur leur pertinence pour le projet
- un mini prototype Python dans un notebook, si une piste semble suffisamment prometteuse

## Tâches déjà réalisées

- `[x]` Structuration du projet Scala en packages `preprocess` et `inference`
- `[x]` Pipeline de préprocessing Spark Scala
- `[x]` Notebook TensorFlow d'entraînement
- `[x]` Export du modèle en `SavedModel`
- `[x]` Pipeline d'inférence Spark Scala
- `[x]` Script `./xray`
- `[x]` Bootstrap Conda et hooks d'environnement
- `[x]` Passage du pipeline à 3 classes
- `[x]` Split de validation équilibré mis en place
- `[x]` Préprocessing 3 classes fonctionnel
- `[x]` Entraînement TensorFlow 3 classes
- `[x]` Export du modèle 3 classes en `SavedModel`
- `[x]` Inférence Spark Scala 3 classes

## Suivi rapide

### Décisions prises

- `[x]` Répartition principale des chantiers entre Dan, Mohammad, Ahmed, Robin et Mehdy
- `[x]` Passage du projet à 3 classes
- `[x]` Démarrage de l'explicabilité avec Grad-CAM comme piste principale
- `[x]` Flux de démonstration Streamlit fixé : `demo/input/` -> `demo/features.parquet/` -> `demo/predictions.parquet/`
- `[x]` Mapping final retenu : `NORMAL = 0`, `PNEUMONIA_BACTERIA = 1`, `PNEUMONIA_VIRUS = 2`
- `[x]` Le split `val` est conservé puis complété depuis `train` jusqu'à 100 exemples par classe

### Prochaines actions

- `[ ]` Revoir les sorties et les métriques détaillées du pipeline 3 classes
- `[ ]` Lancer les premières explorations sur les méthodes de localisation
- `[ ]` Démarrer l'implémentation Streamlit
