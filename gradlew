#!/bin/sh
# Fix for Android aarch64: make libnative-platform.so accessible via LD_PRELOAD
if [ -n "$LIBNATIVE" ]; then
    export LD_PRELOAD="$LIBNATIVE:${LD_PRELOAD:-}"
fi
# Ensure Gradle uses workspace home (not Termux home)
exec java -classpath "$(pwd)/gradle/wrapper/gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain "$@"
