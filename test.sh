#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
j=${JAVA_HOME:+$JAVA_HOME/bin/}
mkdir -p build/test
"${j}javac" -J-XX:ActiveProcessorCount=2 -proc:none --release 17 -encoding UTF-8 -cp build/classes -d build/test test/BlackBoxTest.java
"${j}java" -XX:ActiveProcessorCount=2 -Xmx100m -cp build/classes:build/test blackbox.BlackBoxTest
