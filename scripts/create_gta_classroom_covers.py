#!/usr/bin/env python3
"""Create classroom-friendly, logo-only GTA cover cards and update SQLite."""
from pathlib import Path
import sqlite3
import urllib.request
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
DB = ROOT / "database" / "games.db"
OUT = ROOT / "resources" / "images"
SOURCES = ROOT / "resources" / "gta-logo-sources"
SOURCES.mkdir(parents=True, exist_ok=True)
OUT.mkdir(parents=True, exist_ok=True)

ASSETS = {
    "iv": ("https://upload.wikimedia.org/wikipedia/commons/thumb/1/17/GTA_IV_logo.svg/960px-GTA_IV_logo.svg.png",
           "https://commons.wikimedia.org/wiki/File:GTA_IV_logo.svg"),
    "sa": ("https://upload.wikimedia.org/wikipedia/commons/thumb/b/b4/Grand_Theft_Auto_San_Andreas_logo.svg/960px-Grand_Theft_Auto_San_Andreas_logo.svg.png",
           "https://commons.wikimedia.org/wiki/File:Grand_Theft_Auto_San_Andreas_logo.svg"),
    "vi": ("https://upload.wikimedia.org/wikipedia/commons/thumb/9/94/Grand_Theft_Auto_VI_logo.svg/960px-Grand_Theft_Auto_VI_logo.svg.png",
           "https://commons.wikimedia.org/wiki/File:Grand_Theft_Auto_VI_logo.svg"),
    "base": ("https://upload.wikimedia.org/wikipedia/commons/8/88/Grand_Theft_Auto_logo_%28since_2003%29.png",
             "https://commons.wikimedia.org/wiki/File:Grand_Theft_Auto_logo_(since_2003).png"),
}
UA = "GamesLibraryClassroomCovers/1.0"

def download(name, url):
    path = SOURCES / f"{name}.png"
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=25) as response:
        data = response.read()
    if not data.startswith(b"\x89PNG\r\n\x1a\n"):
        raise ValueError(f"{name}: source was not PNG")
    path.write_bytes(data)
    return path

def font(size):
    candidates = [
        Path("C:/Windows/Fonts/georgiab.ttf"),
        Path("C:/Windows/Fonts/timesbd.ttf"),
        Path("C:/Windows/Fonts/arialbd.ttf"),
    ]
    for candidate in candidates:
        if candidate.exists():
            return ImageFont.truetype(str(candidate), size)
    return ImageFont.load_default()

def card(logo, accent, gta_v=False):
    w, h = 616, 353
    # Quiet charcoal gradient, deliberately free of game-scene imagery.
    bg = Image.new("RGB", (w, h))
    pix = bg.load()
    for y in range(h):
        t = y / max(1, h - 1)
        shade = int(24 - 9 * t)
        for x in range(w):
            edge = abs(x - w / 2) / (w / 2)
            v = max(10, shade - int(edge * 5))
            pix[x, y] = (v, v + 1, v + 4)
    draw = ImageDraw.Draw(bg)
    draw.rectangle((0, 0, w - 1, h - 1), outline=(45, 48, 56), width=2)
    draw.rectangle((28, 22, w - 29, 24), fill=accent)
    logo = logo.convert("RGBA")
    bbox = logo.getbbox()
    if bbox:
        logo = logo.crop(bbox)
    if gta_v:
        logo.thumbnail((350, 270), Image.Resampling.LANCZOS)
        # Shadow under the logo.
        alpha = logo.getchannel("A").filter(ImageFilter.GaussianBlur(7))
        shadow = Image.new("RGBA", logo.size, (0, 0, 0, 0))
        shadow.putalpha(alpha.point(lambda a: int(a * .65)))
        x, y = 86, 42
        bg.paste(shadow, (x + 5, y + 7), shadow)
        bg.paste(logo, (x, y), logo)
        d = ImageDraw.Draw(bg)
        d.text((408, 156), "V", font=font(168), fill=(111, 174, 89),
               stroke_width=5, stroke_fill=(12, 20, 15))
    else:
        logo.thumbnail((470, 278), Image.Resampling.LANCZOS)
        x = (w - logo.width) // 2
        y = (h - logo.height) // 2 + 3
        alpha = logo.getchannel("A").filter(ImageFilter.GaussianBlur(8))
        shadow = Image.new("RGBA", logo.size, (0, 0, 0, 0))
        shadow.putalpha(alpha.point(lambda a: int(a * .55)))
        bg.paste(shadow, (x + 4, y + 6), shadow)
        bg.paste(logo, (x, y), logo)
    return bg

def main():
    logos = {name: Image.open(download(name, data[0])).convert("RGBA")
             for name, data in ASSETS.items()}
    # Preserve the original logo colors and outlines; only the cover background
    # is standardized for the library grid.
    iv = logos["iv"]
    sa = logos["sa"]
    # V uses Rockstar's series wordmark with a restrained green V identifier.
    gta_v = logos["base"]
    items = [
        (149, "iv", card(iv, (177, 184, 194))),
        (73, "v", card(gta_v, (112, 169, 90), gta_v=True)),
        (4, "vi", card(logos["vi"], (214, 116, 181))),
        (8, "sa", card(sa, (183, 183, 183))),
    ]
    with sqlite3.connect(DB) as con:
        for game_id, key, image in items:
            path = OUT / f"gta-classroom-{key}.png"
            image.save(path, format="PNG", optimize=True)
            source_url = ASSETS["base" if key == "v" else key][1]
            con.execute(
                "UPDATE games SET cover_image_url=?, cover_image_path=? WHERE game_id=?",
                (source_url, path.relative_to(ROOT).as_posix(), game_id)
            )
        con.commit()
    print("Updated GTA classroom covers:")
    with sqlite3.connect(DB) as con:
        for row in con.execute(
            "SELECT game_id,title,cover_image_path FROM games WHERE game_id IN (149,73,4,8) ORDER BY game_id"
        ):
            print(row)
    print("All output cards: 616x353")

if __name__ == "__main__":
    main()
