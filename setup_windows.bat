@echo off
chcp 65001 >nul
setlocal EnableDelayedExpansion

echo.
echo  ╔══════════════════════════════════════════════════════╗
echo  ║   X-Ray Pneumonia Detection — Setup Windows          ║
echo  ╚══════════════════════════════════════════════════════╝
echo.

:: ─── Vérification Conda ───────────────────────────────────────
echo [1/5] Vérification de Conda...
where conda >nul 2>&1
if errorlevel 1 (
    echo  ERREUR : conda n'est pas trouvé dans le PATH.
    echo  Installe Miniconda : https://docs.conda.io/en/latest/miniconda.html
    echo  Puis relance ce script depuis "Anaconda Prompt".
    pause & exit /b 1
)
echo  OK - conda trouvé.

:: ─── Vérification Java ────────────────────────────────────────
echo.
echo [2/5] Vérification de Java (requis pour Spark/SBT)...
where java >nul 2>&1
if errorlevel 1 (
    echo  AVERTISSEMENT : java n'est pas trouvé.
    echo  Pour la partie Scala/Spark, installe JDK 11+ :
    echo  https://adoptium.net/
    echo  (La partie Python/Streamlit fonctionne sans Java.)
) else (
    java -version 2>&1 | findstr /i "version"
    echo  OK - Java trouvé.
)

:: ─── Création env Conda ───────────────────────────────────────
echo.
echo [3/5] Création de l'environnement conda "xray-ml"...

call conda env list | findstr /C:"xray-ml" >nul 2>&1
if not errorlevel 1 (
    echo  L'env xray-ml existe déjà. Mise à jour...
    call conda env update -n xray-ml -f ml\environment.yml --prune
) else (
    echo  Création depuis ml\environment.yml...
    call conda env create -f ml\environment.yml
)

if errorlevel 1 (
    echo  ERREUR lors de la création de l'env conda.
    pause & exit /b 1
)
echo  OK - Env xray-ml prêt.

:: ─── Packages manquants (streamlit + pillow) ──────────────────
echo.
echo [4/5] Installation des packages manquants (streamlit, pillow)...
call conda run -n xray-ml pip install streamlit pillow
if errorlevel 1 (
    echo  ERREUR lors de l'installation de streamlit/pillow.
    pause & exit /b 1
)

:: ─── Kernel Jupyter ───────────────────────────────────────────
echo  Installation du kernel Jupyter...
call conda run -n xray-ml python -m ipykernel install --user --name xray-ml --display-name "xray-ml (Python 3.12)"
echo  OK - Packages et kernel installés.

:: ─── Vérification SBT (optionnel) ─────────────────────────────
echo.
echo [5/5] Vérification de SBT (pour la partie Scala/Spark)...
where sbt >nul 2>&1
if errorlevel 1 (
    echo  AVERTISSEMENT : sbt n'est pas installé.
    echo  Pour compiler la partie Scala, installe SBT :
    echo  https://www.scala-sbt.org/download
    echo  (Non requis pour lancer Streamlit ou les notebooks.)
) else (
    echo  OK - SBT trouvé.
)

:: ─── Résumé ───────────────────────────────────────────────────
echo.
echo  ╔══════════════════════════════════════════════════════╗
echo  ║   Installation terminée !                            ║
echo  ╠══════════════════════════════════════════════════════╣
echo  ║                                                      ║
echo  ║  Pour lancer l'app Streamlit :                       ║
echo  ║    conda activate xray-ml                            ║
echo  ║    streamlit run app/app.py                          ║
echo  ║                                                      ║
echo  ║  Pour ouvrir les notebooks :                         ║
echo  ║    conda activate xray-ml                            ║
echo  ║    jupyter lab --notebook-dir=ml                     ║
echo  ║                                                      ║
echo  ║  Dans VS Code :                                      ║
echo  ║    Ctrl+Shift+P → "Python: Select Interpreter"      ║
echo  ║    → Choisir xray-ml                                 ║
echo  ║    Ctrl+Shift+B → pour les tâches build              ║
echo  ║                                                      ║
echo  ╚══════════════════════════════════════════════════════╝
echo.
pause
