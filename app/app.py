import streamlit as st
import os
import shutil
import pandas as pd
from PIL import Image
import time
import subprocess

st.set_page_config(page_title="Détection de Pneumonie par Rayons X", layout="wide")

INPUT_DIR = "demo/input"
FEATURES_DIR = "demo/features.parquet"
PREDICTIONS_DIR = "demo/predictions.parquet"

os.makedirs(INPUT_DIR, exist_ok=True)

def clear_directory(directory_path):
    if os.path.exists(directory_path):
        if os.path.isdir(directory_path):
            shutil.rmtree(directory_path)
        else:
            os.remove(directory_path)
    os.makedirs(directory_path, exist_ok=True)

# --- Interface utilisateur ---
st.title("🩺 Détection de Pneumonie par Rayons X")
st.markdown("Cette application permet de charger une radiographie, d'exécuter le pipeline d'analyse Spark, et d'afficher la prédiction (Normal, Pneumonie Bactérienne, ou Pneumonie Virale) ainsi que la zone de localisation.")

st.sidebar.header("1. Charger une image")
uploaded_file = st.sidebar.file_uploader("Sélectionnez une radiographie (JPG, PNG)", type=["jpg", "jpeg", "png"])

if uploaded_file is not None:
    clear_directory(INPUT_DIR)
    
    file_path = os.path.join(INPUT_DIR, uploaded_file.name)
    with open(file_path, "wb") as f:
        f.write(uploaded_file.getbuffer())
    
    col1, col2 = st.columns(2)
    with col1:
        st.subheader("Image Originale")
        image = Image.open(uploaded_file)
        st.image(image, caption=f"Fichier : {uploaded_file.name}", width='stretch')

    st.sidebar.header("2. Lancer l'analyse")
    if st.sidebar.button("Exécuter le modèle", type="primary"):
        with st.spinner("Exécution du pipeline de préprocessing et d'inférence Spark..."):
            
            # TODO 1: BRANCHER LE VRAI PIPELINE SPARK ICI
            # Remplacer la simulation (time.sleep) par l'appel système au script Spark.
            # Exemple : subprocess.run(["bash", "run_pipeline.sh"], check=True)
            time.sleep(3) 
            
            # TODO 2: SUPPRIMER CE BLOC DE MOCK
            # (Génération du faux résultat à enlever quand Spark écrira vraiment le fichier)
            os.makedirs(os.path.dirname(PREDICTIONS_DIR), exist_ok=True)
            mock_data = pd.DataFrame({
                'predicted_class': [1], 
                'score': [0.89]         
            })
            mock_data.to_parquet(PREDICTIONS_DIR)
            # --------------------------------------------------
            
            if os.path.exists(PREDICTIONS_DIR):                
                try:
                    df_preds = pd.read_parquet(PREDICTIONS_DIR)
                    
                    if not df_preds.empty:
                        prediction = df_preds.iloc[0]
                        classes = {0: "Normal", 1: "Pneumonie Bactérienne", 2: "Pneumonie Virale"}
                        
                        # TODO 3: VÉRIFIER LES NOMS DE COLONNES SPARK
                        # S'assurer que 'predicted_class' et 'score' correspondent exactement
                        # au schéma de sortie généré par le InferencePipelineRunner de l'équipe.
                        label_id = prediction.get('predicted_class', 0) 
                        score = prediction.get('score', 0.95) 
                        
                        predicted_label = classes.get(label_id, "Inconnu")

                        st.success("Analyse terminée avec succès !")
                        
                        st.markdown("### Résultat de la prédiction")
                        st.metric(label="Diagnostic du Modèle", value=predicted_label, delta=f"Confiance: {score:.2%}", delta_color="off")
                        
                        with col2:
                            st.subheader("Localisation (Heatmap)")
                            st.info("L'intégration de la visualisation (Grad-CAM / localisation) sera affichée ici.")
                            
                            # TODO 4: BRANCHER LA HEATMAP
                            # Décommenter et ajuster le chemin selon l'endroit où le script de localisation 
                            # sauvegardera l'image finale.
                            # heatmap_path = os.path.join("demo/output", "heatmap_" + uploaded_file.name)
                            # if os.path.exists(heatmap_path):
                            #     st.image(Image.open(heatmap_path), caption="Zone d'intérêt détectée", width='stretch')

                    else:
                        st.warning("Le fichier de prédiction est vide.")
                except Exception as e:
                    st.error(f"Erreur lors de la lecture des prédictions : {e}")
            else:
                st.error("Le fichier `demo/predictions.parquet/` est introuvable. Assurez-vous que le pipeline Spark a bien tourné.")
else:
    st.info("Veuillez charger une image depuis le menu latéral pour commencer.")