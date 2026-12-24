#!/bin/sh
# Builds the shared Kotlin core and hands it to Xcode. Xcode does not know the settings of the shell, so the
# usual places of a JDK and of the Android SDK, which Gradle needs even for iOS, are tried.
set -e
if [ -z "$JAVA_HOME" ]; then
    for candidate in "$(/usr/libexec/java_home 2>/dev/null)" /opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
        "/Applications/Android Studio.app/Contents/jbr/Contents/Home"; do
        if [ -x "$candidate/bin/java" ]; then export JAVA_HOME="$candidate"; break; fi
    done
fi
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
cd "$(dirname "$0")/.."
./gradlew :core:embedSwiftExportForXcode
