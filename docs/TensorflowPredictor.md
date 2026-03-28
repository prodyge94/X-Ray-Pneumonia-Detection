
``TensorFlowPreictor.scala`` est un comme un adaptateur entre : 
- les ``features`` Scala 
- el modèle tensorflow exporté en ``SavedModel``


Le fichier a responsabilités. 

### 1.Charger le modèle exporté 

Le prédicteur doit garder en mémoire : 
- le saved model : ``SavedModel``
- la fonction d'inférence qu'on va appeler (endpoint "serve")

Donc, la classe aura un état interne. C'est pour ça qu'on a choise une ``class`` et pas une ``object`` en Scala.

Ca donne : 
```scala 
final class TensorflowPredictor(modelPath: String) extends AutoCloseable
```

et à l'intérieur on : 
- charge le bundle TensorFlow 
- récupère la fonction exportée 

### 2. Transformer ``features`` en tenseur Tensorflow 

Le fichier parquet contient des ``features`` Scala.
- ``features: Seq[Float]``
- ``featureHeight`` 
- ``featureWidth``

Or le modèle attent : 
- un batch 
- de forme ``[batchSize, featureHeight, featureWidth, channels]``

Dans notre cas : 
- batch = 1
- height = 128
- width = 128
- channels = 1 


### 3. Appeler la fonction d'inférence (le endpoint "serve" ou "serving_default")

Une fois que le tenseur d'entrée est prêt, il faut appeler la fonction exportée du modèle. 

C'est là qu'interviennent : 
- le endpoint ``serve`` 
- le nom d'entrée ``input_layer``

### 4. Lire la sortie

Le modèle renvoie : 
- une sortie de forme (None, 1)

Donc, pour une prédiction avec batch = 1, on s'attent à :
- un tenseur de sortie de forme (batch, 1) : batch correspond à notre nombre d'exemples (ici 1) et 1 correspond à la prédiction finale (score de classification binaire)

Il faudra donc lire : 
lva valeur en position (0, 0) du tenseur de sortie pour obtenir la prédiction finale.

Cette valeur sera normalement: 
- un score entre 0 et 1
- car notre dernier layer est une activation sigmoid pour la classification binaire


# Les imports à connaître 

Dans ``TensorflowPredictor.scala``, on doit importer des classes de TensorFlow Java :

- ``org.tensorflow.SavedModelBundle`` : pour charger le modèle exporté
- ``org.tensorflow.Tensor`` : pour créer des tenseurs d'entrée et lire les tenseurs de sortie
- ``org.tensorflow.ConcreteFunction`` : pour appeler la fonction d'inférence exportée (le endpoint "serve")
- ``org.tensorflow.ndarray.Shape`` : pour définir la forme des tenseurs d'entrée
- ``org.tensorflow.ndarray.NdArrays`` : pour créer des tableaux de données à partir de nos features Scala
- ``org.tensorflow.types.TFloat32`` : pour travailler avec des tenseurs de type float32, qui est le type attendu par notre modèle

# SavedModelBundle.load et les tags

``SavedModelBundle.load(modelPath, "serve")
``
Le 2ème paramètre de .load s'appelle ``tags`` et correspond au tag set du ``SavedModel``. Un ``SavedModel`` peut avoir plusieurs graphes ou variantes destinées à des usages différents. Les tags indiquent : "je veux charger la version du modèle qui correspond à tel usage". 

Autrement dit, les tags permettent d'identifier **quel ensemble exporté du modèle** on veut ouvrir. Pour l'inférence, on utilise très souvent ``serve``. 

<span style="color:yellow">Mais, il ne faut pas confondre le tag avec le endpoint.</span> Ca sert à charger le bon ensemble de graphes du modèle, pas à appeler la bonne fonction d'inférence.

**Pourquoi il y a un système de tags en tensorflow ?**

Parce qu'un même modèle ``SavedModel`` peut contenir plusieurs usages : 
- entraînement
- évaluation 
- serving (inférence)
- autres variantes 

Les tags permettent de choisir le bon contexte de chargement. 

La notion de graphes explosés par le modèle:

Un graphe permet de représenter le calcul du modèle comme :
- des entrées 
- des opérations
- des sorties

Cette chaîne de calcul peut être vue comme un graphe de noeuds (opérations / tensors) et de liens (comment les données circulent ente les noeuds).
<span style="color:yellow;font-weight:bold">BIEN A SAVOIR : Une fonction exposée par le modèle est une façon officele d'appelle un graphe spécifique avec des entrées et sorties en format attendu précis</span>

## Notes sur les ressources et la nécessité de fermes les ressources 

En Scala, on ne gère pas la mémoire. 

- la JVM alloue des objets 
- le garbage collector les nettoie plus tard 

Cependant, lorsqu'on utilise Tensorflow JVM, Tensorflow JVM manipule des ``resources natives``. 

#### Qu'est-ce qu'une resource native ?

Ce sont des ressources qui vivent en **dehors de la mémoire ordinaire de la JVM**, comme par exemple : 
- mémoire allouée par du code natif (C/C++)
- buffers internes TensorFlow 
- handles vers des objets de runtime Tensorflow 

Donc, même si on écris du Scala, certains choses utilisées par Tensorflow ne sont pas de simples objets Scala "normaux" gérés par le garbage collector de la JVM. 