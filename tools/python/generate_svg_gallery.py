#!/usr/bin/env python3
"""
Build a self-contained HTML gallery of every SVG in the shared moko-resources images.

Usage: python3 tools/python/generate_svg_gallery.py [output.html]
Default output: build/svg_gallery.html. Files not yet committed are tagged "new".
"""
import base64
import html
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
IMAGES = ROOT / "shared/src/commonMain/moko-resources/images"


def untracked_files() -> set[Path]:
    out = subprocess.run(
        ["git", "ls-files", "--others", "--exclude-standard", "--", str(IMAGES)],
        cwd=ROOT, capture_output=True, text=True, check=False,
    ).stdout
    return {(ROOT / line).resolve() for line in out.splitlines() if line}


def card(svg: Path, new: set[Path]) -> str:
    name = svg.stem
    data = base64.b64encode(svg.read_bytes()).decode("ascii")
    tag = '<span class="new">new</span>' if svg.resolve() in new else ""
    return (
        f'<figure data-name="{html.escape(name.lower())}"{" data-new" if tag else ""}>'
        f'<div class="img"><img alt="{html.escape(name)}" src="data:image/svg+xml;base64,{data}"></div>'
        f"<figcaption>{html.escape(name)}{tag}</figcaption></figure>"
    )


def main() -> None:
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "build/svg_gallery.html"
    new = untracked_files()
    sections = []
    total = 0
    for folder in [IMAGES, *sorted(p for p in IMAGES.rglob("*") if p.is_dir())]:
        svgs = sorted(folder.glob("*.svg"))
        if not svgs:
            continue
        total += len(svgs)
        title = folder.relative_to(IMAGES).as_posix() if folder != IMAGES else "images"
        cards = "\n".join(card(s, new) for s in svgs)
        sections.append(f'<section><h2>{title} <small>({len(svgs)})</small></h2><div class="grid">{cards}</div></section>')

    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(TEMPLATE.replace("{{TOTAL}}", str(total)).replace("{{SECTIONS}}", "\n".join(sections)), encoding="utf-8")
    print(f"{total} SVGs → {out}")


TEMPLATE = """<!DOCTYPE html>
<html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>HuKi SVG resources</title>
<style>
  :root { --bg: #fafafa; --card: #fff; --fg: #222; --muted: #777; --line: #e3e3e3; --size: 72px; }
  body { margin: 0; font: 14px/1.4 -apple-system, system-ui, sans-serif; background: var(--bg); color: var(--fg); }
  header { position: sticky; top: 0; z-index: 1; display: flex; gap: 16px; align-items: center; flex-wrap: wrap;
           padding: 12px 24px; background: var(--card); border-bottom: 1px solid var(--line); }
  header h1 { font-size: 18px; margin: 0 8px 0 0; }
  input[type=search] { padding: 6px 10px; border: 1px solid var(--line); border-radius: 8px; min-width: 220px; }
  label { color: var(--muted); display: flex; gap: 6px; align-items: center; }
  main { padding: 8px 24px 48px; }
  h2 { font-size: 15px; margin: 24px 0 12px; } h2 small { color: var(--muted); font-weight: normal; }
  .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(calc(var(--size) + 64px), 1fr)); gap: 10px; }
  figure { margin: 0; padding: 10px; background: var(--card); border: 1px solid var(--line); border-radius: 10px;
           display: flex; flex-direction: column; align-items: center; gap: 8px; }
  .img { width: var(--size); height: var(--size); display: flex; align-items: center; justify-content: center; }
  .img img { max-width: 100%; max-height: 100%; width: 100%; height: 100%; object-fit: contain; }
  body.checker .img { background: repeating-conic-gradient(#ddd 0 25%, #fff 0 50%) 0 0 / 12px 12px; }
  body.dark { --bg: #121212; --card: #1e1e1e; --fg: #eee; --muted: #999; --line: #333; }
  figcaption { font: 11px ui-monospace, monospace; text-align: center; word-break: break-all; color: var(--muted); }
  .new { margin-left: 4px; padding: 0 5px; border-radius: 6px; background: #2A932C; color: #fff; font-size: 10px; }
  figure[hidden], section[hidden] { display: none; }
</style></head>
<body>
<header>
  <h1>HuKi SVG resources <small id="count">({{TOTAL}})</small></h1>
  <input type="search" id="q" placeholder="Filter by name…" autofocus>
  <label><input type="checkbox" id="onlyNew"> Only new</label>
  <label><input type="checkbox" id="checker"> Checkerboard</label>
  <label><input type="checkbox" id="dark"> Dark</label>
  <label>Size <input type="range" id="size" min="32" max="200" value="72"></label>
</header>
<main>
{{SECTIONS}}
</main>
<script>
  const q = document.getElementById('q'), onlyNew = document.getElementById('onlyNew');
  function filter() {
    const term = q.value.trim().toLowerCase();
    let shown = 0;
    document.querySelectorAll('section').forEach(sec => {
      let any = false;
      sec.querySelectorAll('figure').forEach(f => {
        const ok = f.dataset.name.includes(term) && (!onlyNew.checked || f.hasAttribute('data-new'));
        f.hidden = !ok; if (ok) { any = true; shown++; }
      });
      sec.hidden = !any;
    });
    document.getElementById('count').textContent = `(${shown})`;
  }
  q.addEventListener('input', filter); onlyNew.addEventListener('change', filter);
  document.getElementById('checker').addEventListener('change', e => document.body.classList.toggle('checker', e.target.checked));
  document.getElementById('dark').addEventListener('change', e => document.body.classList.toggle('dark', e.target.checked));
  document.getElementById('size').addEventListener('input', e => document.documentElement.style.setProperty('--size', e.target.value + 'px'));
</script>
</body></html>
"""

if __name__ == "__main__":
    main()
