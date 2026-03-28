package com.xray.detection.preprocess

import java.nio.file.{Files, Paths}
import pureconfig.ConfigSource
import pureconfig.generic.auto._
import scala.collection.mutable

final case class RunConfig(
  basePath: String = "data/chest_xray/",
  splits: Seq[String] = Seq("train", "test", "val"),
  categories: Seq[String] = Seq("NORMAL", "PNEUMONIA"),
  imageExtensions: Seq[String] = Seq("jpg", "jpeg", "png"),
  imageSize: Int = 128,
  resizeMode: String = "fit",
  targetValCountPerClass: Int = 100,
  featuresOutputPath: String = "output/features.parquet",
  labelMapping: Map[String, Int] = Map(
    "NORMAL" -> 0, 
    "PNEUMONIA_BACTERIA" -> 1,
    "PNEUMONIA_VIRUS" -> 2
  ),
  batchSize: Int = 256,
  localThreads: Int = 2,
  shufflePartitions: Int = 4
) {
  def datasetConfig: ImagePreprocessor.DatasetConfig = {
    ImagePreprocessor.DatasetConfig(
      basePath = basePath,
      splits = splits,
      categories = categories,
      imageExtensions = imageExtensions,
      targetImageSize = (imageSize, imageSize),
      resizeMode = resizeMode.toLowerCase,
      targetValCountPerClass = targetValCountPerClass,
      featuresOutputPath = featuresOutputPath,
      labelMapping = labelMapping
    )
  }
}

object RunConfigLoader {

  final case class LoadResult(
    success: Boolean,
    config: Option[RunConfig],
    errorMessage: String
  )

  private val configPath = "conf/preprocessing.conf"

  private val requiredTargetLabels: Seq[String] = Seq(
    "NORMAL",
    "PNEUMONIA_BACTERIA",
    "PNEUMONIA_VIRUS"
  )

  def shouldShowHelp(args: Array[String]): Boolean = {
    args.contains("--help") || args.contains("-h")
  }

  val helpText: String =
    """
      |Usage:
      |  sbt --batch "runMain com.xray.detection.Main --service preprocess"
      |
      |CLI options:
      |  --help            Show this help message
      |
      |Configuration:
      |  The preprocess service always reads conf/preprocessing.conf
      |
      |Core keys:
      |  base-path, image-size, resize-mode, features-output-path
      |  batch-size, local-threads, shuffle-partitions
      |""".stripMargin.trim

  def load(): LoadResult = {
    try {
      if (!Files.exists(Paths.get(configPath))) {
        return failure(s"Config file not found: ${configPath}")
      }

      val runConfig = ConfigSource
        .file(configPath)
        .at("preprocessing")
        .loadOrThrow[RunConfig]

      val validationErrors = validate(runConfig)
      if (validationErrors.nonEmpty) {
        return failure(validationErrors.mkString(" | "))
      }

      success(runConfig)
    } catch {
      case e: Exception =>
        val message = (Option(e.getMessage)
                      .map(msg => msg.trim)
                      .filter(msg => msg.nonEmpty)
                      .getOrElse(e.getClass.getSimpleName)
        )
        failure(message)
    }
  }

  private def validate(runConfig: RunConfig): Seq[String] = {
    val errors = mutable.ArrayBuffer[String]()

    validatePositiveInt("target-val-count-per-class", runConfig.targetValCountPerClass, errors)

    validatePositiveInt("image-size", runConfig.imageSize, errors)
    validatePositiveInt("batch-size", runConfig.batchSize, errors)
    validatePositiveInt("local-threads", runConfig.localThreads, errors)
    validatePositiveInt("shuffle-partitions", runConfig.shufflePartitions, errors)

    val resizeMode = runConfig.resizeMode.trim.toLowerCase
    if (!isValidResizeMode(resizeMode)) {
      errors += s"Unknown resize mode: '${runConfig.resizeMode}'. Supported values: scale, fit, cover"
    }

    requiredTargetLabels.foreach { label =>
      if (!runConfig.labelMapping.contains(label)) {
        errors += s"Missing label mapping for: ${label}"
      }
     }

    errors.toSeq
  }

  private def validatePositiveInt(key: String, value: Int, errors: mutable.ArrayBuffer[String]): Unit = {
    if (value <= 0) {
      errors += s"$key must be strictly positive (received: $value)"
    }
  }

  private def isValidResizeMode(mode: String): Boolean = {
    mode == "scale" || mode == "fit" || mode == "cover"
  }

  private def success(config: RunConfig): LoadResult = {
    LoadResult(success = true, config = Some(config), errorMessage = "")
  }

  private def failure(message: String): LoadResult = {
    LoadResult(success = false, config = None, errorMessage = message)
  }
}
