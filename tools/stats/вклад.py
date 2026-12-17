"""Статистика вклада: исходный код DoNila (декомпил беты 1.0.0) против текущего дерева.

python3 -I tools/stats/вклад.py ОРИГИНАЛ_ДЕКОМПИЛ ТЕКУЩИЙ_SRC_JAVA [--json OUT]

Методика:
- оригинал — бета mcfriend-1.0.0 (sha256 b7fbebdf…), переведённая в имена Mojang
  и декомпилированная Vineflower теми же флагами, что и дерево порта (tools/port/regen.py);
- строка «значимая», если после удаления пробелов это не пусто, не одиночная скобка,
  не import/package и не комментарий;
- файлы сопоставляются по пути, при переезде — по имени класса;
- в каждой паре — LCS (difflib) по нормализованным строкам: совпавшие = сохранённые
  строки оригинала, остальные строки оригинала = удалённые/переписанные,
  остальные строки текущего файла = новые/переписанные;
- переименования API Minecraft (1.21.1 → 26.3) считаются переписанными строками:
  отдельно оценивается на дереве 1.21.1 (коммит 8ef1279).

"""
import difflib
import json
import re
import sys
from pathlib import Path

SKIP = re.compile(r"^(import |package |//|/\*|\*|\*/|[{}();]*$|@Override$)")


def norm(text):
    out = []
    for line in text.splitlines():
        s = re.sub(r"\s+", " ", line.strip())
        if s and not SKIP.match(s):
            out.append(s)
    return out


def load(root):
    root = Path(root)
    return {p.relative_to(root).as_posix(): norm(p.read_text(encoding="utf-8", errors="replace"))
            for p in root.rglob("*.java")}


def main(orig_dir, cur_dir, out=None):
    orig, cur = load(orig_dir), load(cur_dir)
    by_name = {}
    for k in orig:
        by_name.setdefault(Path(k).name, []).append(k)
    kept = new = 0
    files = {}
    used = set()
    for k, lines in cur.items():
        o = k if k in orig else next((c for c in by_name.get(Path(k).name, []) if c not in cur), None)
        if o is None:
            new += len(lines)
            files[k] = {"источник": "новый", "строк": len(lines), "сохранено": 0}
            continue
        used.add(o)
        sm = difflib.SequenceMatcher(None, orig[o], lines, autojunk=False)
        same = sum(b.size for b in sm.get_matching_blocks())
        kept += same
        new += len(lines) - same
        files[k] = {"источник": o, "строк": len(lines), "сохранено": same, "в_оригинале": len(orig[o])}
    total_orig = sum(map(len, orig.values()))
    total_cur = sum(map(len, cur.values()))
    gone_files = [k for k in orig if k not in used]
    res = {
        "оригинал_строк": total_orig,
        "оригинал_файлов": len(orig),
        "текущее_строк": total_cur,
        "текущее_файлов": len(cur),
        "сохранено_оригинала": kept,
        "удалено_или_переписано_оригинала": total_orig - kept,
        "новых_или_переписанных": new,
        "доля_оригинала_в_текущем": round(100 * kept / total_cur, 1),
        "доля_нового_в_текущем": round(100 * new / total_cur, 1),
        "доля_оригинала_сохранена": round(100 * kept / total_orig, 1),
        "файлов_оригинала_удалено": len(gone_files),
        "файлов_новых": sum(1 for f in files.values() if f["источник"] == "новый"),
    }
    print(json.dumps(res, ensure_ascii=False, indent=1))
    if out:
        Path(out).write_text(json.dumps({"итог": res, "файлы": files, "удалённые_файлы": gone_files},
                                        ensure_ascii=False, indent=1), encoding="utf-8")


if __name__ == "__main__":
    a = sys.argv[1:]
    j = a.index("--json") if "--json" in a else None
    main(a[0], a[1], a[j + 1] if j is not None else None)
