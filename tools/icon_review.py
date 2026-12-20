"""Build an offline, read-only review of two committed icon catalogs."""
import argparse
import base64
from collections import Counter
from html import escape
from io import BytesIO
import json
from pathlib import Path
import subprocess

from PIL import Image, ImageDraw

LABELS = {"added": "新增", "updated": "重绘", "removed": "删除", "metadata": "仅映射或资料"}
BACKGROUNDS = {"light": "#f3f5f8", "dark": "#1b2029"}


def git(*args):
    return subprocess.check_output(["git", *args])


def tree(ref):
    # Compare Git blobs, never follow working-tree symlinks or execute PR assets.
    commit = git("rev-parse", "--verify", "--end-of-options", ref + "^{commit}").decode().strip()
    files = {}
    for item in git("ls-tree", "-rz", commit, "--", "icons/png", "icons/mappings").split(b"\0"):
        if not item:
            continue
        meta, path = item.split(b"\t", 1)
        path = Path(path.decode())
        if path.parent == Path("icons/png") and path.suffix == ".png":
            field = "png"
        elif path.parent == Path("icons/mappings") and path.suffix == ".json":
            field = "json"
        else:
            continue
        files.setdefault(path.stem, {})[field] = meta.split()[2].decode()
    return files


def blob(oid):
    return git("cat-file", "blob", oid)


def changes(before, after):
    icons = {kind: [] for kind in LABELS}
    owners = [{}, {}]
    for key in sorted(before.keys() | after.keys()):
        old, new = before.get(key, {}), after.get(key, {})
        if old == new:
            continue
        if old.get("png") == new.get("png"):
            kind = "metadata"
        elif "png" not in new:
            kind = "removed"
        elif "png" not in old:
            kind = "added"
        else:
            kind = "updated"
        icons[kind].append(key)
        for entry, index in zip((old, new), owners):
            if "json" in entry:
                for component in json.loads(blob(entry["json"]))["components"]:
                    index[component] = key
    left, right = owners
    mappings = [(c, left.get(c), right.get(c)) for c in sorted(left.keys() | right.keys())
                if left.get(c) != right.get(c)]
    return icons, mappings


def artwork(entry):
    if "png" not in entry:
        return None
    with Image.open(BytesIO(blob(entry["png"])), formats=["PNG"]) as im:
        if max(im.size) > 2048:
            raise ValueError("Unexpectedly large icon")
        return im.convert("RGBA")


def figure(image, label):
    if image is None:
        return ""
    data = BytesIO()
    image.save(data, "PNG")
    uri = base64.b64encode(data.getvalue()).decode()
    return (f'<figure><img loading="lazy" alt="{label}" src="data:image/png;base64,{uri}">'
            f'<figcaption>{label}</figcaption></figure>')


def sheets(items, directory, page):
    # Bound image memory even when reviewing a whole catalog import.
    for theme, background in BACKGROUNDS.items():
        sheet = Image.new("RGB", (1200, ((len(items) + 3) // 4) * 184), background)
        draw = ImageDraw.Draw(sheet)
        ink = "#21304a" if theme == "light" else "#e1e8f4"
        for i, (name, kind, old, new) in enumerate(items):
            x, y = i % 4 * 300 + 150, i // 4 * 184
            if kind == "updated":
                positions = [(-66, old), (66, new)]
                draw.text((x, y + 64), ">", ink, anchor="mm", font_size=18)
            else:
                positions = [(0, new or old)]
            for dx, image in positions:
                if image is not None:
                    icon = image.resize((104, 104), Image.Resampling.LANCZOS)
                    sheet.paste(icon, (x + dx - 52, y + 12), icon)
            draw.text((x, y + 134), name, ink, anchor="mm", font_size=max(9, min(16, 440 // len(name))))
            draw.text((x, y + 157), kind.upper(), "#868fa1", anchor="mm", font_size=12)
        sheet.save(directory / f"{theme}-{page:02}.png")


def report(base, head, directory):
    before, after = tree(base), tree(head)
    icons, mappings = changes(before, after)
    counts = Counter("新增" if not old else "删除" if not new else "迁移" for _, old, new in mappings)
    stats = " · ".join(f"{label} {len(icons[k])}" for k, label in LABELS.items())
    components = " · ".join(f"{k} {counts[k]}" for k in ("新增", "删除", "迁移"))
    print(f"## 图标变更\n\n{stats}\n\n启动入口　{components}\n\n下载 `icon-review`，打开 `index.html` 查看详情。")
    directory.mkdir(parents=True, exist_ok=True)
    with (directory / "index.html").open("w", encoding="utf-8") as html:
        html.write(Path(__file__).with_name("icon_review.html").read_text(encoding="utf-8"))
        html.write(f"<p>{stats}</p><p>启动入口　{components}</p></header>")
        if icons["removed"] or counts["删除"]:
            html.write('<p class="warning">有图标或启动入口被删除，请核对下方明细和原有桌面适配。</p>')
        items, page = [], 1
        for kind, keys in icons.items():
            if not keys:
                continue
            html.write(f'<h2>{LABELS[kind]} · {len(keys)}</h2><section>')
            for name in keys:
                old, new = (artwork(t.get(name, {})) for t in (before, after))
                html.write(f'<article><b>{escape(name)}</b><div>')
                if kind == "metadata":
                    html.write(figure(new, "图案未变"))
                else:
                    html.write(figure(old, "修改前") + figure(new, "修改后"))
                html.write("</div></article>")
                items.append((name, kind, old, new))
                if len(items) == 40:
                    sheets(items, directory, page)
                    items, page = [], page + 1
            html.write("</section>")
        if items:
            sheets(items, directory, page)
        if mappings:
            html.write("<h2>启动入口</h2><table><tr><th>组件</th><th>原图标</th><th>现图标</th></tr>")
            for c, old, new in mappings:
                html.write(f"<tr><td>{escape(c)}</td><td>{escape(old or '—')}</td><td>{escape(new or '—')}</td></tr>")
            html.write("</table>")
        html.write("</body></html>")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base")
    parser.add_argument("head", nargs="?", default="HEAD")
    parser.add_argument("--out", type=Path, default=Path("build/icon-review"))
    args = parser.parse_args()
    report(args.base, args.head, args.out)
