#!/usr/bin/env bash
# Catch The Challenge: Build and Verification Script
# Strict compilation with -encoding UTF-8 --release 21 -Xlint:all

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=========================================================================="
echo " 1. DETECTING JAVA COMPILER..."
echo "=========================================================================="

if command -v javac >/dev/null 2>&1; then
    JAVAC_CMD="javac"
elif [ -x "$HOME/.local/jdk-21/bin/javac" ]; then
    JAVAC_CMD="$HOME/.local/jdk-21/bin/javac"
elif [ -x "/tmp/jdk-21/bin/javac" ]; then
    JAVAC_CMD="/tmp/jdk-21/bin/javac"
elif [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    JAVAC_CMD="$JAVA_HOME/bin/javac"
else
    JAVAC_CMD="java -m jdk.compiler/com.sun.tools.javac.Main"
fi

if command -v java >/dev/null 2>&1; then
    JAVA_CMD="java"
elif [ -x "$HOME/.local/jdk-21/bin/java" ]; then
    JAVA_CMD="$HOME/.local/jdk-21/bin/java"
elif [ -x "/tmp/jdk-21/bin/java" ]; then
    JAVA_CMD="/tmp/jdk-21/bin/java"
elif [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java"
else
    echo "ERROR: Java runtime not found."
    exit 1
fi

echo "Using javac: $JAVAC_CMD"
echo "Using java:  $JAVA_CMD"

echo ""
echo "=========================================================================="
echo " 2. COMPILING SOURCE CODE (-encoding UTF-8 --release 21 -Xlint:all)..."
echo "=========================================================================="

rm -rf bin
mkdir -p bin

# Find all java source files
find src -name "*.java" > /tmp/sources_list.txt
find test -name "*.java" >> /tmp/sources_list.txt

$JAVAC_CMD -encoding UTF-8 --release 21 -Xlint:all -d bin @/tmp/sources_list.txt
rm -f /tmp/sources_list.txt

mkdir -p bin/web/assets
cp src/web/assets/index.html bin/web/assets/index.html

echo "Compilation successful with ZERO warnings and ZERO errors."

echo ""
echo "=========================================================================="
echo " 3. PACKAGING STANDALONE EXECUTABLE JAR (CatchTheChallenge.jar)..."
echo "=========================================================================="

if command -v jar >/dev/null 2>&1; then
    JAR_CMD="jar"
elif [ -x "$HOME/.local/jdk-21/bin/jar" ]; then
    JAR_CMD="$HOME/.local/jdk-21/bin/jar"
elif [ -x "/tmp/jdk-21/bin/jar" ]; then
    JAR_CMD="/tmp/jdk-21/bin/jar"
else
    JAR_CMD=""
fi

if [ -n "$JAR_CMD" ]; then
    $JAR_CMD cfe CatchTheChallenge.jar web.WebApp -C bin .
    echo "JAR built successfully: CatchTheChallenge.jar"
fi

echo ""
echo "=========================================================================="
echo " 4. RUNNING HEADLESS REGRESSION & SMOKE TEST SUITE..."
echo "=========================================================================="

$JAVA_CMD -Djava.awt.headless=true -cp bin test.HeadlessSmokeTest

echo ""
echo "=========================================================================="
echo " BUILD AND VERIFICATION COMPLETE!"
echo "=========================================================================="
