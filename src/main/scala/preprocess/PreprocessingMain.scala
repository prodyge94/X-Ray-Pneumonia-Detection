package com.xray.detection.preprocess

import org.apache.spark.sql.SparkSession
import com.xray.detection.preprocess.RunConfigLoader
import com.xray.detection.preprocess.PreprocessingPipelineRunner

object PreprocessingMain {
  def run(args: Array[String]): Int = {
    if (RunConfigLoader.shouldShowHelp(args)) {
      println(RunConfigLoader.helpText)
      return 0
    }

    val loadResult = RunConfigLoader.load()
    if (!loadResult.success || loadResult.config.isEmpty) {
      println(s"Invalid configuration: ${loadResult.errorMessage}")
      println()
      println(RunConfigLoader.helpText)
      return 1
    }

    val runConfig = loadResult.config.get

    try {
      var spark: SparkSession = null
      try {
        spark = SparkSession.builder()
          .appName("X-Ray Pneumonia Detection")
          .master(s"local[${runConfig.localThreads}]")
          .config("spark.driver.memory", "4g")
          .config("spark.executor.memory", "4g")
          .config("spark.sql.shuffle.partitions", runConfig.shufflePartitions.toString)
          .getOrCreate()

        spark.sparkContext.setLogLevel("WARN")
        PreprocessingPipelineRunner.run(runConfig, spark)
      } finally {
        if (spark != null) {
          spark.stop()
          println("Spark session stopped.")
        }
      }
    } catch {
      case e: OutOfMemoryError =>
        println(s"ERROR: Insufficient memory! ${e.getMessage}")
        println("Increase Spark memory (docker-compose / JVM options) or reduce the dataset size.")
        1
      case e: Exception =>
        println(s"Error: ${errorMessage(e)}")
        e.printStackTrace()
        1
    }
  }

  private def errorMessage(error: Throwable): String = {
    Option(error.getMessage).map(msg => msg.trim).filter(msg => msg.nonEmpty).getOrElse(error.getClass.getSimpleName)
  }
}
