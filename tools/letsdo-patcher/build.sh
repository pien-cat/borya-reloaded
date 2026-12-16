#!/bin/bash
# Сборка letsdo-26.3-patcher.jar: компиляция, патчи из upstream-jars/ и jars/, упаковка.
set -euo pipefail
cd "$(dirname "$0")"
JH=${JH:-$HOME/.tlauncher/mojang_jre/java-runtime-epsilon/linux/java-runtime-epsilon/bin}
R=..
rm -rf build && mkdir -p build/classes/patches
"$JH/javac" --release 17 -encoding UTF-8 -d build/classes src/LetsDoPatcher.java
: > build/classes/patches/list.txt
while read -r id src url dst; do
  [ -z "$id" ] && continue
  nice -n 19 "$JH/java" -Xmx2g -cp build/classes LetsDoPatcher make "$id" "$R/upstream-jars/$src" "$url" "$R/jars/$dst" "build/classes/patches/$id.bin"
  echo "$id" >> build/classes/patches/list.txt
done < mods.txt
cp LICENSE build/classes/LICENSE-patcher.txt
printf 'Main-Class: LetsDoPatcher\n' > build/manifest.txt
"$JH/jar" --create --file build/letsdo-26.3-patcher.jar --manifest build/manifest.txt -C build/classes .
ls -la build/letsdo-26.3-patcher.jar
