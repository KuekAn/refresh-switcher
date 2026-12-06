#!/usr/bin/env bash
# Builds RefreshSwitcher 1.1: original 1.0 classes.dex (untouched) + classes2.dex
# with the new App/KeepAliveService, new manifest, re-signed with keystore/rs.jks.
set -euo pipefail
cd "$(dirname "$0")"
VER=$(grep -o 'versionName="[^"]*"' AndroidManifest.xml | cut -d'"' -f2)
OUT=build/RefreshSwitcher-$VER.apk
T="${ANDROID_TOOLS:-$HOME/.androidtools}"
BT=$T/sdk/build-tools/35.0.0
AJ=$T/sdk/platforms/android-35/android.jar
export JAVA_HOME="$T/jdk-17.0.20.1+1"
J=$JAVA_HOME/bin
rm -rf build && mkdir -p build/classes build/stubs build/dex build/apk

# 1. Resources + manifest (IDs pinned to the 1.0 values the old dex expects)
"$BT/aapt2.exe" compile --dir res -o build/res.zip
"$BT/aapt2.exe" link -I "$AJ" --manifest AndroidManifest.xml --stable-ids stable-ids.txt \
    -o build/base.apk build/res.zip

# 2. Compile new code against stubs of the original Refresh class
"$J/javac.exe" -source 11 -target 11 -nowarn -cp "$(cygpath -w "$AJ")" -d build/stubs stubs/com/refreshswitcher/*.java
"$J/javac.exe" -source 11 -target 11 -nowarn -cp "$(cygpath -w "$AJ");build/stubs" -d build/classes src/com/refreshswitcher/*.java
cmd //c "$(cygpath -w "$BT/d8.bat")" --release --min-api 31 --lib "$(cygpath -w "$AJ")" \
    --classpath "$(cygpath -w build/stubs)" --output "$(cygpath -w build/dex)" \
    $(cd build/classes && find . -name '*.class' | sed 's#^\./#build/classes/#')
mv build/dex/classes.dex build/apk/classes2.dex

# 3. Original code, unchanged
unzip -q -o -j original/refreshswitcher-1.0.apk classes.dex -d build/apk

# 4. Assemble, align, sign
cp build/base.apk build/unsigned.apk
(cd build/apk && "$J/jar.exe" -uf0 ../unsigned.apk classes.dex classes2.dex) 2>/dev/null || \
    (cd build/apk && zip -0 -q ../unsigned.apk classes.dex classes2.dex)
"$BT/zipalign.exe" -f -p 4 build/unsigned.apk build/aligned.apk
if [ ! -f keystore/rs.jks ]; then
  mkdir -p keystore
  "$J/keytool.exe" -genkeypair -keystore keystore/rs.jks -alias rs -keyalg RSA -keysize 3072 \
    -validity 10000 -storepass refreshswitcher -keypass refreshswitcher \
    -dname "CN=Refresh Switcher (personal build)"
fi
cmd //c "$(cygpath -w "$BT/apksigner.bat")" sign --ks "$(cygpath -w keystore/rs.jks)" \
    --ks-pass pass:refreshswitcher --out "$(cygpath -w "$OUT")" \
    "$(cygpath -w build/aligned.apk)"
echo "Built $OUT"
