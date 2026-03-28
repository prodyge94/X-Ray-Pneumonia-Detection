#!/usr/bin/env bash

# Conda hooks are sourced into the current interactive shell.
# Avoid enabling strict shell options here because they would leak into the
# user's session and can break completions or interactive commands.

export _XRAY_OLD_JAVA_HOME="${JAVA_HOME-}"
export _XRAY_OLD_PYSPARK_PYTHON="${PYSPARK_PYTHON-}"
export _XRAY_OLD_PYSPARK_DRIVER_PYTHON="${PYSPARK_DRIVER_PYTHON-}"
export _XRAY_OLD_PATH="${PATH-}"

if [[ -z "${CONDA_PREFIX:-}" ]]; then
  echo "[xray-hooks] CONDA_PREFIX is not set." >&2
  return 1
fi

python_bin="${CONDA_PREFIX}/bin/python"
if [[ ! -x "${python_bin}" ]]; then
  echo "[xray-hooks] Python executable not found in env: ${python_bin}" >&2
  return 1
fi

export PYSPARK_PYTHON="${python_bin}"
export PYSPARK_DRIVER_PYTHON="${python_bin}"

java_bin="$(command -v java || true)"
if [[ -z "${java_bin}" ]]; then
  echo "[xray-hooks] java was not found in PATH." >&2
  return 1
fi

java_bin="$(readlink -f "${java_bin}")"
java_home="$(cd "$(dirname "${java_bin}")/.." && pwd)"

if [[ ! -d "${java_home}" ]]; then
  echo "[xray-hooks] Failed to resolve JAVA_HOME." >&2
  return 1
fi

export JAVA_HOME="${java_home}"

case ":${PATH}:" in
  *":${JAVA_HOME}/bin:"*) ;;
  *)
    export PATH="${JAVA_HOME}/bin:${PATH}"
    ;;
esac
