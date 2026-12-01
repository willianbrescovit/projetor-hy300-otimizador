#!/usr/bin/env bash
# Linux: JDK 17, Android SDK Platform 32 e Build Tools 34.0.0.
set -euo pipefail
cd "$(dirname "$0")"
ROOT=$PWD
SDK=${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}
: "${SDK:?Defina ANDROID_SDK_ROOT para seu Android SDK}"
TOOLS="$SDK/build-tools/34.0.0"
ANDROID="$SDK/platforms/android-32/android.jar"
mkdir -p out/deps
ZXING="$ROOT/out/deps/zxing-3.5.3.jar"
if [ ! -f "$ZXING" ]; then
 curl -fL https://repo.maven.apache.org/maven2/com/google/zxing/core/3.5.3/core-3.5.3.jar -o "$ZXING"
fi
printf '%s  %s\n' 8d8064c1636fdaef7189dd9055c7d59950a8940a12f2293956446ec3c109fd82 "$ZXING" | sha256sum --check
build(){
 local project=$1 output=$2
 mkdir -p "$project/out/gen" "$project/out/classes"
 # Remove somente artefatos Java antigos deste diretório de build.
 find "$project/out/classes" -type f -name '*.class' -delete
 find "$project/out/gen" -type f -name R.java -delete
 "$TOOLS/aapt" package -f -m -J "$project/out/gen" -M "$project/AndroidManifest.xml" -S "$project/res" -I "$ANDROID" -F "$project/out/base.apk"
 find "$project/src" "$project/out/gen" -name '*.java' > "$project/out/sources.txt"
 javac --release 8 -encoding UTF-8 -cp "$ANDROID:$ZXING" -d "$project/out/classes" @"$project/out/sources.txt"
 find "$project/out/classes" -name '*.class' > "$project/out/classes.txt"
 local extra=();if [ "$project" != "$ROOT" ];then extra=("$ZXING");fi
 java -cp "$TOOLS/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib "$ANDROID" --output "$project/out" @"$project/out/classes.txt" "${extra[@]}"
 cp "$project/out/base.apk" "$project/out/unsigned.apk"
 (cd "$project/out" && "$TOOLS/aapt" add unsigned.apk classes.dex)
 "$TOOLS/zipalign" -f 4 "$project/out/unsigned.apk" "$ROOT/out/$output-aligned.apk"
 if [ -n "${HY300_KEYSTORE:-}" ]; then
  : "${HY300_KEYSTORE_PASSWORD_FILE:?Defina o arquivo local da senha da chave}"
  java -jar "$TOOLS/lib/apksigner.jar" sign --ks "$HY300_KEYSTORE" --ks-key-alias "${HY300_KEY_ALIAS:-controle}" --ks-pass "file:$HY300_KEYSTORE_PASSWORD_FILE" --out "$ROOT/out/$output.apk" "$ROOT/out/$output-aligned.apk"
  java -jar "$TOOLS/lib/apksigner.jar" verify "$ROOT/out/$output.apk"
 fi
}
build "$ROOT" controle-servico-hy300
build "$ROOT/painel" controle-hy300
if [ -n "${HY300_KEYSTORE:-}" ];then echo 'Dois APKs assinados em out/.';else echo 'Dois APKs alinhados em out/. Assine AMBOS com a mesma chave antes de instalar.';fi
