# X-Ray Pneumonia Detection

## Présentation du projet

Ce projet explore la détection de pneumonie à partir de radiographies thoraciques.

L'application est organisée autour de trois grandes étapes :

1. un **préprocessing distribué en Spark Scala**
2. un **entraînement du modèle en TensorFlow**
3. une **inférence distribuée en Spark Scala** à partir du modèle exporté

L'idée générale est la suivante :

- les images brutes sont lues et transformées en vecteurs de features normalisés
- ces features sont utilisées pour entraîner un CNN en Python / TensorFlow
- le modèle exporté est ensuite réutilisé côté Scala pour produire des prédictions distribuées

## Vue d'ensemble du pipeline

Le pipeline global du projet peut se résumer ainsi :

```text
images de radios thoraciques
    -> preprocess Spark Scala
    -> output/features.parquet
    -> entraînement TensorFlow
    -> export du modèle
    -> inférence Spark Scala
    -> output/predictions.parquet
```

### Préprocessing

Le préprocessing :

- lit les images depuis `data/chest_xray/`
- redimensionne les images
- extrait des features de pixels normalisés
- écrit le résultat dans `output/features.parquet`

### Entraînement

L'entraînement est réalisé dans le notebook :

- `ml/train_tf.ipynb`

Ce notebook :

- charge `output/features.parquet`
- entraîne un modèle CNN TensorFlow
- sauvegarde des modèles `.keras`
- exporte un `SavedModel` TensorFlow utilisable côté JVM / Scala

### Inférence

L'inférence :

- lit `output/features.parquet`
- charge le `SavedModel`
- exécute les prédictions dans Spark Scala
- écrit le résultat dans `output/predictions.parquet`

## Structure du projet

```text
.
├── conf/
│   └── preprocessing.conf
├── config/
│   └── vscode/
│       └── settings.json
├── data/
│   └── chest_xray/
├── docs/
│   ├── InferencePipelineRunner.md
│   ├── TensorflowPredictor.md
│   └── keras-vs-savedmodel.md
├── bootstrap_conda.sh
├── ml/
│   ├── artifacts/
│   │   ├── logs/
│   │   ├── metrics/
│   │   └── models/
│   ├── environment.yml
│   ├── requirements.txt
│   ├── train_tf.ipynb
│   └── tmp_inspect_features.ipynb
├── output/
│   ├── features.parquet/
│   └── predictions.parquet/
├── scripts/
│   ├── conda_hooks/
│   │   ├── activate-java-pyspark.sh
│   │   └── deactivate-java-pyspark.sh
│   └── install_conda_hooks.sh
├── src/main/scala/
│   ├── Main.scala
│   ├── inference/
│   │   ├── InferenceConfig.scala
│   │   ├── InferenceMain.scala
│   │   ├── InferencePipelineRunner.scala
│   │   ├── InferenceSchemas.scala
│   │   └── TensorflowPredictor.scala
│   └── preprocess/
│       ├── ImagePreprocessor.scala
│       ├── PreprocessingConfig.scala
│       ├── PreprocessingMain.scala
│       └── PreprocessingPipelineRunner.scala
├── README.md
├── README_WIP.md
└── xray
```

## Prérequis

Pour exécuter le projet localement, il faut disposer de :

- Java 11
- `sbt`
- Python 3
- Conda
- le dataset placé dans `data/chest_xray/`

Environnement recommandé :

- WSL2 / Linux

Le bootstrap et les scripts du projet ont été pensés et testés pour un environnement WSL/Linux.
Le fonctionnement sur d'autres environnements n'est pas garanti.

Outils utiles selon l'étape :

- Jupyter Notebook ou Jupyter Lab

## Installation

### 1. Placer le dataset

Le projet attend le dataset dans :

```text
data/chest_xray/
```

avec une structure du type :

```text
data/chest_xray/
  train/
    NORMAL/
    PNEUMONIA/
  test/
    NORMAL/
    PNEUMONIA/
  val/
    NORMAL/
    PNEUMONIA/
```

### 2. Vérifier l'environnement Scala / Java

```bash
java -version
javac -version
sbt --version
```

### 3. Créer l'environnement Conda

Le projet fournit un bootstrap dédié :

```bash
./bootstrap_conda.sh
```

Si l'environnement existe déjà et que tu veux le mettre à jour :

```bash
./bootstrap_conda.sh --update
```

Ce script :

- lit `ml/environment.yml`
- crée ou met à jour un environnement Conda
- installe un kernel Jupyter
- installe des hooks Conda pour `JAVA_HOME`, `PYSPARK_PYTHON` et `PYSPARK_DRIVER_PYTHON`

Options utiles :

- `--name <env_name>` pour choisir un autre nom d'environnement
- `--update` pour autoriser la mise à jour d'un environnement existant
- `--with-gpu` pour installer les extras TensorFlow CUDA sur Linux/WSL

### 4. Activer l'environnement

```bash
conda activate xray-ml
```

## Commande du projet

Le script racine `./xray` sert de point d'entrée pratique pour le projet.

Commandes principales :

```bash
./xray compile
./xray preprocess
./xray inference
```

Cela évite de retaper les commandes `sbt --batch "runMain ..."` à la main.

## Utilisation avec VS Code

Une configuration VS Code de base est proposée dans :

- [`config/vscode/`](config/vscode/)

Pour l'appliquer localement :

```bash
cp -r config/vscode .vscode
```

## Démarrage rapide

### 1. Préparer l'environnement

```bash
./bootstrap_conda.sh
conda activate xray-ml
```

### 2. Compiler le projet

```bash
./xray compile
```

### 3. Lancer le préprocessing

```bash
./xray preprocess
```

Cette étape produit :

```text
output/features.parquet
```

### 4. Entraîner le modèle

Ouvrir puis exécuter :

```text
ml/train_tf.ipynb
```

Le notebook :

- lit `output/features.parquet`
- entraîne le modèle
- sauvegarde les artefacts TensorFlow
- exporte le modèle au format `SavedModel`

### 5. Lancer l'inférence

```bash
./xray inference
```

Cette étape produit :

```text
output/predictions.parquet
```

## Préprocessing

Le code de préprocessing est regroupé dans :

- `src/main/scala/preprocess/`

Le service de preprocess :

- charge sa configuration depuis `conf/preprocessing.conf`
- lit les images du dataset
- applique le resize
- extrait les features
- écrit le dataset final de features

Sortie principale :

- `output/features.parquet`

## Entraînement

L'entraînement est actuellement géré côté Python / TensorFlow.

Notebook principal :

- `ml/train_tf.ipynb`

Artefacts produits :

- modèles `.keras`
- métriques d'entraînement
- logs TensorBoard
- export `SavedModel`

### `.keras` vs `SavedModel`

Dans ce projet :

- `.keras` est pratique pour le travail dans l'écosystème Keras / Python
- `SavedModel` est le format utilisé pour l'inférence côté Scala / JVM

Une note dédiée est disponible ici :

- [`docs/keras-vs-savedmodel.md`](docs/keras-vs-savedmodel.md)

## Inférence

Le code d'inférence est regroupé dans :

- `src/main/scala/inference/`

Le service d'inférence :

- lit `output/features.parquet`
- charge le `SavedModel`
- reconstruit les tenseurs d'entrée à partir des vecteurs de features
- exécute l'inférence en Spark Scala
- écrit `output/predictions.parquet`

Sortie principale :

- `output/predictions.parquet`

Chaque ligne de prédiction contient notamment :

- `split`
- `labelId`
- `predictedLabelId`
- `score`

## Sorties principales

### Features

```text
output/features.parquet/
```

Colonnes principales :

- `split`
- `labelId`
- `featureWidth`
- `featureHeight`
- `features`

### Prédictions

```text
output/predictions.parquet/
```

Colonnes principales :

- `split`
- `labelId`
- `predictedLabelId`
- `score`

### Artefacts de modèles

```text
ml/artifacts/models/
```

On y trouve notamment :

- les modèles `.keras`
- le `SavedModel` exporté

## Documentation complémentaire

Des notes plus détaillées sont disponibles dans le dossier [`docs/`](docs/) :

- [`docs/keras-vs-savedmodel.md`](docs/keras-vs-savedmodel.md)
- [`docs/TensorflowPredictor.md`](docs/TensorflowPredictor.md)
- [`docs/InferencePipelineRunner.md`](docs/InferencePipelineRunner.md)

## Notes

- Le préprocessing lit toujours `conf/preprocessing.conf`
- Le bootstrap Conda configure l'environnement Python et installe les hooks utiles pour Java / PySpark
- Le script `./xray` est l'interface recommandée pour les commandes principales du projet
