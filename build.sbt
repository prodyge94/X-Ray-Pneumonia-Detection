import scala.collection.immutable.Seq

ThisBuild / version := "0.1.0-SNAPSHOT"

ThisBuild / scalaVersion := "2.13.16"
ThisBuild / scalacOptions ++= Seq("-encoding", "UTF-8")

lazy val root = (project in file("."))
  .settings(
    name := "X-Ray-Pneumonia-Detection",
    fork := true,
    Compile / run / mainClass := Some("com.xray.detection.Main")
  )

libraryDependencies ++= Seq(
  "org.apache.spark" %% "spark-core" % "3.5.1",
  "org.apache.spark" %% "spark-sql" % "3.5.1",
  "com.sksamuel.scrimage" % "scrimage-core" % "4.0.32",
  "com.sksamuel.scrimage" % "scrimage-formats-extra" % "4.0.32",
  "com.github.pureconfig" %% "pureconfig" % "0.17.6",
  "org.tensorflow" % "tensorflow-core-platform" % "1.1.0"
)
