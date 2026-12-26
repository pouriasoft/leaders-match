#!/usr/bin/env python3
# دانلود عکس رهبران از ویکی‌مدیا، برش مربعی و ساخت آیکن بازی
import io, os, urllib.request
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
IMG_DIR = os.path.join(ROOT, "assets", "img")
os.makedirs(IMG_DIR, exist_ok=True)

LEADERS = [
    ("trump.jpg",   (230, 57, 70),  "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f2/Donald_Trump_official_portrait_%283x4a%29.jpg/960px-Donald_Trump_official_portrait_%283x4a%29.jpg"),
    ("putin.jpg",   (67, 97, 238),  "https://upload.wikimedia.org/wikipedia/commons/thumb/1/10/%D0%92%D0%BB%D0%B0%D0%B4%D0%B8%D0%BC%D0%B8%D1%80_%D0%9F%D1%83%D1%82%D0%B8%D0%BD_%2808-03-2025%29_%28cropped%29.jpg/330px-%D0%92%D0%BB%D0%B0%D0%B4%D0%B8%D0%BC%D0%B8%D1%80_%D0%9F%D1%83%D1%82%D0%B8%D0%BD_%2808-03-2025%29_%28cropped%29.jpg"),
    ("xi.jpg",      (244, 162, 97), "https://upload.wikimedia.org/wikipedia/commons/thumb/e/ec/Xi_Jinping_meets_Keir_Starmer_Jan_2026_%28cropped_2%29.jpg/960px-Xi_Jinping_meets_Keir_Starmer_Jan_2026_%28cropped_2%29.jpg"),
    ("modi.jpg",    (42, 157, 143), "https://upload.wikimedia.org/wikipedia/commons/thumb/7/79/Official_Photograph_of_Prime_Minister_of_India_Shri_Narendra_Modi%2C_November_2020_%28ISCS_version%29.jpg/960px-Official_Photograph_of_Prime_Minister_of_India_Shri_Narendra_Modi%2C_November_2020_%28ISCS_version%29.jpg"),
    ("macron.jpg",  (155, 93, 229), "https://upload.wikimedia.org/wikipedia/commons/thumb/4/45/Emmanuel_Macron_2023_%28cropped%29.jpg/330px-Emmanuel_Macron_2023_%28cropped%29.jpg"),
    ("erdogan.jpg", (239, 71, 111), "https://upload.wikimedia.org/wikipedia/commons/thumb/5/50/Recep_Tayyip_Erdo%C4%9Fan_2018_%28cropped%29.jpg/330px-Recep_Tayyip_Erdo%C4%9Fan_2018_%28cropped%29.jpg"),
]

def square_top(face, size):
    w, h = face.size
    side = min(w, h)
    return face.crop(((w - side) // 2, 0, (w - side) // 2 + side, side)).resize((size, size))

faces = {}
for name, color, url in LEADERS:
    req = urllib.request.Request(url, headers={"User-Agent": "LeadersMatch/1.0"})
    data = urllib.request.urlopen(req, timeout=60).read()
    face = Image.open(io.BytesIO(data)).convert("RGB")
    square_top(face, 240).save(os.path.join(IMG_DIR, name), quality=88)
    faces[name] = face
    print("دانلود شد:", name)

# آیکن: چهار عکس در قاب رنگی و سکه بیت‌کوین در وسط
S = 512
icon = Image.new("RGBA", (S, S), (0, 0, 0, 0))
d = ImageDraw.Draw(icon)
d.rounded_rectangle([0, 0, S - 1, S - 1], radius=110, fill=(18, 24, 48, 255))
pad, gap = 42, 18
cell = (S - 2 * pad - gap) // 2
for i, (name, color, _url) in enumerate(LEADERS[:4]):
    x = pad + (i % 2) * (cell + gap)
    y = pad + (i // 2) * (cell + gap)
    mask = Image.new("L", (cell, cell), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, cell - 1, cell - 1], radius=42, fill=255)
    icon.paste(square_top(faces[name], cell), (x, y), mask)
    d = ImageDraw.Draw(icon)
    d.rounded_rectangle([x, y, x + cell - 1, y + cell - 1], radius=42, outline=color + (255,), width=10)
cx = cy = S // 2
r = 62
d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=(247, 147, 26, 255), outline=(255, 255, 255, 255), width=8)
try:
    font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 82)
except Exception:
    font = ImageFont.load_default()
d.text((cx, cy - 4), "B", font=font, fill=(255, 255, 255, 255), anchor="mm")
for dx in (-16, 14):
    d.line([cx + dx, cy - 52, cx + dx, cy - 34], fill=(255, 255, 255, 255), width=9)
    d.line([cx + dx, cy + 34, cx + dx, cy + 52], fill=(255, 255, 255, 255), width=9)

for density, size in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
    out_dir = os.path.join(ROOT, "res", "mipmap-" + density)
    os.makedirs(out_dir, exist_ok=True)
    icon.resize((size, size), Image.LANCZOS).save(os.path.join(out_dir, "ic_launcher.png"))
print("آیکن‌ها ساخته شدند")
