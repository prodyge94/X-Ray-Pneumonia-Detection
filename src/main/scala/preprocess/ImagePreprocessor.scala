package com.xray.detection.preprocess

import com.sksamuel.scrimage.ImmutableImage
import org.apache.spark.sql.{DataFrame, SparkSession}
import org.apache.spark.sql.functions.{regexp_replace, split, udf, col, lower, element_at, size, substring_index, lit, xxhash64}

import java.awt.Color
import java.io.File
import java.net.URI
import java.nio.file.Paths
import org.apache.spark.storage.StorageLevel

object ImagePreprocessor {

  case class DatasetConfig(
    basePath: String = "data/chest_xray/",
    splits: Seq[String] = Seq("train", "test", "val"),
    categories: Seq[String] = Seq("NORMAL", "PNEUMONIA"),
    imageExtensions: Seq[String] = Seq("jpg", "jpeg"),
    targetImageSize: (Int, Int) = (128, 128),
    resizeMode: String = "fit",
    targetValCountPerClass: Int = 100,
    featuresOutputPath: String = "output/features.parquet",
    labelMapping: Map[String, Int] = Map(
      "NORMAL" -> 0, 
      "PNEUMONIA_BACTERIA" -> 1,
      "PNEUMONIA_VIRUS" -> 2
    )
  )

  case class ImageRecord(
    pathAbs: String,
    split: String,
    label: String,
    fileName : String
  )

  case class VectorizationResult(
    sourcePath: String,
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
      .select(col("path").as("sparkPath"))
      .withColumn("pathAbs", normalizeSparkPath(col("sparkPath")))
      .withColumn("_pathNorm", regexp_replace(col("pathAbs"), "\\\\", "/"))
      .withColumn("segments", split(col("_pathNorm"), "/"))
      .withColumn("_fileName", element_at(col("segments"), -1))
      .withColumn("split", element_at(col("segments"), -3))
      .withColumn("label", element_at(col("segments"), -2))
      .withColumn("extension", lower(substring_index(col("_fileName"), ".", -1)))
      .filter(size(col("segments")) >= 3)
      .filter(col("split").isin(config.splits: _*))
      .filter(col("label").isin(config.categories: _*))
      .filter(col("extension").isin(extensionsLower: _*))
      .select(
        col("pathAbs"), 
        col("split"), 
        col("label"),
        col("_fileName").as("fileName")
      )
  }

  private def resolveTargetLabel(row: ImageRecord) : String = {
    row.label match {
      
      case "NORMAL" =>
        "NORMAL"
      
      case "PNEUMONIA" =>
        val fileNameLower = row.fileName.trim.toLowerCase 

        if (fileNameLower.contains("bacteria")) {
          "PNEUMONIA_BACTERIA"
        } else if (fileNameLower.contains("virus")) {
          "PNEUMONIA_VIRUS"
        } else {
          throw new IllegalArgumentException(
            s"Unable to resolve pneumonia subtype from filename : ${row.fileName}"
          )
        }
      
      case other => 
        throw new IllegalArgumentException(
          s"Unsupported raw label '${other}' for file: ${row.fileName}"
        )
    }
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

      val vectorizedDataset = 
        records
        .repartition(targetPartitions)
        .map(row => vectorizeRecord(row, config))
        .toDF()
        .persist(StorageLevel.MEMORY_AND_DISK)

        // On persiste ce DataFrame car sa construction est coûteuse :
        // Spark relit les images, les redimensionne et extrait les features.
        //
        // Ensuite, rebalanceValidationSplit réutilise ce résultat plusieurs fois
        // (trainDf, valDf, testDf, groupBy, sampling, join, écriture).
        //
        // Sans persist, Spark peut recalculer toute la vectorisation à chaque branche/action qui dépend de vectorizedDataset dans la pipelien de l'action.
        // Avec persist, on calcule une fois puis on réutilise le résultat stocké.
        //
        // avant persist : 467 s (07:47 minutes)
        // après persist : 77 s (01:17 minutes)

        vectorizedDataset.count()

      val finalDataset = rebalanceValidationSplit(vectorizedDataset, config)
      finalDataset
        .write
        .mode("overwrite")
        .parquet(config.featuresOutputPath)

      vectorizedDataset.unpersist()
    } finally {
      records.unpersist()
    }
  }

  private def rebalanceValidationSplit(vectorizedDf: DataFrame, config: DatasetConfig
  ): DataFrame = {
    
    val trainDf = vectorizedDf.filter(col("split") === "train")
    val valDf = vectorizedDf.filter(col("split") === "val")
    val testDf = vectorizedDf.filter(col("split") === "test")

    val expectedLabelIds: Seq[Int] = config.labelMapping.values.toSeq.distinct.sorted 

    val currentValCounts : Map[Int, Long] = valDf 
      .groupBy("labelId")
      .count()
      .collect()
      .map {row => 
        val labelId = row.getAs[Int]("labelId")
        val count = row.getAs[Long]("count")
        labelId -> count
      }
      .toMap 

    val availableTrainCounts: Map[Int, Long] = trainDf
      .groupBy("labelId")
      .count()
      .collect()
      .map { row => 
        val labelId = row.getAs[Int]("labelId")
        val count = row.getAs[Long]("count")  
        labelId -> count 
      }
      .toMap

    val missingCounts: Map[Int, Int] = expectedLabelIds.map { labelId =>
      val currentValCount = currentValCounts.getOrElse(labelId, 0L)
      val missing = math.max(0, config.targetValCountPerClass - currentValCount.toInt)
      labelId -> missing
    }.toMap

    missingCounts.foreach { case (labelId, missingCount) =>
      val available = availableTrainCounts.getOrElse(labelId, 0L)
      if (available < missingCount.toLong) {
        throw new IllegalArgumentException(
          s"Not enough train rows to complete validation for labelId=$labelId: " +
          s"required=$missingCount, available=$available"
        )
      }
    }

    // Pour chaque classe (0, 1, 2), on prélève dans trainDf le nombre d'exemples manquants pour compléte val 
    // Note sur .orderBy(rand(42L + labelId)) :
    // spark va calculer une valeur 
    // aléatoire pseudo-déterministe à partir du seed : 42L + labelId 
    // et ensuite trier selon cette valeur
    val sampledValDfs: Seq[DataFrame] = expectedLabelIds.flatMap { labelId => 
      val missingCount = missingCounts(labelId)

      if (missingCount <= 0) {
        None
      } else {
        Some(
          trainDf
            .filter(col("labelId") === labelId)
            .withColumn("_samplingKey", xxhash64(col("sourcePath")))
            .orderBy(col("_samplingKey"))
            .limit(missingCount)
            .drop("_samplingKey")
            .withColumn("split", lit("val"))
        )
      }
    }

    val emptyLikeVectorizedDf = vectorizedDf.limit(0)

    val extraValDf = sampledValDfs
      .reduceOption { (leftDf, rightDf) =>
        leftDf.unionByName(rightDf)
      }
      .getOrElse(emptyLikeVectorizedDf)

    val selectedSourcePathsDf = extraValDf.select("sourcePath").distinct()

    val remainingTrainDf = trainDf.join(
      selectedSourcePathsDf,
      Seq("sourcePath"),
      "left_anti"
    )

    remainingTrainDf
      .unionByName(valDf)
      .unionByName(extraValDf)
      .unionByName(testDf)

  }

  private def vectorizeRecord(row: ImageRecord, config: DatasetConfig): VectorizationResult = {

    val targetLabel = resolveTargetLabel(row)

    val labelId = config.labelMapping.getOrElse(
      targetLabel,
      throw new IllegalArgumentException(s"Missing label mapping for '${targetLabel}'")
    )

    val image = ImmutableImage.loader().fromFile(new File(toLocalAbsolutePath(row.pathAbs)))
    val resized = applyResizeMode(image, config.targetImageSize, config.resizeMode)

    VectorizationResult(
      sourcePath = row.pathAbs,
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
