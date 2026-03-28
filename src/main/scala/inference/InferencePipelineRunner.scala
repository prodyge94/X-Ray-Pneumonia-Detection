package com.xray.detection.inference

import org.apache.spark.sql.SparkSession

// orchestrateur stateless 
// aucun state/état durable
// expose run 

// Le rôle : 
// 1. Lire le dataset 
// 2. Lancer la transformation Spark 
// 3. Ecrire le résultat 


object InferencePipelineRunner {

    def run(config : InferenceConfig, spark : SparkSession) : Unit = {
        import spark.implicits._ 

        val featuresDataset = spark.read
            .parquet(config.featuresPath)
            .as[FeatureRow]

        val predictionDataset = featuresDataset.mapPartitions{ rows => 
            val predictor = new TensorflowPredictor(config.modelPath)

            new Iterator[PredictionRow] {
                private var closed = false

                private def closeIfNeeded(): Unit = {
                    if (!closed) {
                        closed = true 
                        predictor.close()
                    }
                }

                override def hasNext: Boolean = {
                    val hasMoreRows = rows.hasNext
                    if (!hasMoreRows){
                        closeIfNeeded()
                    }
                    hasMoreRows
                }

                override def next(): PredictionRow = {
                    val row = rows.next()
                    val scores = predictor.predict(
                        row.features,
                        row.featureHeight,
                        row.featureWidth
                    )

                    val (predictedScore, predictedLabelId) = scores.zipWithIndex.maxBy { case (score, index) => score }

                    PredictionRow(
                        split = row.split,
                        labelId = row.labelId,
                        predictedLabelId = predictedLabelId,
                        score = predictedScore
                    )
                }
            }
        }
        .cache()

        val total = predictionDataset.count()
        val correct = predictionDataset.filter(r => r.labelId == r.predictedLabelId).count()
        val accuracy = if (total == 0L) 0.0 else correct.toDouble / total.toDouble

        println(f"Inference done. Global accuracy: $accuracy%.4f ($correct/$total)")

        predictionDataset
        .write
        .mode("overwrite")
        .parquet(config.outputPath)

        println(s"Predictions saved to: ${config.outputPath}")

        predictionDataset.unpersist()
    }
  
}
