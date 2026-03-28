package com.xray.detection.inference

// config qui répond à la question 
// de quoi le service d'inférence a besoin
// pour se lancer correctement 

final case class InferenceConfig(
    featuresPath : String,
    modelPath : String,
    outputPath : String,
    localThreads : Int 
)

object InferenceConfigLoader {
    // lire les arguments cli 
    // fournir les valeurs par défaut 
    // valider les paramètres
}