#!/bin/bash
set -e
DIR="$(cd "$(dirname "$0")" && pwd)"
TOOLS="$DIR/tools"
mkdir -p "$TOOLS"
cd "$TOOLS"

echo "=== Setting up FireGlass portable build environment ==="

# 1. Portable JDK 17 for macOS arm64
if [ ! -d "jdk-17" ] || [ ! -x "jdk-17/Contents/Home/bin/javac" ]; then
    echo "[1/3] Downloading portable OpenJDK 17 for Apple Silicon..."
    curl -L -o jdk17.tar.gz https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.21%2B9/OpenJDK17U-jdk_aarch64_mac_hotspot_17.0.21_9.tar.gz
    rm -rf jdk-17
    mkdir -p jdk-17
    tar -xzf jdk17.tar.gz -C jdk-17 --strip-components 1
    rm jdk17.tar.gz
    echo "JDK 17 installed to $TOOLS/jdk-17"
fi

# 2. Android SDK Build-Tools 33.0.2
if [ ! -d "android-sdk/build-tools/33.0.2" ] || [ ! -x "android-sdk/build-tools/33.0.2/aapt2" ]; then
    echo "[2/3] Downloading Android SDK build-tools 33.0.2..."
    mkdir -p android-sdk/build-tools/33.0.2
    curl -L -o build-tools.zip https://dl.google.com/android/repository/build-tools_r33.0.2-macosx.zip
    unzip -q -o build-tools.zip -d android-sdk/build-tools/
    # If unzipped into android-13 folder, normalize path
    if [ -d "android-sdk/build-tools/android-13" ]; then
        cp -R android-sdk/build-tools/android-13/* android-sdk/build-tools/33.0.2/
        rm -rf android-sdk/build-tools/android-13
    fi
    chmod +x android-sdk/build-tools/33.0.2/* 2>/dev/null || true
    rm build-tools.zip
    echo "Build-tools installed to $TOOLS/android-sdk/build-tools/33.0.2"
fi

# 3. Android Platform 28 android.jar
if [ ! -f "android-sdk/platforms/android-28/android.jar" ]; then
    echo "[3/3] Downloading Android platform 28 (android.jar)..."
    mkdir -p android-sdk/platforms
    curl -L -o platform-28.zip https://dl.google.com/android/repository/platform-28_r06.zip
    unzip -q -o platform-28.zip -d android-sdk/platforms/
    rm platform-28.zip
    echo "Platform 28 installed to $TOOLS/android-sdk/platforms/android-28"
fi

echo "=== Portable build environment successfully verified! ==="
