package com.xray.detection.inference

import org.tensorflow.SavedModelBundle
import org.tensorflow.ndarray.NdArrays 
import org.tensorflow.ndarray.Shape 
import org.tensorflow.types.TFloat32 


//  ce fichier représente le composant qui sait parler 
// au modèle tensorflow depuis scala/jvm 

// Les rôles du fichie : 
// 1. Charger le modèle Tensorflow exporté 
// 2. Prendre une ligne de features et la transforme an tenseur tensorflow 
// 3. retourner une prédiction  

// InferencePipelineRunner ne doit pas connaître les détail Tensorflow 
// Ces détails sont délégués à TensorflowPredictor

final class TensorflowPredictor(modelPath: String) extends AutoCloseable {

    // 1. Charger le modèle exporté une seule fois par partition 
    // car le prédicteur est instancié dans mapPartitions
    private val modelBundle = SavedModelBundle.load( modelPath, "serve")
    private val inferenceFunction = modelBundle.function("serve")


    def predict(features: Seq[Float], height: Int, width: Int) : Array[Float] = {

        // 2. Vérifier que la taille des features est cohérente 
        val expectedSize = height * width 
        require(requirement = features.length == expectedSize, message = s"Expected $expectedSize features, got ${features.length}")

        // 3. construire un tenseur [1, height, width, 1]
        val inputArray = NdArrays.ofFloats(Shape.of(1L, height.toLong, width.toLong, 1L))

        features.zipWithIndex.foreach{ case (pixelValue, pixelIndex) => 
            val y = pixelIndex / width
            val x = pixelIndex % width
            val batchIndex = 0L 
            val channelIndex = 0L
            inputArray.setFloat(pixelValue, batchIndex, y.toLong, x.toLong, channelIndex)
        }

        val inputTensor = TFloat32.tensorOf(inputArray)

        // 4. appeler le endpoint du modèle 
        try {
            val outputTensor = inferenceFunction.call(inputTensor)

            try {
                val outputScoreTensor = outputTensor.asInstanceOf[TFloat32]
                Array(
                    outputScoreTensor.getFloat(0, 0),
                    outputScoreTensor.getFloat(0, 1),
                    outputScoreTensor.getFloat(0, 2),
                )

            } finally {
                outputTensor.close()
            }

        } finally {
            inputTensor.close()
        }
    }


    override def close(): Unit = {
        modelBundle.close()
    }

  
}

object TensorflowPredictor {}