#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
: "${BETA_JAR:?point BETA_JAR at your Babric intermediary 1.7.3 jar}"
: "${LOADER_JAR:?point LOADER_JAR at Fabric Loader}"
: "${MIXIN_JAR:?point MIXIN_JAR at Sponge Mixin}"
J=${JAVA_HOME:+$JAVA_HOME/bin/}
python3 gen-mixins.py
mkdir -p build/classes build/dist
"${J}javac" -J-XX:ActiveProcessorCount=2 -encoding UTF-8 -proc:none --release 17 -cp "$BETA_JAR:$LOADER_JAR:$MIXIN_JAR" -d build/classes $(find src -name '*.java'|sort)
"${J}jar" --create --file build/dist/babric-blackbox-1.0.1.jar --date=2026-01-01T00:00:00Z -C build/classes . -C resources . -C . LICENSE
