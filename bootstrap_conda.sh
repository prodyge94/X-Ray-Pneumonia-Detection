#!/usr/bin/env bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
project_root="${script_dir}"
env_file="${project_root}/ml/environment.yml"
hooks_installer="${project_root}/scripts/install_conda_hooks.sh"
default_env_name="xray-ml"

env_name="${default_env_name}"
with_gpu=0
update_existing=0

usage() {
  cat <<'USAGE'
Usage: ./bootstrap_conda.sh [options]

Options:
  -n, --name <env_name>   Conda environment name (default: xray-ml)
  --update                Update an existing conda environment
  --with-gpu              Install TensorFlow CUDA extras (Linux/WSL only)
  -h, --help              Show help
USAGE
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    -n|--name)
      if [[ $# -lt 2 ]]; then
        printf 'Missing value for %s\n' "$1" >&2
        usage
        exit 1
      fi
      env_name="$2"
      shift 2
      ;;
    --update)
      update_existing=1
      shift
      ;;
    --with-gpu)
      with_gpu=1
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      printf 'Unknown option: %s\n' "$1" >&2
      usage
      exit 1
      ;;
  esac
done

require_cmd() {
  local cmd="$1"
  if ! command -v "${cmd}" >/dev/null 2>&1; then
    printf '[bootstrap] Required command not found: %s\n' "${cmd}" >&2
    exit 1
  fi
}

run_conda() {
  CONDA_SOLVER=classic conda --no-plugins "$@"
}

require_cmd conda
require_cmd python3
require_cmd java
require_cmd javac
require_cmd sbt

if [[ ! -f "${env_file}" ]]; then
  printf '[bootstrap] Environment file not found: %s\n' "${env_file}" >&2
  exit 1
fi

if [[ ! -x "${project_root}/xray" ]]; then
  printf '[bootstrap] Warning: project launcher is missing or not executable: %s\n' "${project_root}/xray" >&2
fi

if [[ ! -d "${project_root}/data/chest_xray" ]]; then
  printf '[bootstrap] Warning: dataset directory not found: %s\n' "${project_root}/data/chest_xray" >&2
fi

cd "${project_root}"

if ! envs_json="$(run_conda env list --json 2>&1)"; then
  printf '[bootstrap] Failed to run `conda env list --json`.\n%s\n' "${envs_json}" >&2
  exit 1
fi

if ! env_exists="$(
  printf '%s' "${envs_json}" | python3 -c '
import json
import os
import sys

target = sys.argv[1]
payload = json.load(sys.stdin)
default_prefix = payload.get("default_prefix")

def env_name(prefix: str) -> str:
    if default_prefix and prefix == default_prefix:
        return "base"
    return os.path.basename(prefix)

exists = any(
    env_name(prefix) == target or prefix == target
    for prefix in payload.get("envs", [])
)
print("1" if exists else "0")
' "${env_name}"
)"; then
  printf '[bootstrap] Failed to parse `conda env list --json` output.\n' >&2
  exit 1
fi

if [[ "${env_exists}" == "1" ]]; then
  if [[ "${update_existing}" != "1" ]]; then
    cat <<EOF >&2
[bootstrap] Safety check: conda env "${env_name}" already exists.
No update was performed to avoid overwriting a local setup by mistake.

If you want to update this environment, run:
  ./bootstrap_conda.sh --update --name "${env_name}"

If you want to keep the current env untouched, create another one:
  ./bootstrap_conda.sh --name "${env_name}-<yourname>"
EOF
    exit 2
  fi

  printf '[bootstrap] Updating existing conda env "%s"...\n' "${env_name}"
  run_conda env update -n "${env_name}" -f "${env_file}" --prune
else
  printf '[bootstrap] Creating conda env "%s"...\n' "${env_name}"
  run_conda env create -n "${env_name}" -f "${env_file}"
fi

printf '[bootstrap] Installing Jupyter kernel "%s"...\n' "${env_name}"
run_conda run -n "${env_name}" python -m ipykernel install --user --name "${env_name}" --display-name "${env_name}"

printf '[bootstrap] Installing conda hooks...\n'
"${hooks_installer}" "${env_name}"

if [[ "${with_gpu}" == "1" ]]; then
  if [[ "$(uname -s)" != "Linux" ]]; then
    printf '[bootstrap] --with-gpu is supported only on Linux/WSL.\n' >&2
    exit 1
  fi

  printf '[bootstrap] Installing TensorFlow CUDA extras in "%s"...\n' "${env_name}"
  run_conda run -n "${env_name}" pip install --upgrade "tensorflow[and-cuda]==2.20.0"
fi

cat <<EOF

Bootstrap complete.

Environment:
  ${env_name}

Next steps:
  1) conda activate ${env_name}
  2) ./xray compile
  3) ./xray preprocess
  4) open ml/train_tf.ipynb
  5) ./xray inference

Notes:
  - Recommended and tested environment: WSL/Linux
  - Other environments are not guaranteed
EOF
