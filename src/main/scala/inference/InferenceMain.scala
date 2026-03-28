package com.xray.detection.inference

import org.apache.spark.sql.SparkSession

// inference pipeline orchestrator 
// expose run method

object InferenceMain {

    def run(args : Array[String]) : Int = {
        if (args.contains("--help") || args.contains("-h")){
            println(helpText)
            return 0
        }

    val config = InferenceConfig( 
        featuresPath = "output/features.parquet",
        modelPath = "ml/artifacts/models/saved_model",
        outputPath = "output/predictions.parquet",
        localThreads = 2
    )

    var spark : SparkSession = null 

    try{
        spark = SparkSession.builder()
            .appName("X-Ray Inference")
            .master(s"local[${config.localThreads}]")
            // .config("spark.driver.memory", "4g")
            // .config("spark.executor.memory", "4g")
            .getOrCreate()

        InferencePipelineRunner.run(config, spark)
        0
    } catch {
        case e : Exception => {
            val msg = Option(e.getMessage).getOrElse(e.getClass.getSimpleName)
            println(s"Inference error: $msg")
             e.printStackTrace()
            1
        }
    } finally {
        if (spark != null){
            spark.stop()
            println("Spark session stopped")
        }
    }

    }

    private val helpText: String =
        """
        |Inference service:
        |  sbt --batch "runMain com.xray.detection.Main --service inference"
        |
        |Options:
        |  --features <path>   Path to features parquet (default: output/features.parquet)
        |  --model <path>      Path to TensorFlow SavedModel directory (default: ml/artifacts/models/saved_model)
        |  --output <path>     Path to predictions parquet (default: output/predictions.parquet)
        |  --threads <n>       Number of local Spark threads (default: 2)
        |  --help              Show this help message
        |""".stripMargin.trim

  
}
