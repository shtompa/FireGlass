#!/bin/bash
set -e
DIR="$(cd "$(dirname "$0")" && pwd)"
echo "=== Building FireGlass for Fire OS 5 (API 22) ==="

JAVA_HOME="$DIR/bin/tools/jdk-17/Contents/Home"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$DIR/bin/tools/android-sdk/build-tools/33.0.2:$PATH"
JAVAC="$JAVA_HOME/bin/javac"
KEYTOOL="$JAVA_HOME/bin/keytool"
JAR="$JAVA_HOME/bin/jar"
BUILD_TOOLS="$DIR/bin/tools/android-sdk/build-tools/33.0.2"
AAPT2="$BUILD_TOOLS/aapt2"
D8="$BUILD_TOOLS/d8"
ZIPALIGN="$BUILD_TOOLS/zipalign"
APKSIGNER="$BUILD_TOOLS/apksigner"
ANDROID_JAR="$DIR/bin/tools/android-sdk/platforms/android-28/android.jar"
LIBS_DIR="$DIR/bin/tools/libs"

rm -rf build
mkdir -p build/compiled_res build/gen build/obj build/apk

echo "[1/6] Compiling resources with aapt2..."
$AAPT2 compile --dir launcher/src/main/res -o build/compiled_res/

if [ -d "$LIBS_DIR/res" ]; then
    $AAPT2 compile --dir "$LIBS_DIR/res" -o build/compiled_res/
fi

echo "[2/6] Linking resources & generating R.java..."
FLAT_FILES=$(find build/compiled_res -name "*.flat")
$AAPT2 link -I "$ANDROID_JAR" \
    --min-sdk-version 22 \
    --target-sdk-version 28 \
    --version-code 1 \
    --version-name "1.0" \
    --manifest launcher/src/main/AndroidManifest.xml \
    --java build/gen \
    --extra-packages androidx.recyclerview:androidx.core:androidx.customview \
    -A launcher/src/main/assets \
    -o build/apk/base.apk \
    --auto-add-overlay \
    $FLAT_FILES

echo "[3/6] Compiling Java source files with javac..."
JAR_LIBS=$(find "$LIBS_DIR" -name "*.jar" | paste -sd ":" -)
CP="$ANDROID_JAR:$JAR_LIBS"
JAVA_FILES=$(find build/gen launcher/src/main/java -name "*.java")
$JAVAC -source 1.8 -target 1.8 \
    -cp "$CP" \
    -d build/obj \
    $JAVA_FILES

echo "[4/6] Optimizing, shrinking & desugaring bytecode with R8 (ProGuard)..."
CLASS_FILES=$(find build/obj -name "*.class")
ALL_JARS=$(find "$LIBS_DIR" -name "*.jar")
$JAVA_HOME/bin/java -cp "$BUILD_TOOLS/lib/d8.jar" com.android.tools.r8.R8 \
    --release \
    --min-api 22 \
    --output build/apk/ \
    --lib "$ANDROID_JAR" \
    --pg-conf launcher/proguard-rules.pro \
    --pg-map-output build/mapping.txt \
    $CLASS_FILES \
    $ALL_JARS

echo "[5/6] Packaging DEX and aligning APK..."
cd build/apk
$JAR uf base.apk classes.dex
cd "$DIR"

$ZIPALIGN -f -p 4 build/apk/base.apk bin/fireglass-aligned.apk

echo "[6/6] Signing APK with apksigner..."
KEYSTORE="bin/fireglass.keystore"
if [ ! -f "$KEYSTORE" ]; then
    $KEYTOOL -genkeypair -v \
        -keystore "$KEYSTORE" \
        -alias fireglass \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -storepass fireglass \
        -keypass fireglass \
        -dname "CN=FireGlass, OU=FireTV, O=FireTV, C=US"
fi

$APKSIGNER sign \
    --ks "$KEYSTORE" \
    --ks-pass pass:fireglass \
    --out bin/fireglass-v1.0.apk \
    bin/fireglass-aligned.apk

$APKSIGNER verify bin/fireglass-v1.0.apk
echo "=== FireGlass built and signed successfully: bin/fireglass-v1.0.apk ==="
ls -lh bin/fireglass-v1.0.apk
