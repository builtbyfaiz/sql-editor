from pptx import Presentation
from pptx.enum.shapes import MSO_SHAPE_TYPE
from PIL import Image
from pathlib import Path
import os, tempfile, zipfile

desktop = Path.home() / "Desktop"
ppt = desktop / "Game Library Management System.pptx"
root = Path(r"D:\coding-projects\db-project")
app_image = root / "resources" / "images" / "app-preview-new.png"
erd_image = root / "resources" / "ERD.png"

def replace_picture(slide, image_path, x, y, max_w, max_h):
    for shape in list(slide.shapes):
        if shape.shape_type == MSO_SHAPE_TYPE.PICTURE:
            shape._element.getparent().remove(shape._element)
    with Image.open(image_path) as img:
        iw, ih = img.size
    scale = min(max_w / iw, max_h / ih)
    w, h = iw * scale, ih * scale
    px = x + (max_w - w) / 2
    py = y + (max_h - h) / 2
    slide.shapes.add_picture(str(image_path), int(px*914400), int(py*914400),
                             width=int(w*914400), height=int(h*914400))

if not ppt.is_file():
    raise SystemExit(f"Presentation missing: {ppt}")
if not app_image.is_file() or not erd_image.is_file():
    raise SystemExit("Final app screenshot or ERD is missing.")

prs = Presentation(str(ppt))
if len(prs.slides) != 14:
    raise SystemExit(f"Expected 14 slides, found {len(prs.slides)}")

# Slide 5: current FlatLaf app with locally cached covers.
replace_picture(prs.slides[4], app_image, 0.88, 2.00, 8.38, 4.72)
# Slide 11: dark, high-resolution ERD with larger labels.
replace_picture(prs.slides[10], erd_image, 4.76, 1.96, 7.45, 4.92)

temp = ppt.with_name(ppt.stem + ".tmp.pptx")
prs.save(str(temp))
temp.replace(ppt)

check = Presentation(str(ppt))
with zipfile.ZipFile(ppt) as z:
    morph = sum(1 for n in z.namelist()
                if n.startswith("ppt/slides/slide") and n.endswith(".xml")
                and b"<p15:morph" in z.read(n))
print("UPDATED", ppt)
print("SLIDES", len(check.slides), "MORPH_TRANSITIONS", morph)
print("SIZE", ppt.stat().st_size)
