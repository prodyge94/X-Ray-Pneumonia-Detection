# `.keras` vs `SavedModel`

## Idée générale

Dans ce projet, on manipule deux formats de sauvegarde du modele TensorFlow :

- `.keras`
- `SavedModel`

Ils ne servent pas exactement au meme usage.

## Le format `.keras`

Le fichier `.keras` est le format pratique de Keras pour sauvegarder un modele et le recharger facilement en Python.

Exemple d'usage :

```python
model = tf.keras.models.load_model("ml/artifacts/models/baseline_best.keras")
```

Ce format est tres adapte pour :

- reprendre le travail dans un notebook Python
- relancer une evaluation
- continuer un entrainement
- rester dans l'ecosysteme Keras

On peut le voir comme le format de travail naturel du modele dans Python.

## Le format `SavedModel`

`SavedModel` est le format standard d'export de TensorFlow pour l'inference.

Contrairement a `.keras`, ce n'est pas un seul fichier. C'est un dossier contenant plusieurs elements, en general :

- `saved_model.pb`
- `variables/`
- `assets/`

Exemple :

```text
ml/artifacts/models/saved_model/
  saved_model.pb
  variables/
  assets/
```

Ce format est plus adapte a :

- TensorFlow Serving
- inference hors notebook
- integration avec la JVM
- utilisation dans Spark Scala

On peut le voir comme une version exportee du modele, faite pour etre appelee par un moteur d'inference TensorFlow.

## A quoi servent les fichiers d'un `SavedModel` ?

### `saved_model.pb`

C'est le coeur du modele exporte.

Il contient notamment :

- la description du graphe exporte
- les signatures d'appel
- les informations sur les entrees et sorties exposees

Dans notre cas, c'est ce qui permet de savoir qu'on a par exemple :

- une entree de forme `(None, 128, 128, 1)`
- une sortie de forme `(None, 1)`

### `variables/`

Ce dossier contient les poids du modele.

Autrement dit :

- les valeurs apprises pendant l'entrainement
- les parametres des couches

Sans ce dossier, le modele exporte n'aurait pas ses vraies valeurs apprises.

### `assets/`

Ce dossier peut contenir des ressources additionnelles necessaires au modele.

Selon le modele, il peut etre vide ou peu important. Mais TensorFlow le cree dans la structure standard du `SavedModel`.

## Difference conceptuelle

### `.keras`

Le `.keras` sert surtout a dire :

> voici mon modele Keras, je veux le retrouver facilement dans Python

### `SavedModel`

Le `SavedModel` sert surtout a dire :

> voici mon modele exporte pour l'inference TensorFlow

## Pourquoi on a besoin des deux dans ce projet

Dans notre pipeline, ils ont deux roles differents :

1. le notebook Python entraine le modele et sauvegarde un `.keras`
2. on exporte ensuite ce modele en `SavedModel`
3. Spark Scala charge le `SavedModel` pour faire l'inference distribuee

Donc :

- `.keras` est pratique pour l'entrainement et le travail dans Keras
- `SavedModel` est pratique pour l'inference cote Scala/JVM

## Pourquoi Spark Scala ne charge pas directement le `.keras` ?

Parce que notre code Scala n'utilise pas Keras Python.

Il passe par la JVM et par l'API TensorFlow Java. Cette API travaille naturellement avec un `SavedModel`.

Donc le `SavedModel` sert de pont entre :

- le monde Python/Keras
- le monde Scala/Spark sur la JVM

## Resume

- `.keras` : format pratique pour sauvegarder et recharger un modele Keras en Python
- `SavedModel` : format d'export TensorFlow pour l'inference
- `SavedModel` est un dossier, pas un fichier unique
- dans ce projet, on entraine en Python puis on exporte en `SavedModel` pour l'inference Spark Scala


# Mes notes en plus 
Dans un ```SavedModel```, ```serve``` est le nom d'une **fonction exportée pour l'inférence**. C'est la signature par défaut que TensorFlow utilise pour exposer le modèle lors de l'inférence.

Il y a également ce qu'on appelle un ```endpoint```. Tensorflow exporte le modèle comme un artefact avec une ou plusieurs **portes d'entrée appelables (les endpoints)**. 

Donc, le SavedModel n'est pas juste des poids. Il expose également des **fonctions qu'on peut appeler**.
Chacune de ces fonctions a : 
- un nom (comme "serve")
- des entrées 
- des sorties 


Souvent le endpoint est ```serve``` ou ```serving_default```.
```serve``` est souvent le nom de l’endpoint exporté par Keras 3 avec model.export(...)

```serving_default``` est un nom très courant dans l’écosystème SavedModel, notamment visible avec saved_model_cli

### Pourquoi on en a besoin dans ```TensorflowPredictor.scala```
Parce que le code Scala devra : 
- charger le SavedModel
- récupérer la fonction correspondant à l'endpoint (comme "serve")
- lui envoyer un tenseur d'entrée 
- lire le tenseur de sortie

Donc ```TensorflowPredictor.scala``` doit connaître : 
- quel endpoint appeler (ex: "serve")
- quel nom d'entrée utiliser 
- comment lire la sortie ( quel format, quel nom de sortie)

Comment on trouve/récupère ces informations ? 

```
from pathlib import Path
import shutil
import tensorflow as tf

PROJECT_ROOT = Path("/home/dan/projects/ESGI/4A/T2/scala/X-Ray-Pneumonia-Detection")
keras_model_path = PROJECT_ROOT / "ml" / "artifacts" / "models" / "baseline-20260328-011829_best.keras"
saved_model_dir = PROJECT_ROOT / "ml" / "artifacts" / "models" / "saved_model"

model = tf.keras.models.load_model(keras_model_path)

print("Input shape:", model.input_shape)
print("Output shape:", model.output_shape)

if saved_model_dir.exists():
    shutil.rmtree(saved_model_dir)

model.export(saved_model_dir)
print("SavedModel exported to:", saved_model_dir)

```
Ca donne un output comme :
```
Input shape: (None, 128, 128, 1)
Output shape: (None, 1)
* Endpoint 'serve'
  args_0 (POSITIONAL_ONLY): TensorSpec(shape=(None, 128, 128, 1), dtype=tf.float32, name='input_layer')
Output Type:
  TensorSpec(shape=(None, 1), dtype=tf.float32, name=None)
Captures:
  138261551498448: TensorSpec(shape=(), dtype=tf.resource, name=None)
  138261551500176: TensorSpec(shape=(), dtype=tf.resource, name=None)
  138261551499024: TensorSpec(shape=(), dtype=tf.resource, name=None)
  138261551499600: TensorSpec(shape=(), dtype=tf.resource, name=None)
  138261551502096: TensorSpec(shape=(), dtype=tf.resource, name=None)
  138261551502864: TensorSpec(shape=(), dtype=tf.resource, name=None)
  138261551503056: TensorSpec(shape=(), dtype=tf.resource, name=None)
  138261551503248: TensorSpec(shape=(), dtype=tf.resource, name=None)
  138261551504400: TensorSpec(shape=(), dtype=tf.resource, name=None)
  138261551501520: TensorSpec(shape=(), dtype=tf.resource, name=None)
SavedModel exported to: */ml/artifacts/models/saved_model
```

Sur la base de ça, on sait que ```TensorflowPredictor.scala``` devra :
1. charger le ```SavedModel```
2. récupérer la fonction d'inférence exportée (endpoint "serve")
3. construire un tenseur d'entrée de forme (None, 128, 128, 1) et de type float32
4. appeler la fonction "serve" avec ce tenseur d'entrée et avec le nom d'entrée "input_layer"
5. récupérer une sortie de forme [1, 1] et de type float32
6. lire output(0, 0) comme score de probabilité de pneumonie
7. appliquer le seuil de 0.5 pour faire la classification binaire