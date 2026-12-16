#!/usr/bin/env bash
# Builds salmon_origin-<version>.jar without ForgeGradle.
# The Java code only uses Forge and Apoli APIs that keep their names in a real game,
# so it is compiled against the small stand-in classes in stubs/ (they are NOT packaged).
set -euo pipefail
cd "$(dirname "$0")"
VERSION=$(grep -m1 '^version' src/main/resources/META-INF/mods.toml | cut -d'"' -f2)
rm -rf out && mkdir -p out/stubs out/jar dist
javac --release 17 -d out/stubs $(find stubs -name '*.java')
javac --release 17 -cp out/stubs -d out/jar $(find src/main/java -name '*.java')
cp -r src/main/resources/. out/jar/
(cd out/jar && zip -qr "../../dist/salmon_origin-$VERSION.jar" .)
rm -rf out
echo "Built dist/salmon_origin-$VERSION.jar"
