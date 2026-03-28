package com.xray.detection.preprocess

import com.sksamuel.scrimage.ImmutableImage
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions.{regexp_replace, split, udf, col, lower, element_at, size, substring_index}

import java.awt.Color
import java.io.File
import java.net.URI
import java.nio.file.Paths

object ImagePreprocessor {

  case class DatasetConfig(
    basePath: String = "data/chest_xray/",
    splits: Seq[String] = Seq("train", "test", "val"),
    categories: Seq[String] = Seq("NORMAL", "PNEUMONIA"),
    imageExtensions: Seq[String] = Seq("jpg", "jpeg"),
    targetImageSize: (Int, Int) = (128, 128),
    resizeMode: String = "fit",
    featuresOutputPath: String = "output/features.parquet",
    labelMapping: Map[String, Int] = Map("NORMAL" -> 0, "PNEUMONIA" -> 1)
  )

  case class ImageRecord(
    path_abs: String,
    split: String,
    label: String
  )

  case class VectorizationResult(
    split: String,
    labelId: Int,
    featureWidth: Int,
    featureHeight: Int,
    features: Seq[Float]
  )

  private def loadImageRecordsDistributed(config: DatasetConfig, spark: SparkSession): DataFrame = {
    val extensionsLower = config.imageExtensions.map(_.toLowerCase)
    val normalizeSparkPath = udf((rawPath: String) => toLocalAbsolutePath(rawPath))

    spark.read
      .format("binaryFile")
      .option("recursiveFileLookup", "true")
      .load(config.basePath)
      .select(col("path").as("spark_path"))
      .withColumn("path_abs", normalizeSparkPath(col("spark_path")))
      .withColumn("path_norm", regexp_replace(col("path_abs"), "\\\\", "/"))
      .withColumn("segments", split(col("path_norm"), "/"))
      .withColumn("file_name", element_at(col("segments"), -1))
      .withColumn("split", element_at(col("segments"), -3))
      .withColumn("label", element_at(col("segments"), -2))
      .withColumn("extension", lower(substring_index(col("file_name"), ".", -1)))
      .filter(size(col("segments")) >= 3)
      .filter(col("split").isin(config.splits: _*))
      .filter(col("label").isin(config.categories: _*))
      .filter(col("extension").isin(extensionsLower: _*))
      .select("path_abs", "split", "label")
  }

  def vectorizeAndWriteFeatures(config: DatasetConfig, batchSize: Int, spark: SparkSession): Unit = {
    if (batchSize <= 0) {
      throw new IllegalArgumentException(s"batchSize must be > 0 (received: $batchSize)")
    }

    import spark.implicits._

    val records = loadImageRecordsDistributed(config, spark)
      .as[ImageRecord]
      .cache()

    try {
      val totalRows = records.count()
      if (totalRows == 0) {
        throw new RuntimeException(s"No images found in ${config.basePath}")
      }

      val targetPartitions = math.max(1, ((totalRows + batchSize - 1) / batchSize).toInt)
      println(s"Vectorizing $totalRows images using $targetPartitions Spark partitions (batch-size=$batchSize)")

      records
        .repartition(targetPartitions)
        .map(row => vectorizeRecord(row, config))
        .write
        .mode("overwrite")
        .parquet(config.featuresOutputPath)
    } finally {
      records.unpersist()
    }
  }

  private def vectorizeRecord(row: ImageRecord, config: DatasetConfig): VectorizationResult = {
    val labelId = config.labelMapping.getOrElse(
      row.label,
      throw new IllegalArgumentException(s"Missing label mapping for '${row.label}'")
    )

    val image = ImmutableImage.loader().fromFile(new File(toLocalAbsolutePath(row.path_abs)))
    val resized = applyResizeMode(image, config.targetImageSize, config.resizeMode)

    VectorizationResult(
      split = row.split,
      labelId = labelId,
      featureWidth = resized.width,
      featureHeight = resized.height,
      features = extractFeatures(resized)
    )
  }

  private def toLocalAbsolutePath(rawPath: String): String = {
    require(rawPath != null && rawPath.trim.nonEmpty, "Image path must not be empty")

    val trimmed = rawPath.trim
    if (trimmed.startsWith("file:")) {
      Paths.get(new URI(trimmed)).toAbsolutePath.normalize().toString
    } else {
      Paths.get(trimmed).toAbsolutePath.normalize().toString
    }
  }


  private def applyResizeMode(image: ImmutableImage, targetSize: (Int, Int), resizeMode: String): ImmutableImage = {
    val mode = if (resizeMode == null) "" else resizeMode.trim.toLowerCase

    if (mode == "scale") {
      image.scaleTo(targetSize._1, targetSize._2)
    } else if (mode == "cover") {
      image.cover(targetSize._1, targetSize._2)
    } else {
      image.fit(targetSize._1, targetSize._2, Color.BLACK)
    }
  }

  private def extractFeatures(image: ImmutableImage): Seq[Float] = {
    image.pixels().iterator.map { pixel =>
      pixel.red.toFloat / 255.0f
    }.toVector
  }

  // private def extractFeatures(image: ImmutableImage): Seq[Float] = {
  //   image.pixels().iterator.map { pixel =>
  //     ((0.299f * pixel.red.toFloat + 0.587f * pixel.green.toFloat + 0.114f * pixel.blue.toFloat) / 255.0f)
  //   }.toVector
  // }
}
