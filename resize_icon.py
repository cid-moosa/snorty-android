import os
import sys

try:
    from PIL import Image, ImageDraw
except ImportError:
    import subprocess
    subprocess.check_call([sys.executable, "-m", "pip", "install", "Pillow"])
    from PIL import Image, ImageDraw


def main() -> int:
    if len(sys.argv) < 2:
        print(f"Usage: python {os.path.basename(__file__)} <path-to-source-image>")
        return 1

    src_img_path = os.path.abspath(sys.argv[1])
    if not os.path.isfile(src_img_path):
        print(f"Error: source image not found: {src_img_path}")
        return 1

    script_dir = os.path.dirname(os.path.abspath(__file__))
    res_dir = os.path.join(script_dir, "app", "src", "main", "res")

    sizes = {
        "mdpi": 48,
        "hdpi": 72,
        "xhdpi": 96,
        "xxhdpi": 144,
        "xxxhdpi": 192,
    }

    # Delete any existing adaptive icon vectors in anydpi
    for suffix in ["-anydpi-v26", "-anydpi"]:
        folder = os.path.join(res_dir, f"mipmap{suffix}")
        if os.path.exists(folder):
            for f in os.listdir(folder):
                os.remove(os.path.join(folder, f))

    # Remove existing webp or png launcher icons to prevent conflicts
    for dpi in sizes.keys():
        folder = os.path.join(res_dir, f"mipmap-{dpi}")
        if os.path.exists(folder):
            for f in os.listdir(folder):
                if f in [
                    "ic_launcher.webp",
                    "ic_launcher_round.webp",
                    "ic_launcher.png",
                    "ic_launcher_round.png",
                    "ic_launcher.xml",
                    "ic_launcher_round.xml",
                ]:
                    os.remove(os.path.join(folder, f))

    try:
        with Image.open(src_img_path) as img:
            if img.mode != "RGBA":
                img = img.convert("RGBA")

            w, h = img.size
            size = min(w, h)
            left = (w - size) / 2
            top = (h - size) / 2
            img = img.crop((left, top, left + size, top + size))

            mask = Image.new("L", img.size, 0)
            draw = ImageDraw.Draw(mask)
            draw.ellipse((0, 0, img.size[0], img.size[1]), fill=255)

            round_img = img.copy()
            round_img.putalpha(mask)

            for dpi, px in sizes.items():
                folder = os.path.join(res_dir, f"mipmap-{dpi}")
                os.makedirs(folder, exist_ok=True)

                resized = img.resize((px, px), Image.Resampling.LANCZOS)
                resized.save(os.path.join(folder, "ic_launcher.png"), "PNG")

                resized_round = round_img.resize((px, px), Image.Resampling.LANCZOS)
                resized_round.save(os.path.join(folder, "ic_launcher_round.png"), "PNG")

        print("Snorty Icon replaced successfully!")
        return 0
    except Exception as e:
        print(f"Error: {e}")
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
