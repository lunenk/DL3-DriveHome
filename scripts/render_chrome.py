"""Export the Gen5W native background, weather symbols and live control geometry from the preview."""
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
import json
import os
from pathlib import Path
from threading import Thread

from playwright.sync_api import sync_playwright
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
DRAWABLES = ROOT / "android-launcher/res/drawable-nodpi"
LAYOUT = ROOT / "android-launcher/res/raw/face_layout.json"
HERO = ("#greeting", "#clock-menu-trigger", "#clock", "#period", "#date")
SELECTORS = (
    *HERO, "#profile-name", "#projection-button", ".projection .title",
    ".projection .action-copy", "#device-name", "#connection-mode", "#now-playing",
    "#ap-status", "#ap-glyph", "#nemesis-glyph", "#nemesis-button", "#home-button",
    ".weather", "#weather-icon",
    "#temperature", "#weather-label", "#narration",
)
MEASURE = """element => {
    const bounds = element.getBoundingClientRect();
    const style = getComputedStyle(element);
    return {
        x: bounds.x, y: bounds.y, w: bounds.width, h: bounds.height,
        size: style.fontSize, weight: style.fontWeight, color: style.color,
        letterSpacing: style.letterSpacing, lineHeight: style.lineHeight
    };
}"""


class QuietFiles(SimpleHTTPRequestHandler):
    def log_message(self, format, *args):
        pass


def export_wallpapers():
    for key in ("horizon", "bronze-silk", "moonlit-ridge", "forest-glass"):
        source = ROOT / "horizon.webp" if key == "horizon" else ROOT / "assets/wallpapers" / f"{key}.webp"
        name = "wallpaper_" + key.replace("-", "_")
        with Image.open(source) as art:
            for width, suffix in ((1280, ""), (240, "_thumb")):
                size = (width, round(width * 456 / 1280))
                art.resize(size, Image.Resampling.LANCZOS).save(
                    DRAWABLES / (name + suffix + ".webp"), lossless=True, method=4)


def export(page):
    # The actual text and sample values stay in the browser. The APK receives numerical slots and style.
    profile = page.locator("#profile-name")
    profile.wait_for(state="visible")
    geometry = {selector: page.locator(selector).evaluate(MEASURE) for selector in SELECTORS}
    geometry["shortcutInk"] = page.locator("#home-button .glyph").evaluate("""el => {
        const glyph = getComputedStyle(el);
        const manager = getComputedStyle(document.querySelector("#nemesis-glyph"));
        return {color: glyph.stroke, opacity: Number(glyph.opacity), inset: parseFloat(manager.paddingLeft)};
    }""")
    geometry["apPalette"] = page.locator("#ap-status").evaluate("""element => {
        const previous = element.dataset.tone;
        const palette = {};
        for (const tone of ["unknown","error","pending","healthy"]) {
            element.dataset.tone = tone;
            palette[tone] = getComputedStyle(element).color;
        }
        element.dataset.tone = previous;
        return palette;
    }""")
    profile.evaluate("el => el.hidden = true")
    geometry["emptyProfile"] = {selector: page.locator(selector).evaluate(MEASURE) for selector in HERO}
    profile.evaluate("el => el.hidden = false")
    LAYOUT.parent.mkdir(parents=True, exist_ok=True)
    data = json.dumps(geometry, ensure_ascii=False, indent=2)
    LAYOUT.write_text(data + "\n", encoding="utf-8")
    print(data)

    DRAWABLES.mkdir(parents=True, exist_ok=True)
    page.add_style_tag(content="""
        #settings-button, #ap-status, #nemesis-button, .weather-art, #greeting, #profile-name, .time, #date,
        .title, .device, #now-playing, .reading-text, #narration { visibility:hidden !important }
    """)
    # Export the horizontal shade separately so it covers the full Android window on every screen ratio.
    page.locator(".shell").evaluate(r"""el => {
        const image = getComputedStyle(el).backgroundImage;
        el.style.setProperty("background-image", image.replace(/,?\s*url\([^)]*\)/g, ""), "important");
        el.style.setProperty("background-color", "transparent", "important");
        document.documentElement.style.setProperty("background", "transparent", "important");
        document.body.style.setProperty("background", "transparent", "important");
    }""")
    main = page.locator("main")
    main.evaluate("el => el.style.visibility = 'hidden'")
    page.screenshot(path=str(DRAWABLES / "wallpaper_shade.png"), omit_background=True,
                    clip={"x": 0, "y": 0, "width": 1280, "height": 1})
    main.evaluate("el => el.style.removeProperty('visibility')")
    page.locator(".shell").evaluate("el => el.style.setProperty('background-image', 'none', 'important')")
    page.screenshot(path=str(DRAWABLES / "home_chrome.png"), omit_background=True)
    export_wallpapers()
    symbol = page.locator("#weather-icon").evaluate("el => el.outerHTML")
    ap = page.locator("#ap-glyph").evaluate("el => el.outerHTML")
    # Use a white alpha mask for the colored native state glyph.
    page.set_content('<style>body{margin:0}svg{display:block;width:128px;height:128px;color:white}</style>' + ap)
    page.screenshot(path=str(DRAWABLES / "ap_status_glyph.png"), omit_background=True,
                    clip={"x": 0, "y": 0, "width": 128, "height": 128})
    # The Android app loads the manager icon at runtime. Only package a neutral fallback.
    tools_icon = """<svg xmlns="http://www.w3.org/2000/svg" width="128" height="128" viewBox="0 0 24 24"
      fill="none" stroke="white" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round">
      <path d="M15.5 3.5a5 5 0 0 0-6.2 6.2L3.6 16a2.7 2.7 0 0 0 3.9 3.8l6.3-5.9a5 5 0 0 0 6.5-6l-3.4 2.5-3.2-3.2Z"/>
      <circle cx="5.9" cy="17.9" r=".7"/></svg>"""
    page.set_content('<style>body{margin:0}svg{display:block}</style>' + tools_icon)
    page.screenshot(path=str(DRAWABLES / "nemesis_tools.png"), omit_background=True,
                    clip={"x": 0, "y": 0, "width": 128, "height": 128})
    for state in ("clear", "cloudy", "rain", "snow", "unknown"):
        css = f"""*{{box-sizing:border-box}}body{{margin:0}}
            svg{{width:128px;height:128px;stroke-linecap:round;stroke-linejoin:round}}
            [data-icon]{{display:none}}[data-icon="{state}"]{{display:block}}"""
        page.set_content("<style>" + css + "</style>" + symbol)
        page.screenshot(path=str(DRAWABLES / f"weather_{state}.png"), omit_background=True,
                        clip={"x": 0, "y": 0, "width": 128, "height": 128})


def main():
    with ThreadingHTTPServer(("127.0.0.1", 0), partial(QuietFiles, directory=str(ROOT))) as server:
        Thread(target=server.serve_forever, daemon=True).start()
        try:
            with sync_playwright() as p:
                browser = p.chromium.launch(executable_path=os.getenv("CHROMIUM_PATH", "/usr/bin/chromium"),
                                            args=["--no-sandbox"])
                page = browser.new_page(viewport={"width": 1280, "height": 456}, device_scale_factor=1, locale="ko-KR")
                page.goto(f"http://127.0.0.1:{server.server_port}/index.html?preview=morning")
                page.evaluate("document.fonts.ready")
                export(page)
                browser.close()
        finally:
            server.shutdown()


if __name__ == "__main__":
    main()
