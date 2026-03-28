package com.xray.detection.inference

final case class FeatureRow(
    split : String,
    labelId : Int, 
    featureWidth : Int, 
    featureHeight : Int,
    features : Seq[Float]
)

final case class PredictionRow(
    split: String,
    labelId: Int,
    predictedLabelId: Int,
    score: Float 
)
