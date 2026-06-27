#!/usr/bin/env bash
# setup_env.sh - Script to download and set up JDK/SDK/Gradle for compiling the Kids Schedule Tracker.
set -e

SDK_DIR="/home/guru/Android/Sdk"
GRADLE_DIR="/home/guru/gradle-8.7"
PROJECT_DIR="/home/guru/workspace/kids-schedule-tracker"

echo "=== Creating Directories ==="
mkdir -p "$SDK_DIR"
mkdir -p "$GRADLE_DIR"

# 1. Download and Extract Android SDK cmdline-tools
if [ ! -d "$SDK_DIR/cmdline-tools/latest" ]; then
    echo "=== Downloading Android Command Line Tools ==="
    wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O /tmp/cmdline-tools.zip
    mkdir -p "$SDK_DIR/cmdline-tools"
    unzip -q /tmp/cmdline-tools.zip -d "$SDK_DIR/cmdline-tools"
    mv "$SDK_DIR/cmdline-tools/cmdline-tools" "$SDK_DIR/cmdline-tools/latest"
    rm -f /tmp/cmdline-tools.zip
    echo "Android Command Line Tools downloaded."
fi

# 2. Install platforms and build-tools
echo "=== Installing Android SDK Platforms and Build Tools ==="
# Accept licenses
yes | "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" --licenses
# Install Platform 34 and Build Tools 34.0.0
"$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" "platforms;android-34" "build-tools;34.0.0" "platform-tools"

# 3. Download Gradle 8.7
if [ ! -d "$GRADLE_DIR/bin" ]; then
    echo "=== Downloading Gradle 8.7 ==="
    wget -q https://services.gradle.org/distributions/gradle-8.7-bin.zip -O /tmp/gradle.zip
    unzip -q /tmp/gradle.zip -d /home/guru
    rm -f /tmp/gradle.zip
    echo "Gradle downloaded."
fi

# 4. Generate local.properties
echo "=== Configuring project ==="
echo "sdk.dir=$SDK_DIR" > "$PROJECT_DIR/local.properties"

echo "=== Verifying Installations ==="
"$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$SDK_DIR" --list_installed
"$GRADLE_DIR/bin/gradle" -v

echo "=== Generating Gradle Wrapper ==="
"$GRADLE_DIR/bin/gradle" wrapper --gradle-version 8.7 --distribution-type bin

echo "=== Build environment setup completed successfully ==="
