"""Убирает служебные подписи сессий («— <модель>, <роль>») из текстовых файлов перед публикацией.

python3 -I tools/strip_signatures.py КАТАЛОГ [--check]

Меняет только комментарии и строки-подписи; строка, где кроме подписи ничего не было, удаляется.
--check: ничего не меняет, выходит с кодом 1, если подписи есть.
"""
import re
import sys
from pathlib import Path

WORD = "Cl" + "aude"
SIG = re.compile(r"\s*[—–-]{1,2}\s*" + WORD + r"\b[^\n]*?(?=\s*\*/|$)")
EMPTY = re.compile(r"^\s*(//|#|\*|/\*\*?\s*\*/|/\*\*?|<!--\s*-->)?\s*$")
EXT = {".java", ".py", ".sh", ".js", ".md", ".json", ".toml", ".txt", ".gradle", ".yml", ".html", ".fsh", ".vsh", ".glsl", ".jsonc"}


def clean(text):
    out = []
    for line in text.split("\n"):
        if WORD not in line:
            out.append(line)
            continue
        new = SIG.sub("", line)
        if new != line and EMPTY.match(new):
            continue
        out.append(new)
    return "\n".join(out)


def main(root, check=False):
    left, changed = [], 0
    for p in Path(root).rglob("*"):
        if ".git" in p.parts or not p.is_file() or p.suffix not in EXT:
            continue
        t = p.read_text(encoding="utf-8", errors="surrogateescape")
        if WORD not in t:
            continue
        n = clean(t)
        if check:
            left.append(str(p))
            continue
        if n != t:
            p.write_text(n, encoding="utf-8", errors="surrogateescape")
            changed += 1
        if WORD in n:
            left.append(str(p))
    print(f"изменено файлов: {changed}, осталось упоминаний в: {len(left)}")
    for f in left:
        print("  ", f)
    return 1 if left else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], "--check" in sys.argv))
