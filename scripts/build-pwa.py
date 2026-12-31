#!/usr/bin/env python3
# ساخت نسخه PWA در docs/ از روی android/assets/game.html
# پیش‌نیاز: عکس‌ها با android/scripts/fetch-assets.py ساخته شده باشند.
import os, shutil
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, "android", "assets", "game.html")
IMG_SRC = os.path.join(ROOT, "android", "assets", "img")
DOCS = os.path.join(ROOT, "docs")
LEADERS = ["trump.jpg", "putin.jpg", "xi.jpg", "modi.jpg", "macron.jpg", "erdogan.jpg"]
COLORS = [(230,57,70),(67,97,238),(244,162,97),(42,157,143)]

os.makedirs(os.path.join(DOCS, "img"), exist_ok=True)
os.makedirs(os.path.join(DOCS, "icons"), exist_ok=True)
for name in LEADERS:
    shutil.copyfile(os.path.join(IMG_SRC, name), os.path.join(DOCS, "img", name))

# --- آیکن‌ها: چهار عکس در قاب رنگی و سکه در وسط (همان آیکن اندروید) ---
def make_icon(size, maskable=False):
    icon = Image.new("RGBA", (size, size), (20, 30, 48, 255))
    d = ImageDraw.Draw(icon)
    pad = int(size * (0.16 if maskable else 0.08))
    gap = int(size * 0.035)
    cell = (size - 2 * pad - gap) // 2
    for i, name in enumerate(LEADERS[:4]):
        face = Image.open(os.path.join(IMG_SRC, name)).convert("RGB").resize((cell, cell))
        x = pad + (i % 2) * (cell + gap); y = pad + (i // 2) * (cell + gap)
        mask = Image.new("L", (cell, cell), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0,0,cell-1,cell-1], radius=int(cell*0.2), fill=255)
        icon.paste(face, (x, y), mask)
        d = ImageDraw.Draw(icon)
        d.rounded_rectangle([x,y,x+cell-1,y+cell-1], radius=int(cell*0.2),
                            outline=COLORS[i] + (255,), width=max(3, size//50))
    cx = cy = size // 2; r = int(size * 0.12)
    d.ellipse([cx-r,cy-r,cx+r,cy+r], fill=(247,147,26,255), outline=(255,255,255,255), width=max(3,size//64))
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", int(r*1.3))
    except Exception:
        font = ImageFont.load_default()
    d.text((cx, cy-2), "B", font=font, fill=(255,255,255,255), anchor="mm")
    return icon

make_icon(192).save(os.path.join(DOCS, "icons", "icon-192.png"))
make_icon(512).save(os.path.join(DOCS, "icons", "icon-512.png"))
make_icon(512, maskable=True).save(os.path.join(DOCS, "icons", "icon-maskable-512.png"))
make_icon(180).save(os.path.join(DOCS, "icons", "apple-touch-icon.png"))

# --- index.html از روی بازی، با افزوده‌های PWA ---
html = open(SRC, encoding="utf-8").read()
head_extra = """<meta name="description" content="بازی جورکردن سه‌تایی با عکس رهبران جهان؛ مرحله‌ای و بی‌پایان، کاملاً آفلاین">
<meta name="theme-color" content="#141e30">
<meta name="mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-capable" content="yes">
<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">
<meta name="apple-mobile-web-app-title" content="مچ رهبران">
<link rel="manifest" href="manifest.webmanifest">
<link rel="icon" type="image/png" sizes="192x192" href="icons/icon-192.png">
<link rel="apple-touch-icon" href="icons/apple-touch-icon.png">
"""
assert "</title>" in html
html = html.replace("</title>", "</title>\n" + head_extra, 1)

install_btn = """<button class="btn ghost" id="btnInstall" hidden>نصب بازی روی گوشی</button>
    <p class="muted center" id="installHint" hidden></p>
    """
anchor = '<button class="btn ghost" id="btnUpdate">'
assert anchor in html
html = html.replace(anchor, install_btn + anchor, 1)

assert "</body>" in html
html = html.replace("</body>", '<script src="pwa.js"></script>\n</body>', 1)
open(os.path.join(DOCS, "index.html"), "w", encoding="utf-8").write(html)
print("PWA ساخته شد در docs/")
