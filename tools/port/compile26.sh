#!/usr/bin/env bash
# Компиляция порта против 26.3. Каждая сессия — своя папка вывода:
#   OUT=${WORK:-$(cd "$(dirname "$0")/../.." && pwd)/work}/port26-<имя> tools/port/compile26.sh
# SRC по умолчанию — src/main/java той копии, откуда запущен скрипт.
# Пишет $OUT/javac.log; правки по нему — python3 -I tools/port/errfix26.py $OUT/javac.log
set -e
export LC_ALL=C.UTF-8
HERE="$(cd "$(dirname "$0")/../.." && pwd)"
SRC="${SRC:-$HERE/src/main/java}"
BASE=${WORK:-$(cd "$(dirname "$0")/../.." && pwd)/work}/port26
OUT="${OUT:-$BASE}"
JH="${JH:-$HOME/.tlauncher/mojang_jre/java-runtime-epsilon/linux/java-runtime-epsilon/bin}"
mkdir -p "$OUT"
find "$SRC" -name '*.java' > "$OUT/files.txt"
rm -rf "$OUT/cls" && mkdir "$OUT/cls"
cd "$BASE"   # cp.txt с относительными путями
$JH/javac --release 25 -encoding UTF-8 -proc:none -nowarn -Xmaxerrs 100000 -cp "$(cat cp.txt)" -d "$OUT/cls" @"$OUT/files.txt" > "$OUT/javac.log" 2>&1 || true
echo "ошибок $(grep -c 'error:' "$OUT/javac.log"), файлов $(grep 'error:' "$OUT/javac.log" | cut -d: -f1 | sort -u | wc -l)"
