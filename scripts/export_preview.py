"""Export an offline launcher preview, including artwork, fonts, scripts and asset notices."""
from base64 import b64encode
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
TYPES = {".otf": "font/otf", ".ttf": "font/ttf", ".webp": "image/webp", ".png": "image/png"}


def data_uri(path):
    asset = ROOT / path
    data = b64encode(asset.read_bytes()).decode("ascii")
    return f"data:{TYPES[asset.suffix]};base64,{data}"


def embed_urls(css):
    # Only rewrite actual file references. Leave SVG paint servers such as url(#sun) alone.
    return re.sub(r"""url\(\s*["']?([^()"'#]+?\.(?:otf|ttf|webp|png))["']?\s*\)""",
                  lambda match: f'url("{data_uri(match[1])}")', css)


def main():
    html = (ROOT / "index.html").read_text()
    styles = (ROOT / "shared-type.css").read_text()
    html = html.replace('<link rel="stylesheet" href="shared-type.css">', f'<style>{styles}</style>')
    html = embed_urls(html)
    html = html.replace('src="assets/nemesis-manager.png"', f'src="{data_uri("assets/nemesis-manager.png")}"')
    html = html.replace('<script src="launcher.js"></script>', "<script>" + (ROOT / "launcher.js").read_text() + "</script>")
    for path in ("android-launcher/assets/Pretendard-OFL.txt", "android-launcher/assets/Barlow-OFL.txt",
                 "assets/NEMESIS-icon-source.txt", "assets/NEMESIS-LICENSE.txt"):
        notice = (ROOT / path).read_text()
        html = html.replace("</html>", f'<script type="text/plain" data-notice="{Path(path).name}">\n{notice}\n</script></html>')
    (ROOT / "preview/gen5w-home.html").write_text(html)


if __name__ == "__main__":
    main()
