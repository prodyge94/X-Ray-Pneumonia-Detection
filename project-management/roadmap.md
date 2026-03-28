# Roadmap du projet

## Légende

- `[x]` Fait
- `[/]` En cours
- `[ ]` À faire
- `[-]` À clarifier / dépend d'une décision

## État global

### Base Scala / Spark / TensorFlow

- `[x]` Pipeline de préprocessing Spark Scala
  Le projet sait lire les images, les redimensionner et produire un dataset de features dans `output/features.parquet`.

- `[x]` Entraînement TensorFlow à partir des features
  Le notebook d'entraînement lit les features prétraitées, entraîne le modèle et exporte les artefacts nécessaires.

- `[x]` Export du modèle au format `SavedModel`
  Le modèle entraîné peut être réutilisé côté JVM pour l'inférence Scala.

- `[x]` Pipeline d'inférence Spark Scala
  Le projet sait charger le `SavedModel`, reconstruire les tenseurs d'entrée et produire `output/predictions.parquet`.

- `[x]` Outillage projet de base
  Le projet dispose maintenant d'un script `./xray`, d'un bootstrap Conda et d'une documentation technique minimale.

## Décision de cadrage

- `[x]` Le projet vise une classification à 3 classes
  Le cadrage retenu est : `NORMAL`, `PNEUMONIA_BACTERIA` et `PNEUMONIA_VIRUS`. Les indices `bacteria` et `virus` présents dans les noms de fichiers du dataset seront exploités pour construire ce nouveau mapping.

- `[x]` Le passage à 3 classes devient le chantier prioritaire
  Cette décision structure la suite du projet. Les pipelines de données, d'entraînement et d'inférence doivent être réalignés avant de pousser plus loin l'application Streamlit et l'explicabilité.

- `[x]` Le flux de démonstration Streamlit est fixé
  Streamlit dépose l'image dans `demo/input/`, le préprocessing Spark écrit `demo/features.parquet/`, puis l'inférence Spark écrit `demo/predictions.parquet/`, que l'application lit ensuite.

## Fonctionnalités à finaliser

### 1. Revoir le problème de classification

- `[x]` Confirmer la structure réelle des classes du dataset
  Le dossier `PNEUMONIA` contient des fichiers distinguant explicitement des cas `bacteria` et `virus`, ce qui permet de définir une classification à 3 classes.

- `[ ]` Définir le mapping final des labels
  Il faut fixer clairement la convention de labels utilisée dans tout le projet, par exemple `NORMAL = 0`, `PNEUMONIA_BACTERIA = 1`, `PNEUMONIA_VIRUS = 2`.

- `[ ]` Reconstruire un split de validation cohérent
  Le split de validation actuel n'est pas adapté à 3 classes. Il faut créer une validation contenant bien les trois classes, en particulier la classe virale.

- `[ ]` Adapter le pipeline de préprocessing à 3 classes
  Le préprocessing devra produire le nouveau label à partir des noms de fichiers ou d'une logique de mapping explicite.

- `[ ]` Adapter l'entraînement TensorFlow à 3 classes
  Il faudra réaligner les labels, la dernière couche du modèle, la fonction de perte, les métriques et la lecture des résultats.

- `[ ]` Adapter l'inférence Scala à 3 classes
  Le pipeline d'inférence devra lire une sortie multiclasses, produire le bon `predictedLabelId` et exposer proprement les scores utiles.

- `[ ]` Réévaluer les métriques et la validation
  Le changement du nombre de classes implique de revoir l'évaluation, les métriques par classe et la lecture des résultats.

### 2. Application Streamlit

- `[ ]` Créer une application Streamlit simple
  L'application devra proposer une interface légère permettant de charger une image et de lancer une prédiction.

- `[ ]` Gérer l'upload d'image utilisateur
  L'utilisateur doit pouvoir fournir une radiographie locale depuis l'interface.

- `[ ]` Afficher la prédiction du modèle
  L'application devra restituer la classe prédite et, si possible, le score associé.

### 3. Explainability / localisation

- `[ ]` Choisir une méthode d'explicabilité
  Une méthode de type Grad-CAM semble être une bonne candidate pour visualiser la zone qui influence la prédiction.

- `[ ]` Produire une heatmap interprétable
  Il faudra générer une visualisation exploitable et vérifier qu'elle est cohérente sur plusieurs images.

- `[ ]` Afficher la localisation dans Streamlit
  Si l'image est classée comme non normale, l'application devra montrer la zone d'intérêt ou une superposition visuelle compréhensible.

- `[-]` Définir le comportement exact pour les classes non normales
  Il faut préciser si la localisation doit être affichée pour toute classe pathologique, ou seulement pour certains cas.

### Pistes d'exploration pour l'explicabilité

- `[-]` Grad-CAM
  Méthode de référence simple pour visualiser quelles régions de l'image ont le plus contribué à la prédiction d'une classe. Le résultat attendu est une heatmap grossière mais souvent lisible, adaptée à une démonstration de projet.

- `[-]` Grad-CAM++
  Variante plus fine de Grad-CAM, parfois plus robuste lorsque plusieurs régions contribuent à la prédiction. Le potentiel est d'obtenir une localisation visuelle un peu plus précise, au prix d'une intégration légèrement plus complexe.

- `[-]` Score-CAM
  Méthode de visualisation basée sur l'importance des activations, souvent intéressante visuellement. Elle peut produire des cartes plus propres dans certains cas, mais elle est généralement plus coûteuse à calculer.

- `[-]` Occlusion sensitivity
  Approche consistant à masquer des zones de l'image pour observer l'impact sur la prédiction. Elle est facile à expliquer et utile pour valider qualitativement le comportement du modèle, mais elle est plus lente et moins naturelle à intégrer en temps réel.

- `[-]` Segmentation ou détection supervisée
  Cette piste viserait une localisation beaucoup plus forte, mais elle suppose un changement de problème et potentiellement des annotations dédiées. Elle semble trop ambitieuse pour la suite immédiate du projet, mais reste une piste conceptuelle intéressante.

## Décisions techniques à prendre

- `[-]` Choisir la stratégie finale d'explicabilité
  Plusieurs approches sont possibles. Il faut en sélectionner une qui soit faisable dans le temps du projet et démontrable.

## Livrables ciblés

- `[x]` Préprocessing Spark Scala
- `[x]` Entraînement TensorFlow
- `[x]` Inférence Spark Scala
- `[ ]` Support stable de la classification à 3 classes
- `[ ]` Application Streamlit de démonstration
- `[ ]` Visualisation explicative de la zone pathologique
- `[ ]` Documentation finale du projet
