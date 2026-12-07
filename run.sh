#!/usr/bin/env bash
# Catch The Challenge: Launcher Script
# Automatically ensures _JAVA_AWT_WM_NONREPARENTING=1 and display routing for Wayland/X11

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

export _JAVA_AWT_WM_NONREPARENTING=1
export AWT_TOOLKIT=XToolkit
export DISPLAY="${DISPLAY:-:1}"
export WAYLAND_DISPLAY="${WAYLAND_DISPLAY:-wayland-1}"
export XDG_RUNTIME_DIR="${XDG_RUNTIME_DIR:-/run/user/1000}"

# Auto-start X11 bridge for Wayland compositors (e.g. Niri) if needed
if [ ! -e "/tmp/.X11-unix/X1" ] && [ -n "$WAYLAND_DISPLAY" ]; then
    if command -v xwayland-satellite >/dev/null 2>&1; then
        xwayland-satellite :1 >/dev/null 2>&1 &
        sleep 0.4
    elif [ -x "$HOME/.gemini/antigravity-cli/bin/xwayland-satellite" ]; then
        "$HOME/.gemini/antigravity-cli/bin/xwayland-satellite" :1 >/dev/null 2>&1 &
        sleep 0.4
    fi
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

echo "=========================================================================="
echo " Starting Catch The Challenge: Cognitive Skills & Brain Training Game..."
echo " SIMATS Engineering — Course: CSA0921 Programming in Java — Capstone Team 5"
echo " Runtime: $("$JAVA_CMD" -version 2>&1 | head -n 1)"
echo "=========================================================================="

if [ "$1" = "--swing" ]; then
    shift
    exec "$JAVA_CMD" -cp bin ui.App "$@"
elif [ -f "CatchTheChallenge.jar" ]; then
    exec "$JAVA_CMD" -jar CatchTheChallenge.jar "$@"
else
    exec "$JAVA_CMD" -cp bin web.WebApp "$@"
fi
