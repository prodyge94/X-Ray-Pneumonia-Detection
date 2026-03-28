package com.xray.detection.preprocess

import org.apache.spark.sql.SparkSession

object PreprocessingPipelineRunner {
  def run(runConfig: RunConfig, spark: SparkSession): Int = {
    println(s"Batch Spark vectorization (batch-size=${runConfig.batchSize})...")
    ImagePreprocessor.vectorizeAndWriteFeatures(runConfig.datasetConfig, runConfig.batchSize, spark)
    println(s"Features saved to: ${runConfig.featuresOutputPath}")
    0
  }
}
