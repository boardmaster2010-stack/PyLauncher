#!/bin/sh
# PyLauncher Gradle Wrapper
# Nutzt system gradle falls wrapper JAR nicht vorhanden

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
WRAPPER_JAR="$SCRIPT_DIR/gradle/wrapper/gradle-wrapper.jar"

if [ -f "$WRAPPER_JAR" ] && [ "$(wc -c < "$WRAPPER_JAR")" -gt 1000 ]; then
    # Echter Wrapper
    exec java $JAVA_OPTS \
        -classpath "$WRAPPER_JAR" \
        org.gradle.wrapper.GradleWrapperMain "$@"
else
    # Fallback: system gradle
    exec gradle "$@"
fi
