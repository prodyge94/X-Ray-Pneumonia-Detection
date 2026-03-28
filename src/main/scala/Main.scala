package com.xray.detection

import com.xray.detection.inference.InferenceMain
import com.xray.detection.preprocess.PreprocessingMain
import scala.collection.mutable.ArrayBuffer

object Main {
  def main(args: Array[String]): Unit = {
    val routeDecision = parseRouting(args)

    if (!routeDecision.success) {
      println(s"Invalid arguments: ${routeDecision.errorMessage}")
      println()
      println(routerHelpText)
      sys.exit(1)
    }

    val exitCode =
      if (routeDecision.serviceName == "preprocess") {
        PreprocessingMain.run(routeDecision.serviceArgs)
      } else if (routeDecision.serviceName == "inference") {
        InferenceMain.run(routeDecision.serviceArgs)
      } else {
        println(s"Unknown service: ${routeDecision.serviceName}")
        println()
        println(routerHelpText)
        1
      }

    if (exitCode != 0) {
      sys.exit(exitCode)
    }
  }

  private final case class RouteDecision(
    success: Boolean,
    serviceName: String,
    serviceArgs: Array[String],
    errorMessage: String
  )

  private val defaultServiceName = "preprocess"

  private val routerHelpText: String =
    """
      |Service router usage:
      |  sbt --batch "runMain com.xray.detection.Main [--service <preprocess|inference>] [service options]"
      |
      |Notes:
      |  - Default service is preprocess.
      |  - Preprocess always reads conf/preprocessing.conf
      |  - Service-specific options are forwarded to the selected service.
      |
      |Examples:
      |  sbt --batch "runMain com.xray.detection.Main"
      |  sbt --batch "runMain com.xray.detection.Main --service preprocess"
      |  sbt --batch "runMain com.xray.detection.Main --service inference --help"
      |""".stripMargin.trim


  private def parseRouting(args: Array[String]): RouteDecision = {
    def failure(message: String): RouteDecision = {
        RouteDecision(
          success = false,
          serviceName = defaultServiceName,
          serviceArgs = Array.empty[String],
          errorMessage = message
      )
    }

    val serviceOccurrences = args.count(arg => arg == "--service")
    if (serviceOccurrences > 1) {
      return failure("--service can only be provided once")
    }

    args.toList match {
      case Nil => 
        RouteDecision(
          success = true,
          serviceName = defaultServiceName,
          serviceArgs = Array.empty[String],
          errorMessage = ""
        )

      case _ => 
        val forwardedArgs = ArrayBuffer[String]()
        var serviceName = defaultServiceName

        var remaining = args.toList 
        while (remaining.nonEmpty) {
          remaining match {

            case "--service" :: value :: tail => 
              val trimmed = value.trim 
              if (trimmed.isEmpty) {
                return failure("Empty value for --service")
              }
              serviceName = trimmed.toLowerCase 
              remaining = tail 

            case "--service" :: Nil => 
              return failure("Missing value for --service")

            case head :: tail => 
              forwardedArgs += head 
              remaining = tail

            case Nil =>
              // unreachable because of while (remaining.nonEmpty).
          }
        }

        RouteDecision(
          success = true,
          serviceName = serviceName,
          serviceArgs = forwardedArgs.toArray,
          errorMessage = ""
        )

    }
  }

}
