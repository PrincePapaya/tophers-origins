#!/usr/bin/env bash
# Packages the JSON files into dist/shulk_reborn_origin-<version>.jar
set -euo pipefail
cd "$(dirname "$0")"
VERSION=$(grep -m1 '^version' src/main/resources/META-INF/mods.toml | cut -d'"' -f2)
mkdir -p dist
/c/Windows/System32/tar.exe -a -c -f shulk_reborn.zip -C src/main/resources META-INF data pack.mcmeta
mv -f shulk_reborn.zip "dist/shulk_reborn_origin-$VERSION.jar"
echo "Built dist/shulk_reborn_origin-$VERSION.jar"