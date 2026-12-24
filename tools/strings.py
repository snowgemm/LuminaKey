#!/usr/bin/env python3
"""Rewrite user-facing Vietnamese text without an AI touching the code.

  python tools/strings.py extract            -> docs/strings/source.json   (send to the copywriter)
  python tools/strings.py apply FILE [--dry-run]   FILE = {"id": "new text", ...}; bad entries are skipped and listed

Every Kotlin template ($name or ${...}) appears as {1}, {2}... and must survive unchanged. Matching is by original
text, so moving code between files is fine. Text already rewritten or deleted is reported, never guessed.
"""
import glob, hashlib, json, pathlib, re, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/main/java/com/example"
FILES = ["ui/**/*.kt", "data/KeyboardPrefs.kt", "data/Models.kt", "data/AuthManager.kt", "data/UpdateChecker.kt",
         "data/AppUpdateDownloader.kt", "data/KeyboardRepository.kt", "data/ClipboardImageStore.kt",
         "data/CustomFontStore.kt", "viewmodel/*.kt", "ime/*.kt", "voice/*.kt"]
VN = re.compile(r"[àáảãạăắằẳẵặâấầẩẫậđèéẻẽẹêếềểễệìíỉĩịòóỏõọôốồổỗộơớờởỡợùúủũụưứừửữựỳýỷỹỵ]", re.I)
UI = re.compile(r"(\btext\s*=|\blabel\s*=|\btitle\s*=|subtitle\s*=|placeholder|contentDescription|Text\(|Header\(|_snackbar|showStatus|message|name\s*=|description\s*=|^\s*[A-Z][A-Z_0-9]+\()", re.I)
SKIP = re.compile(r"testTag|Regex\(|startsWith|endsWith|\.contains\(|setOf\(|keywords|getString\(|KEY_|Log\.|\bprompt\b|require\(false")
OUT = ROOT / "docs/strings/source.json"


def literals(t):
    """Yield (start, end, parts) for each normal string; parts = [text | (raw_template, inner_offset)]"""
    i, n = 0, len(t)
    def string(i):                       # t[i] == '"'
        s, parts, buf = i, [], ""; i += 1
        while i < n and t[i] != '"':
            if t[i] == "\\": buf += t[i:i+2]; i += 2; continue
            if t[i] == "\n": return i, None
            if t[i] == "$" and i + 1 < n and (t[i+1] == "{" or t[i+1].isalpha() or t[i+1] == "_"):
                if buf: parts.append(buf); buf = ""
                if t[i+1] == "{":
                    j, d = i + 2, 1
                    while d:
                        if t[j] == '"':
                            k, _ = string(j); j = k; continue
                        d += (t[j] == "{") - (t[j] == "}"); j += 1
                else:
                    j = i + 1
                    while j < n and (t[j].isalnum() or t[j] == "_"): j += 1
                parts.append((t[i:j], i)); i = j; continue
            buf += t[i]; i += 1
        if buf: parts.append(buf)
        found.append((s, i + 1, parts)); return i + 1, parts
    found = []
    while i < n:
        if t.startswith("//", i): i = t.find("\n", i); i = n if i < 0 else i
        elif t.startswith("/*", i): i = t.index("*/", i) + 2
        elif t.startswith('"""', i): i = t.index('"""', i + 3) + 3
        elif t[i] == "'": i += 4 if t[i+1] == "\\" and t[i+2] != "u" else (8 if t[i+1] == "\\" else 3)
        elif t[i] == '"': i, _ = string(i)
        else: i += 1
    return sorted(found)


def shown(parts):
    out, k = "", 0
    for p in parts:
        if isinstance(p, tuple): k += 1; out += "{%d}" % k
        else: out += p
    return out


def entries():
    for pat in FILES:
        for f in sorted(glob.glob(str(SRC / pat), recursive=True)):
            t = pathlib.Path(f).read_text(encoding="utf-8")
            cut = t.find("object DefaultVietnameseShortcuts")      # user content, not interface text
            for s, e, parts in literals(t):
                if cut >= 0 and s > cut: continue
                ls = t.rfind("\n", 0, s) + 1; line = t[ls:t.find("\n", e)]
                txt = shown(parts); bare = re.sub(r"\{\d+\}", "", txt)
                if re.fullmatch(r"[a-z]+[A-Z]\w*", bare): continue                       # stored JSON keys
                if "voice" in f and not bare[:1].isupper(): continue                    # spoken commands
                if SKIP.search(line) or not re.search(r"[^\W\d_]{2}", bare): continue
                if not (VN.search(bare) or (UI.search(line) and re.search(r"[A-Z].*[a-z]", bare) and "." not in bare.strip(".… "))): continue
                yield f, s, e, parts, txt, line.strip()


def key(txt): return hashlib.sha1(txt.encode()).hexdigest()[:6]


def main():
    cmd = sys.argv[1] if len(sys.argv) > 1 else ""
    if cmd == "extract":
        d = {}
        for f, s, e, parts, txt, line in entries():
            d.setdefault(key(txt), {"where": pathlib.Path(f).stem, "text": txt})
        OUT.parent.mkdir(parents=True, exist_ok=True)
        rows = [json.dumps({"id": k, **v}, ensure_ascii=False) for k, v in d.items()]
        OUT.write_text("[\n" + ",\n".join(rows) + "\n]\n", encoding="utf-8")
        print(len(rows), "strings ->", OUT.relative_to(ROOT))
    elif cmd == "apply":
        raw = pathlib.Path(sys.argv[2]).read_text(encoding="utf-8-sig")
        new = {}
        for m in re.finditer(r"[\[{].*[\]}]", re.sub(r"```\w*", "", raw), re.S):
            o = json.loads(m[0]); new.update(o if isinstance(o, dict) else {r["id"]: r.get("new", r["text"]) for r in o})
        bad, done, edits = {}, set(), {}
        for f, s, e, parts, txt, line in entries():
            k = key(txt)
            if k not in new: continue
            v = new[k]
            v = re.sub(r'(?<!\\)"', r'\\"', v.replace("\n", "\\n"))
            if sorted(re.findall(r"\{\d+\}", v)) != sorted(re.findall(r"\{\d+\}", txt)): bad[k] = "placeholder changed"; continue
            if re.search(r"(?<!\\)\$", v) or not v.strip(): bad[k] = "has $ or is empty"; continue
            done.add(k)
            if v != txt: edits.setdefault(f, []).append((s, e, parts, v))
        n = 0
        for f, es in edits.items():
            t = pathlib.Path(f).read_text(encoding="utf-8")
            spans = {(s, e): (parts, v) for s, e, parts, v in es}
            def render(a, b):            # rebuild t[a:b], nested strings included
                out, i = "", a
                for (s, e) in sorted(spans):
                    if s < i or e > b or (s == a and e == b): continue
                    out += t[i:s] + one(s, e); i = e
                return out + t[i:b]
            def one(s, e):
                parts, v = spans[(s, e)]
                tm = [render(p[1], p[1] + len(p[0])) for p in parts if isinstance(p, tuple)]
                return '"' + re.sub(r"\{(\d+)\}", lambda m: brace(tm[int(m[1]) - 1], v, m.end()), v) + '"'
            def brace(x, v, end):        # $name followed by a letter would change meaning
                return "${" + x[1:] + "}" if x[1] != "{" and end < len(v) and (v[end].isalnum() or v[end] == "_") else x
            r = render(0, len(t)); n += len(es)
            if "--dry-run" not in sys.argv: pathlib.Path(f).write_text(r, encoding="utf-8", newline="\n")
        print(f"changed {n} places in {len(edits)} files; {len(done)}/{len(new)} ids matched")
        for k, why in bad.items(): print("skipped", k, why)
        miss = [k for k in new if k not in done and k not in bad]
        if miss: print("not found (text already changed or removed):", " ".join(miss))
    else:
        print(__doc__)


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8"); main()
