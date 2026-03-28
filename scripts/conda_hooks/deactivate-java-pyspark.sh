#!/usr/bin/env bash

if [[ -n "${_XRAY_OLD_JAVA_HOME+x}" ]]; then
  if [[ -n "${_XRAY_OLD_JAVA_HOME}" ]]; then
    export JAVA_HOME="${_XRAY_OLD_JAVA_HOME}"
  else
    unset JAVA_HOME
  fi
  unset _XRAY_OLD_JAVA_HOME
fi

if [[ -n "${_XRAY_OLD_PYSPARK_PYTHON+x}" ]]; then
  if [[ -n "${_XRAY_OLD_PYSPARK_PYTHON}" ]]; then
    export PYSPARK_PYTHON="${_XRAY_OLD_PYSPARK_PYTHON}"
  else
    unset PYSPARK_PYTHON
  fi
  unset _XRAY_OLD_PYSPARK_PYTHON
fi

if [[ -n "${_XRAY_OLD_PYSPARK_DRIVER_PYTHON+x}" ]]; then
  if [[ -n "${_XRAY_OLD_PYSPARK_DRIVER_PYTHON}" ]]; then
    export PYSPARK_DRIVER_PYTHON="${_XRAY_OLD_PYSPARK_DRIVER_PYTHON}"
  else
    unset PYSPARK_DRIVER_PYTHON
  fi
  unset _XRAY_OLD_PYSPARK_DRIVER_PYTHON
fi

if [[ -n "${_XRAY_OLD_PATH+x}" ]]; then
  export PATH="${_XRAY_OLD_PATH}"
  unset _XRAY_OLD_PATH
fi
