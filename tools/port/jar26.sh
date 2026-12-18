#!/usr/bin/env bash
# Сборка jar Бори под 26.3 (без Loom): javac против 26.3 → классы + ресурсы → jar.
#   tools/port/jar26.sh            — собрать в work/port26-jar/mcfriend-26.3.jar
#   INSTALL=1 tools/port/jar26.sh  — и положить в ~/.minecraft/mods (старый mcfriend*.jar уходит в mods-off/)
# Пока в дереве есть ошибки javac, jar не собирается: битые классы в игру не кладём.
set -e
export LC_ALL=C.UTF-8
HERE="$(cd "$(dirname "$0")/../.." && pwd)"
OUT="${OUT:-${WORK:-$(cd "$(dirname "$0")/../.." && pwd)/work}/port26-jar}"
JH="${JH:-$HOME/.tlauncher/mojang_jre/java-runtime-epsilon/linux/java-runtime-epsilon/bin}"
MODS="${MODS:-$HOME/.minecraft/mods}"
OUT="$OUT" "$HERE/tools/port/compile26.sh"
n=$(grep -c 'error:' "$OUT/javac.log" || true)
if [ "$n" != 0 ]; then
  echo "jar не собран: ошибок javac $n (см. $OUT/javac.log)"; exit 1
fi
# Строгая проверка: javac против настоящего jar игры (не «open»): закрытые поля и методы игры. Открытая сборка
# их пропускает, а в игре — IllegalAccessError (12.12: ServerPlayer.server в Обращение уронил сервер).
# MenuScreens/MenuType открывает access widener Fabric API — их не считаем.
S="$OUT/strict"; rm -rf "$S" && mkdir -p "$S/cls"
sed 's#^client-26.3-open.jar#client-26.3.jar#' ${WORK:-$(cd "$(dirname "$0")/../.." && pwd)/work}/port26/cp.txt > "$S/cp.txt"
(cd ${WORK:-$(cd "$(dirname "$0")/../.." && pwd)/work}/port26 && LC_ALL=C.UTF-8 "$JH/javac" --release 25 -encoding UTF-8 -proc:none -nowarn -Xmaxerrs 100000 -cp "$(cat "$S/cp.txt")" -d "$S/cls" @"$OUT/files.txt" > "$S/javac.log" 2>&1 || true)
z=$(grep 'error:' "$S/javac.log" | grep -vE 'in (MenuScreens|MenuType)$' || true)
if [ -n "$z" ]; then echo "$z"; echo "jar не собран: закрытое в игре (см. $S/javac.log)"; exit 1; fi
rm -rf "$OUT/jar" && mkdir -p "$OUT/jar"
cp -r "$OUT/cls/." "$OUT/jar/"
cp -r "$HERE/src/main/resources/." "$HERE/LICENSE.md" "$HERE/LICENSES" "$OUT/jar/"
ver=$(python3 -c "import json;print(json.load(open('$HERE/src/main/resources/fabric.mod.json'))['version'])")
JAR="$OUT/mcfriend-$ver-26.3.jar"
rm -f "$JAR"
(cd "$OUT/jar" && "$JH/jar" --create --file "$JAR" .)
echo "собран: $JAR ($(du -h "$JAR" | cut -f1))"
# каждый селектор миксина должен находить метод-цель, иначе игра упадёт на старте
JH="${JH:-$HOME/.tlauncher/mojang_jre/java-runtime-epsilon/linux/java-runtime-epsilon/bin}"
ASM="$HOME/.minecraft/libraries/org/ow2/asm/asm/9.10.1/asm-9.10.1.jar:$HOME/.minecraft/libraries/org/ow2/asm/asm-tree/9.10.1/asm-tree-9.10.1.jar"
mkdir -p "$OUT/tool" && "$JH/javac" -d "$OUT/tool" -cp "$ASM" "$HERE/tools/port/java/CheckMixins.java"
if ! "$JH/java" -cp "$OUT/tool:$ASM" CheckMixins "$JAR" ${WORK:-$(cd "$(dirname "$0")/../.." && pwd)/work}/port26/client-26.3.jar; then
  echo "jar собран, но миксины битые — не ставлю"; exit 1
fi
if [ "${INSTALL:-0}" = 1 ]; then
  mkdir -p "$MODS/../mods-off"
  for old in "$MODS"/mcfriend*.jar; do [ -e "$old" ] && mv "$old" "$MODS/../mods-off/"; done
  cp "$JAR" "$MODS/"
  echo "поставлен в $MODS"
fi
